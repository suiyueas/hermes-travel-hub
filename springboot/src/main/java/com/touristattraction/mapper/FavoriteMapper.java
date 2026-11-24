package com.touristattraction.mapper;

import com.touristattraction.entity.Favorite;
import com.touristattraction.entity.vo.FavoriteVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 收藏 Mapper
 */
@Mapper
public interface FavoriteMapper {

    Favorite findById(@Param("id") Long id);

    List<Favorite> findByUserId(@Param("userId") Long userId);

    List<FavoriteVO> findVOByUserId(@Param("userId") Long userId);

    List<Favorite> findByUserIdAndListName(@Param("userId") Long userId, @Param("listName") String listName);

    Favorite findByUserIdAndSpotId(@Param("userId") Long userId, @Param("spotId") Long spotId);

    Favorite findByUserAndItem(@Param("userId") Long userId, @Param("itemType") String itemType, @Param("itemId") Long itemId);

    int insert(Favorite favorite);

    int deleteById(@Param("id") Long id);

    int deleteByUserIdAndSpotId(@Param("userId") Long userId, @Param("spotId") Long spotId);

    int deleteByUserAndItem(@Param("userId") Long userId, @Param("itemType") String itemType, @Param("itemId") Long itemId);
}
