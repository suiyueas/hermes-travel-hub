package com.touristattraction.service;

import com.touristattraction.entity.FavoriteFolder;

import java.util.List;
import java.util.Map;

/**
 * 多分类心愿单（收藏夹）服务
 */
public interface FavoriteFolderService {

    List<FavoriteFolder> listFolders(Long userId);

    FavoriteFolder createFolder(Long userId, String name, String description);

    FavoriteFolder updateFolder(Long userId, Long id, String name, String description);

    void deleteFolder(Long userId, Long id);

    void reorderFolders(Long userId, List<Long> ids);

    FavoriteFolder setVisibility(Long userId, Long id, String visibility);

    /** 通过分享令牌匿名读取清单及其收藏项 */
    Map<String, Object> getSharedFolder(String token);

    /** 把一条收藏移动到指定清单 */
    void moveFavorite(Long userId, Long favoriteId, String listName);
}
