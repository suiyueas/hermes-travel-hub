package com.touristattraction.system.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UploadCleanupServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private UploadCleanupService service(Path root, String referencedUrl) throws IOException {
        when(jdbcTemplate.queryForList(anyString())).thenReturn(List.of(Map.of("v", referencedUrl)));
        UploadCleanupService service = new UploadCleanupService(jdbcTemplate);
        ReflectionTestUtils.setField(service, "localPath", root.toString());
        ReflectionTestUtils.setField(service, "enabled", true);
        ReflectionTestUtils.setField(service, "graceHours", 24);
        return service;
    }

    private static void markOld(Path file) throws IOException {
        Files.setLastModifiedTime(file,
                FileTime.fromMillis(System.currentTimeMillis() - 48L * 60 * 60 * 1000));
    }

    @Test
    void deletesUnreferencedNestedAndLegacyFilesKeepsReferencedAndRecent() throws Exception {
        Path root = Files.createTempDirectory("cleanup-");
        Path monthDir = Files.createDirectories(root.resolve("admin/spot/202612"));
        Path keep = Files.write(monthDir.resolve("keep.png"), new byte[]{1});
        Path old = Files.write(monthDir.resolve("old.png"), new byte[]{1});
        Path recent = Files.write(monthDir.resolve("recent.png"), new byte[]{1});
        Path legacyDir = Files.createDirectories(root.resolve("images"));
        Path legacyOld = Files.write(legacyDir.resolve("legacy-old.png"), new byte[]{1});
        markOld(old);
        markOld(legacyOld);

        service(root, "[\"/files/admin/spot/202612/keep.png\"]").cleanupOrphanImages();

        assertTrue(Files.exists(keep), "被引用的文件不能删");
        assertTrue(Files.exists(recent), "宽限期内的文件不能删");
        assertFalse(Files.exists(old), "嵌套目录里的孤儿图必须删");
        assertFalse(Files.exists(legacyOld), "旧扁平目录里的孤儿图仍要删");
    }

    @Test
    void prunesEmptyMonthDirectoriesAfterDeletion() throws Exception {
        Path root = Files.createTempDirectory("cleanup-");
        Path monthDir = Files.createDirectories(root.resolve("user/review/202601"));
        Path old = Files.write(monthDir.resolve("orphan.png"), new byte[]{1});
        markOld(old);

        service(root, "[]").cleanupOrphanImages();

        assertFalse(Files.exists(old));
        assertFalse(Files.exists(monthDir), "删空后的月份目录应被清理");
        assertTrue(Files.isDirectory(root.resolve("user/review")));
    }

    @Test
    void disabledCleanupDoesNothing() throws Exception {
        Path root = Files.createTempDirectory("cleanup-");
        Path monthDir = Files.createDirectories(root.resolve("user/avatar/202612"));
        Path old = Files.write(monthDir.resolve("orphan.png"), new byte[]{1});
        markOld(old);

        UploadCleanupService service = new UploadCleanupService(jdbcTemplate);
        ReflectionTestUtils.setField(service, "localPath", root.toString());
        ReflectionTestUtils.setField(service, "enabled", false);
        ReflectionTestUtils.setField(service, "graceHours", 24);
        service.cleanupOrphanImages();

        assertTrue(Files.exists(old));
    }
}
