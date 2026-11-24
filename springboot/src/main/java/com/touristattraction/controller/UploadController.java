package com.touristattraction.controller;

import com.touristattraction.system.domain.Result;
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

    private Path uploadDir;

    @PostConstruct
    public void init() {
        Path basePath = Paths.get(localPath).toAbsolutePath().normalize();
        uploadDir = basePath.resolve("images");
        try {
            Files.createDirectories(uploadDir);
            log.info("Upload dir ready: {}", uploadDir.toAbsolutePath());
        } catch (IOException e) {
            log.error("Failed to create upload dir: {}", uploadDir, e);
        }
    }

    @PostMapping("/image")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return Result.error(400, "鍙兘涓婁紶鍥剧墖鏂囦欢");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            return Result.error(400, "鍥剧墖澶у皬涓嶈兘瓒呰繃5MB");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.contains(".")) {
            return Result.error(400, "鏃犳晥鐨勬枃浠跺悕");
        }

        String ext = originalName.substring(originalName.lastIndexOf(".")).toLowerCase();
        if (!".jpg".equals(ext) && !".jpeg".equals(ext) && !".png".equals(ext) && !".webp".equals(ext)) {
            return Result.error(400, "鍙敮鎸?jpg/png/webp 鏍煎紡");
        }

        try {
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }

            String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
            Path destPath = uploadDir.resolve(fileName);
            file.transferTo(destPath.toFile());

            String url = urlPrefix + "/images/" + fileName;
            log.info("Upload OK: {} -> {}", originalName, url);

            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            result.put("name", originalName);
            return Result.success(result);
        } catch (IOException e) {
            log.error("Upload failed", e);
            return Result.error(500, "鏂囦欢涓婁紶澶辫触");
        }
    }
}