package com.touristattraction.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.touristattraction.entity.Favorite;
import com.touristattraction.entity.vo.FavoriteVO;
import com.touristattraction.mapper.FavoriteMapper;
import com.touristattraction.service.FavoriteService;
import com.touristattraction.system.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.Set;

/**
 * 收藏服务实现
 */
@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    private final FavoriteMapper favoriteMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private static final ObjectMapper objectMapper = new ObjectMapper();

    // 缓存过期时间
    private static final Duration FAVORITES_TTL = Duration.ofDays(1);

    @Override
    public List<FavoriteVO> getFavoritesByUserId(Long userId) {
        List<FavoriteVO> list = favoriteMapper.findVOByUserId(userId);
        for (FavoriteVO vo : list) {
            // 解析通用字段 itemImages JSON 字符串为 itemImageList 数组
            parseJsonImages(vo.getItemImages(), vo);
            
            // 同时解析景点专用字段 spotImages（向后兼容）
            if (vo.getSpotImages() != null && !vo.getSpotImages().isEmpty()) {
                try {
                    vo.setSpotImageList(objectMapper.readValue(vo.getSpotImages(), new TypeReference<List<String>>() {}));
                } catch (Exception e) {
                    vo.setSpotImageList(Collections.emptyList());
                }
            } else {
                vo.setSpotImageList(Collections.emptyList());
            }
        }
        return list;
    }
    
    /**
     * 解析 JSON 图片字符串并设置到 itemImageList
     */
    private void parseJsonImages(String jsonStr, FavoriteVO vo) {
        if (jsonStr != null && !jsonStr.isEmpty()) {
            try {
                vo.setItemImageList(objectMapper.readValue(jsonStr, new TypeReference<List<String>>() {}));
            } catch (Exception e) {
                vo.setItemImageList(Collections.emptyList());
            }
        } else {
            vo.setItemImageList(Collections.emptyList());
        }
    }

    @Override
    public List<Favorite> getFavoritesByList(Long userId, String listName) {
        return favoriteMapper.findByUserIdAndListName(userId, listName);
    }

    @Override
    @Transactional
    public Favorite addFavorite(Long userId, Long spotId, String listName, String note) {
        Favorite existing = favoriteMapper.findByUserIdAndSpotId(userId, spotId);
        if (existing != null) {
            throw new BusinessException(400, "已收藏该景点");
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setSpotId(spotId);
        favorite.setItemType("spot");
        favorite.setItemId(spotId);
        favorite.setListName(listName != null ? listName : "默认");
        favorite.setNote(note);
        favoriteMapper.insert(favorite);
        // 清除该用户的收藏缓存
        clearUserFavoriteCache(userId);
        return favorite;
    }

    @Override
    @Transactional
    public Favorite addFavoriteItem(Long userId, String itemType, Long itemId, String listName, String note) {
        Favorite existing = favoriteMapper.findByUserAndItem(userId, itemType, itemId);
        if (existing != null) {
            throw new BusinessException(400, "已收藏");
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setItemType(itemType);
        favorite.setItemId(itemId);
        if ("spot".equals(itemType)) {
            favorite.setSpotId(itemId);
        }
        favorite.setListName(listName != null ? listName : "默认");
        favorite.setNote(note);
        favoriteMapper.insert(favorite);
        // 清除该用户的收藏缓存
        clearUserFavoriteCache(userId);
        return favorite;
    }

    @Override
    @Transactional
    public void removeFavorite(Long userId, Long spotId) {
        favoriteMapper.deleteByUserIdAndSpotId(userId, spotId);
        // 清除该用户的收藏缓存
        clearUserFavoriteCache(userId);
    }

    @Override
    @Transactional
    public void removeFavoriteItem(Long userId, String itemType, Long itemId) {
        favoriteMapper.deleteByUserAndItem(userId, itemType, itemId);
        // 清除该用户的收藏缓存
        clearUserFavoriteCache(userId);
    }

    @Override
    public boolean isFavorited(Long userId, Long spotId) {
        String cacheKey = "favorites:" + userId + ":" + spotId;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof Boolean) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, FAVORITES_TTL.toMillis(), TimeUnit.MILLISECONDS);
            return (Boolean) cached;
        }
        // 缓存未命中，查询数据库
        boolean result = favoriteMapper.findByUserIdAndSpotId(userId, spotId) != null;
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, result, FAVORITES_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return result;
    }

    @Override
    public boolean isFavoritedItem(Long userId, String itemType, Long itemId) {
        String cacheKey = "favorites:" + userId + ":" + itemType + ":" + itemId;
        // 尝试从缓存获取
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached instanceof Boolean) {
            // 缓存命中，刷新 TTL
            redisTemplate.expire(cacheKey, FAVORITES_TTL.toMillis(), TimeUnit.MILLISECONDS);
            return (Boolean) cached;
        }
        // 缓存未命中，查询数据库
        boolean result = favoriteMapper.findByUserAndItem(userId, itemType, itemId) != null;
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, result, FAVORITES_TTL.toMillis(), TimeUnit.MILLISECONDS);
        return result;
    }

    /**
     * 清除指定用户的收藏状态缓存
     */
    private void clearUserFavoriteCache(Long userId) {
        Set<String> keys = redisTemplate.keys("favorites:" + userId + ":*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }
}
