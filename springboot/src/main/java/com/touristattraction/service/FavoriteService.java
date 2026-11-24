package com.touristattraction.service;

import com.touristattraction.entity.Favorite;
import com.touristattraction.entity.vo.FavoriteVO;

import java.util.List;

/**
 * 收藏服务接口
 */
public interface FavoriteService {

    List<FavoriteVO> getFavoritesByUserId(Long userId);

    List<Favorite> getFavoritesByList(Long userId, String listName);

    Favorite addFavorite(Long userId, Long spotId, String listName, String note);

    Favorite addFavoriteItem(Long userId, String itemType, Long itemId, String listName, String note);

    void removeFavorite(Long userId, Long spotId);

    void removeFavoriteItem(Long userId, String itemType, Long itemId);

    boolean isFavorited(Long userId, Long spotId);

    boolean isFavoritedItem(Long userId, String itemType, Long itemId);
}
