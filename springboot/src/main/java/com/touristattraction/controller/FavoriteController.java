package com.touristattraction.controller;

import com.touristattraction.entity.Favorite;
import com.touristattraction.entity.vo.FavoriteVO;
import com.touristattraction.service.FavoriteService;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 收藏控制器
 */
@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    @GetMapping
    public Result<List<FavoriteVO>> getMyFavorites() {
        return Result.success(favoriteService.getFavoritesByUserId(SecurityUtil.getCurrentUserId()));
    }

    @GetMapping("/list/{listName}")
    public Result<List<Favorite>> getFavoritesByList(@PathVariable String listName) {
        return Result.success(favoriteService.getFavoritesByList(SecurityUtil.getCurrentUserId(), listName));
    }

    @PostMapping
    public Result<Favorite> addFavorite(@RequestBody Map<String, Object> body) {
        Long spotId = Long.valueOf(body.get("spotId").toString());
        String listName = body.get("listName") != null ? body.get("listName").toString() : null;
        String note = body.get("note") != null ? body.get("note").toString() : null;
        return Result.success(favoriteService.addFavorite(SecurityUtil.getCurrentUserId(), spotId, listName, note));
    }

    @PostMapping("/item")
    public Result<Favorite> addFavoriteItem(@RequestBody Map<String, Object> body) {
        String itemType = body.get("itemType").toString();
        Long itemId = Long.valueOf(body.get("itemId").toString());
        String listName = body.get("listName") != null ? body.get("listName").toString() : null;
        String note = body.get("note") != null ? body.get("note").toString() : null;
        return Result.success(favoriteService.addFavoriteItem(SecurityUtil.getCurrentUserId(), itemType, itemId, listName, note));
    }

    @DeleteMapping("/{spotId}")
    public Result<Void> removeFavorite(@PathVariable Long spotId) {
        favoriteService.removeFavorite(SecurityUtil.getCurrentUserId(), spotId);
        return Result.success();
    }

    @DeleteMapping("/item/{itemType}/{itemId}")
    public Result<Void> removeFavoriteItem(@PathVariable String itemType, @PathVariable Long itemId) {
        favoriteService.removeFavoriteItem(SecurityUtil.getCurrentUserId(), itemType, itemId);
        return Result.success();
    }

    @GetMapping("/check/{spotId}")
    public Result<Boolean> isFavorited(@PathVariable Long spotId) {
        return Result.success(favoriteService.isFavorited(SecurityUtil.getCurrentUserId(), spotId));
    }

    @GetMapping("/check/{itemType}/{itemId}")
    public Result<Boolean> isFavoritedItem(@PathVariable String itemType, @PathVariable Long itemId) {
        return Result.success(favoriteService.isFavoritedItem(SecurityUtil.getCurrentUserId(), itemType, itemId));
    }
}
