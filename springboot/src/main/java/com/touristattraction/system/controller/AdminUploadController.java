package com.touristattraction.system.controller;

import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.UploadPathResolver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * 管理端图片上传
 *
 * 管理端使用独立的管理员 JWT（JWT_ADMIN_SECRET 签发），
 * 而 /api/upload/** 由用户 JWT 过滤器处理，导致管理端上传 401。
 * 本控制器走 /api/admin/** （AdminJwtAuthenticationFilter + ROLE_ADMIN），
 * 图片存入 uploads/admin/{scene}/{yyyyMM}/，返回 /files/admin/{scene}/{yyyyMM}/xxx。
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/upload")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUploadController {

    @Value("${storage.local.path:./uploads}")
    private String localPath;

    @Value("${storage.local.url-prefix:/files}")
    private String urlPrefix;

    private Path basePath;

    /** 老客户端不传 scene 时归入通用桶，保证向后兼容 */
    private static final String DEFAULT_SCENE = "content";

    @PostConstruct
    public void init() {
        basePath = Paths.get(localPath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(basePath);
            log.info("Admin upload root ready: {}", basePath.toAbsolutePath());
        } catch (IOException e) {
            log.error("Failed to create admin upload root: {}", basePath, e);
        }
    }

    @PostMapping("/image")
    public Result<Map<String, String>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "scene", required = false, defaultValue = DEFAULT_SCENE) String scene) {
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return Result.error(400, "只能上传图片文件");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            return Result.error(400, "图片大小不能超过5MB");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.contains(".")) {
            return Result.error(400, "无效的文件名");
        }
        String ext = originalName.substring(originalName.lastIndexOf("."));
        if (UploadPathResolver.normalizeExt(ext) == null) {
            return Result.error(400, "只支持 jpg/png/webp 格式");
        }

        // 场景只接受白名单枚举，绝不把客户端原始字符串拼进路径
        String safeScene = UploadPathResolver.normalizeScene(scene);
        if (safeScene == null) {
            return Result.error(400, "无效的图片分类");
        }

        try {
            UploadPathResolver.UploadTarget target = UploadPathResolver.resolve(
                    basePath, urlPrefix, UploadPathResolver.SCOPE_ADMIN, safeScene, ext);
            Files.createDirectories(target.directory());
            file.transferTo(target.file().toFile());

            String url = target.url();
            log.info("Admin upload OK [{}]: {} -> {}", safeScene, originalName, url);

            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            result.put("name", originalName);
            return Result.success(result);
        } catch (IOException e) {
            log.error("Admin upload failed", e);
            return Result.error(500, "文件上传失败");
        }
    }
}
