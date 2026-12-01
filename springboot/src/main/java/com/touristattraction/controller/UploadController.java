package com.touristattraction.controller;

import com.touristattraction.system.domain.LoginUser;
import com.touristattraction.system.domain.Result;
import com.touristattraction.system.utils.SecurityUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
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

@Slf4j
@RestController
@RequestMapping("/api/upload")
public class UploadController {

    @Value("${storage.local.path:./uploads}")
    private String localPath;

    @Value("${storage.local.url-prefix:/files}")
    private String urlPrefix;

    private Path basePath;

    /** 管理员与用户上传目录互不混用，便于审计、配额与孤儿清理 */
    private static final String ADMIN_DIR = "admin";
    private static final String USER_DIR = "user";

    @PostConstruct
    public void init() {
        basePath = Paths.get(localPath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(basePath);
            log.info("Upload root ready: {}", basePath.toAbsolutePath());
        } catch (IOException e) {
            log.error("Failed to create upload root: {}", basePath, e);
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

        // 按登录角色区分存储目录：管理员 → admin，普通用户 → user
        LoginUser current = SecurityUtil.getCurrentUser();
        String scope = (current != null && "ADMIN".equals(current.getRole())) ? ADMIN_DIR : USER_DIR;

        try {
            Path uploadDir = basePath.resolve(scope).resolve("images");
            Files.createDirectories(uploadDir);

            String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
            Path destPath = uploadDir.resolve(fileName);
            file.transferTo(destPath.toFile());

            String url = urlPrefix + "/" + scope + "/images/" + fileName;
            log.info("Upload OK [{}]: {} -> {}", scope, originalName, url);

            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            result.put("name", originalName);
            return Result.success(result);
        } catch (IOException e) {
            log.error("Upload failed", e);
            return Result.error(500, "文件上传失败");
        }
    }
}
