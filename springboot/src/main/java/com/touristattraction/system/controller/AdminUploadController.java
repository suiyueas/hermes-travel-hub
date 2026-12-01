package com.touristattraction.system.controller;

import com.touristattraction.system.domain.Result;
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
import java.util.UUID;

/**
 * 管理端图片上传
 *
 * 管理端使用独立的管理员 JWT（JWT_ADMIN_SECRET 签发），
 * 而 /api/upload/** 由用户 JWT 过滤器处理，导致管理端上传 401。
 * 本控制器走 /api/admin/** （AdminJwtAuthenticationFilter + ROLE_ADMIN），
 * 图片固定存入 uploads/admin/images，返回 /files/admin/images/xxx。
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

    private Path uploadDir;

    @PostConstruct
    public void init() {
        Path basePath = Paths.get(localPath).toAbsolutePath().normalize();
        uploadDir = basePath.resolve("admin").resolve("images");
        try {
            Files.createDirectories(uploadDir);
            log.info("Admin upload dir ready: {}", uploadDir.toAbsolutePath());
        } catch (IOException e) {
            log.error("Failed to create admin upload dir: {}", uploadDir, e);
        }
    }

    @PostMapping("/image")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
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
        String ext = originalName.substring(originalName.lastIndexOf(".")).toLowerCase();
        if (!".jpg".equals(ext) && !".jpeg".equals(ext) && !".png".equals(ext) && !".webp".equals(ext)) {
            return Result.error(400, "只支持 jpg/png/webp 格式");
        }

        try {
            Files.createDirectories(uploadDir);
            String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
            Path destPath = uploadDir.resolve(fileName);
            file.transferTo(destPath.toFile());

            String url = urlPrefix + "/admin/images/" + fileName;
            log.info("Admin upload OK: {} -> {}", originalName, url);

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
