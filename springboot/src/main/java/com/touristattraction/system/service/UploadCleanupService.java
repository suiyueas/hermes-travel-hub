package com.touristattraction.system.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 孤儿图片清理：扫描数据库中所有被引用过的 /files/images/ 路径，
 * 删除上传目录中超过宽限期且无人引用的文件。
 *
 * 覆盖：评价/游记/景点/美食/文化图片、游记与文化富文本内嵌图片、
 * 用户头像与 AI 人格头像。宽限期避免误删"已上传但尚未提交"的文件。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UploadCleanupService {

    /** 每张表取一个文本列，从中正则提取 /files/ 下的图片引用 */
    private static final List<String> REFERENCE_SOURCES = List.of(
            "SELECT images AS v FROM reviews",
            "SELECT images AS v FROM travelogues",
            "SELECT images AS v FROM spots",
            "SELECT images AS v FROM foods",
            "SELECT images AS v FROM cultures",
            "SELECT content AS v FROM travelogues",
            "SELECT content AS v FROM cultures",
            "SELECT cover_image AS v FROM travelogues",
            "SELECT avatar AS v FROM users",
            "SELECT avatar_url AS v FROM ai_personas"
    );

    /**
     * 匹配新旧两种路径：
     * - 旧：/files/images/xxx
     * - 新：/files/(admin|user)/images/xxx
     * 捕获组 1 = 文件名（清理按文件名比对，跨目录同名概率可忽略）
     */
    private static final Pattern FILE_REF = Pattern.compile(
            "/files/(?:(?:admin|user)/)?images/([A-Za-z0-9._-]+)");

    private final JdbcTemplate jdbcTemplate;

    @Value("${storage.local.path:./uploads}")
    private String localPath;

    @Value("${storage.cleanup.enabled:true}")
    private boolean enabled;

    @Value("${storage.cleanup.grace-hours:24}")
    private int graceHours;

    @Scheduled(cron = "0 30 3 * * ?")
    public void cleanupOrphanImages() {
        if (!enabled) return;
        Set<String> referenced = new HashSet<>();
        for (String sql : REFERENCE_SOURCES) {
            try {
                for (Map<String, Object> row : jdbcTemplate.queryForList(sql)) {
                    Object value = row.get("v");
                    if (value != null) collectRefs(value.toString(), referenced);
                }
            } catch (Exception e) {
                // 某张表结构缺失不应阻断其他表的清理
                log.warn("扫描图片引用失败: {}", sql, e);
            }
        }

        Path root = Paths.get(localPath).toAbsolutePath().normalize();
        // 同时覆盖 admin/images、user/images 与兼容旧版 images 目录
        Path[] dirs = {
                root.resolve("admin").resolve("images"),
                root.resolve("user").resolve("images"),
                root.resolve("images")
        };

        long cutoff = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(graceHours);
        int deleted = 0;
        for (Path dir : dirs) {
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> files = Files.list(dir)) {
                for (Path file : files.toList()) {
                    String name = file.getFileName().toString();
                    if (referenced.contains(name)) continue;
                    try {
                        if (Files.getLastModifiedTime(file).toMillis() >= cutoff) continue;
                        if (Files.deleteIfExists(file)) deleted++;
                    } catch (IOException e) {
                        log.warn("删除孤儿图片失败: {}", name, e);
                    }
                }
            } catch (IOException e) {
                log.warn("扫描上传目录失败: {}", dir, e);
            }
        }
        if (deleted > 0) {
            log.info("清理孤儿图片 {} 张", deleted);
        }
    }

    private void collectRefs(String text, Set<String> target) {
        Matcher matcher = FILE_REF.matcher(text);
        while (matcher.find()) {
            target.add(matcher.group(1));
        }
    }
}
