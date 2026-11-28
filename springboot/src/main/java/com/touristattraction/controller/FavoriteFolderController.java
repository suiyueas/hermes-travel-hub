package com.touristattraction.controller;

import com.touristattraction.entity.FavoriteFolder;
import com.touristattraction.service.FavoriteFolderService;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 多分类心愿单（收藏夹）接口
 */
@Tag(name = "心愿单", description = "多清单收藏与分享")
@RestController
@RequestMapping("/api/favorite-folders")
@RequiredArgsConstructor
public class FavoriteFolderController {

    private final FavoriteFolderService favoriteFolderService;

    @Operation(summary = "我的清单列表")
    @GetMapping
    public Result<List<FavoriteFolder>> list() {
        return Result.success(favoriteFolderService.listFolders(SecurityUtil.getCurrentUserId()));
    }

    @Operation(summary = "新建清单")
    @PostMapping
    public Result<FavoriteFolder> create(@RequestBody Map<String, String> body) {
        return Result.success(favoriteFolderService.createFolder(
                SecurityUtil.getCurrentUserId(), body.get("name"), body.get("description")));
    }

    @Operation(summary = "重命名/修改备注")
    @PutMapping("/{id}")
    public Result<FavoriteFolder> update(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return Result.success(favoriteFolderService.updateFolder(
                SecurityUtil.getCurrentUserId(), id, body.get("name"), body.get("description")));
    }

    @Operation(summary = "删除清单（收藏项回退到默认清单）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        favoriteFolderService.deleteFolder(SecurityUtil.getCurrentUserId(), id);
        return Result.success();
    }

    @Operation(summary = "调整清单顺序")
    @PutMapping("/reorder")
    public Result<Void> reorder(@RequestBody Map<String, List<Long>> body) {
        favoriteFolderService.reorderFolders(SecurityUtil.getCurrentUserId(), body.get("ids"));
        return Result.success();
    }

    @Operation(summary = "设置分享可见性：public/friends/private")
    @PutMapping("/{id}/visibility")
    public Result<FavoriteFolder> visibility(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return Result.success(favoriteFolderService.setVisibility(
                SecurityUtil.getCurrentUserId(), id, body.get("visibility")));
    }

    @Operation(summary = "把收藏移动到指定清单")
    @PutMapping("/items/{favoriteId}/move")
    public Result<Void> move(@PathVariable Long favoriteId, @RequestBody Map<String, String> body) {
        favoriteFolderService.moveFavorite(SecurityUtil.getCurrentUserId(), favoriteId, body.get("listName"));
        return Result.success();
    }

    @Operation(summary = "匿名访问分享清单")
    @GetMapping("/share/{token}")
    public Result<Map<String, Object>> shared(@PathVariable String token) {
        return Result.success(favoriteFolderService.getSharedFolder(token));
    }
}
