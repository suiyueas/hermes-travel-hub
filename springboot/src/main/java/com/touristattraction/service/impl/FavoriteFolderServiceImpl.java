package com.touristattraction.service.impl;

import com.touristattraction.entity.FavoriteFolder;
import com.touristattraction.service.FavoriteFolderService;
import com.touristattraction.system.exception.BusinessException;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.*;

/**
 * 心愿单收藏夹实现。收藏项本身仍存在 favorites 表，通过 list_name 关联到清单。
 */
@Service
@RequiredArgsConstructor
public class FavoriteFolderServiceImpl implements FavoriteFolderService {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<FavoriteFolder> MAPPER = (rs, rowNum) -> {
        FavoriteFolder f = new FavoriteFolder();
        f.setId(rs.getLong("id"));
        f.setUserId(rs.getLong("user_id"));
        f.setName(rs.getString("name"));
        f.setDescription(rs.getString("description"));
        f.setSortOrder(rs.getInt("sort_order"));
        f.setVisibility(rs.getString("visibility"));
        f.setShareToken(rs.getString("share_token"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) f.setCreatedAt(ts.toLocalDateTime());
        Timestamp uts = rs.getTimestamp("updated_at");
        if (uts != null) f.setUpdatedAt(uts.toLocalDateTime());
        return f;
    };

    @Override
    public List<FavoriteFolder> listFolders(Long userId) {
        return jdbcTemplate.query(
                "SELECT * FROM favorite_folders WHERE user_id = ? ORDER BY sort_order ASC, id ASC",
                MAPPER, userId);
    }

    @Override
    @Transactional
    public FavoriteFolder createFolder(Long userId, String name, String description) {
        if (name == null || name.trim().isEmpty()) {
            throw new BusinessException(400, "清单名称不能为空");
        }
        Integer maxSort = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(sort_order), 0) FROM favorite_folders WHERE user_id = ?",
                Integer.class, userId);
        int sort = (maxSort == null ? 0 : maxSort) + 1;
        jdbcTemplate.update(
                "INSERT INTO favorite_folders (user_id, name, description, sort_order, visibility, share_token) "
                        + "VALUES (?, ?, ?, ?, 'private', ?)",
                userId, name.trim(), description, sort, UUID.randomUUID().toString().replace("-", ""));
        Long id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return jdbcTemplate.queryForObject("SELECT * FROM favorite_folders WHERE id = ?", MAPPER, id);
    }

    @Override
    @Transactional
    public FavoriteFolder updateFolder(Long userId, Long id, String name, String description) {
        FavoriteFolder folder = getOwned(userId, id);
        jdbcTemplate.update(
                "UPDATE favorite_folders SET name = ?, description = ? WHERE id = ?",
                name != null && !name.trim().isEmpty() ? name.trim() : folder.getName(), description, id);
        return jdbcTemplate.queryForObject("SELECT * FROM favorite_folders WHERE id = ?", MAPPER, id);
    }

    @Override
    @Transactional
    public void deleteFolder(Long userId, Long id) {
        FavoriteFolder folder = getOwned(userId, id);
        // 清单内的收藏项回退到默认清单，避免丢失用户数据
        jdbcTemplate.update(
                "UPDATE favorites SET list_name = '默认' WHERE user_id = ? AND list_name = ?",
                userId, folder.getName());
        jdbcTemplate.update("DELETE FROM favorite_folders WHERE id = ?", id);
    }

    @Override
    @Transactional
    public void reorderFolders(Long userId, List<Long> ids) {
        if (ids == null) return;
        int sort = 0;
        for (Long id : ids) {
            getOwned(userId, id);
            jdbcTemplate.update("UPDATE favorite_folders SET sort_order = ? WHERE id = ?", sort++, id);
        }
    }

    @Override
    @Transactional
    public FavoriteFolder setVisibility(Long userId, Long id, String visibility) {
        FavoriteFolder folder = getOwned(userId, id);
        String v = "public".equals(visibility) || "friends".equals(visibility) ? visibility : "private";
        String token = folder.getShareToken();
        if (!"private".equals(v) && (token == null || token.isEmpty())) {
            token = UUID.randomUUID().toString().replace("-", "");
        }
        jdbcTemplate.update(
                "UPDATE favorite_folders SET visibility = ?, share_token = ? WHERE id = ?", v, token, id);
        return jdbcTemplate.queryForObject("SELECT * FROM favorite_folders WHERE id = ?", MAPPER, id);
    }

    @Override
    public Map<String, Object> getSharedFolder(String token) {
        if (token == null || token.isEmpty()) {
            throw new BusinessException(400, "分享链接无效");
        }
        List<FavoriteFolder> folders = jdbcTemplate.query(
                "SELECT * FROM favorite_folders WHERE share_token = ?", MAPPER, token);
        if (folders.isEmpty()) {
            throw new BusinessException(404, "分享清单不存在或已取消分享");
        }
        FavoriteFolder folder = folders.get(0);
        if ("private".equals(folder.getVisibility())) {
            throw new BusinessException(403, "该清单已设为私密，无法查看");
        }
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
                "SELECT f.id, f.item_type, f.item_id, f.note, f.created_at, "
                        + "COALESCE(s.name, fd.name, c.title) AS item_name, "
                        + "COALESCE(s.images, fd.images, c.images) AS item_images "
                        + "FROM favorites f "
                        + "LEFT JOIN spots s ON f.item_type = 'spot' AND f.item_id = s.id "
                        + "LEFT JOIN foods fd ON f.item_type = 'food' AND f.item_id = fd.id "
                        + "LEFT JOIN cultures c ON f.item_type = 'culture' AND f.item_id = c.id "
                        + "WHERE f.user_id = ? AND f.list_name = ? ORDER BY f.created_at DESC",
                folder.getUserId(), folder.getName());
        Map<String, Object> result = new HashMap<>();
        result.put("folder", folder);
        result.put("items", items);
        return result;
    }

    @Override
    @Transactional
    public void moveFavorite(Long userId, Long favoriteId, String listName) {
        if (listName == null || listName.trim().isEmpty()) {
            throw new BusinessException(400, "目标清单不能为空");
        }
        int updated = jdbcTemplate.update(
                "UPDATE favorites SET list_name = ? WHERE id = ? AND user_id = ?",
                listName.trim(), favoriteId, userId);
        if (updated == 0) {
            throw new BusinessException(404, "收藏记录不存在");
        }
    }

    private FavoriteFolder getOwned(Long userId, Long id) {
        List<FavoriteFolder> folders = jdbcTemplate.query(
                "SELECT * FROM favorite_folders WHERE id = ?", MAPPER, id);
        if (folders.isEmpty()) {
            throw new BusinessException(404, "清单不存在");
        }
        FavoriteFolder folder = folders.get(0);
        if (userId == null || !Objects.equals(folder.getUserId(), userId)) {
            throw new BusinessException(403, "无权访问该清单");
        }
        return folder;
    }
}
