package com.touristattraction.system.service;

import com.touristattraction.system.utils.UploadPathResolver;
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
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/**
 * 孤儿图片清理：扫描数据库中所有被引用过的 /files/... 路径，
 * 删除上传目录中超过宽限期且无人引用的文件。
 *
 * 覆盖：评价/游记/景点/美食/文化图片、游记与文化富文本内嵌图片、
 * 用户头像与 AI 人格头像。宽限期避免误删"已上传但尚未提交"的文件。
 *
 * 同时兼容两种布局：
 * - 新：uploads/{admin|user}/{scene}/{yyyyMM}/xxx（递归扫描）
 * - 旧：uploads/{admin|user}/images/xxx 与 uploads/images/xxx
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UploadCleanupService {

    /** 每张表取一个文本列，从中提取 /files/ 下的图片引用 */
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
        // 递归覆盖 admin/**、user/** 与兼容旧版 images/**
        List<Path> roots = List.of(
                root.resolve(UploadPathResolver.SCOPE_ADMIN),
                root.resolve(UploadPathResolver.SCOPE_USER),
                root.resolve("images")
        );

        long cutoff = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(graceHours);
        AtomicInteger deleted = new AtomicInteger();
        for (Path dir : roots) {
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> files = Files.walk(dir)) {
                files.filter(Files::isRegularFile).forEach(file -> {
                    String name = file.getFileName().toString();
                    if (referenced.contains(name)) return;
                    try {
                        if (Files.getLastModifiedTime(file).toMillis() >= cutoff) return;
                        if (Files.deleteIfExists(file)) deleted.incrementAndGet();
                    } catch (IOException e) {
                        log.warn("删除孤儿图片失败: {}", name, e);
                    }
                });
            } catch (IOException e) {
                log.warn("扫描上传目录失败: {}", dir, e);
            }
        }
        if (deleted.get() > 0) {
            log.info("清理孤儿图片 {} 张", deleted.get());
            pruneEmptyMonthDirs(root);
        }
    }

    /** 清理删空后的 yyyyMM 目录，避免月份分区无限堆积 */
    private void pruneEmptyMonthDirs(Path root) {
        for (String scope : List.of(UploadPathResolver.SCOPE_ADMIN, UploadPathResolver.SCOPE_USER)) {
            Path scopeDir = root.resolve(scope);
            if (!Files.isDirectory(scopeDir)) continue;
            try (Stream<Path> dirs = Files.walk(scopeDir)) {
                List<Path> months = dirs.filter(Files::isDirectory)
                        .filter(p -> p.getFileName().toString().matches("\\d{6}"))
                        .sorted(Comparator.reverseOrder())
                        .toList();
                for (Path month : months) {
                    try (Stream<Path> children = Files.list(month)) {
                        if (children.findAny().isEmpty()) {
                            Files.deleteIfExists(month);
                        }
                    } catch (IOException e) {
                        log.warn("清理空目录失败: {}", month, e);
                    }
                }
            } catch (IOException e) {
                log.warn("扫描空目录失败: {}", scopeDir, e);
            }
        }
    }

    private void collectRefs(String text, Set<String> target) {
        // 正则与提取逻辑统一放在 UploadPathResolver，兼容新旧任意层级路径
        target.addAll(UploadPathResolver.extractFileNames(text));
    }
}
