package com.touristattraction.system.utils;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UploadPathResolverTest {

    private static final Path BASE = Path.of("uploads");

    @Test
    void acceptsAllWhitelistedScenes() {
        for (String scene : UploadPathResolver.ALLOWED_SCENES) {
            assertEquals(scene, UploadPathResolver.normalizeScene(scene));
        }
        assertEquals("avatar", UploadPathResolver.normalizeScene("  AVATAR  "));
    }

    @Test
    void rejectsUnknownAndTraversalScenes() {
        assertNull(UploadPathResolver.normalizeScene(null));
        assertNull(UploadPathResolver.normalizeScene(""));
        assertNull(UploadPathResolver.normalizeScene("../admin"));
        assertNull(UploadPathResolver.normalizeScene("avatar/../../etc"));
        assertNull(UploadPathResolver.normalizeScene("/etc/passwd"));
        assertNull(UploadPathResolver.normalizeScene("unknown"));
    }

    @Test
    void rejectsUnsafeExtensions() {
        assertEquals(".png", UploadPathResolver.normalizeExt(".PNG"));
        assertNull(UploadPathResolver.normalizeExt(".jsp"));
        assertNull(UploadPathResolver.normalizeExt(null));
    }

    @Test
    void resolveBuildsScopeSceneMonthLayout() {
        UploadPathResolver.UploadTarget target = UploadPathResolver.resolve(
                BASE, "/files", UploadPathResolver.SCOPE_USER, "avatar", ".png");

        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        Path expectedDir = BASE.resolve("user").resolve("avatar").resolve(month);

        assertEquals(expectedDir, target.directory());
        assertEquals(expectedDir.resolve(target.fileName()), target.file());
        assertTrue(target.fileName().matches("[0-9a-f]{32}\\.png"));
        assertEquals("/files/user/avatar/" + month + "/" + target.fileName(), target.url());
    }

    @Test
    void resolveRejectsInvalidScopeAndScene() {
        assertThrows(IllegalArgumentException.class,
                () -> UploadPathResolver.resolve(BASE, "/files", "../admin", "avatar", ".png"));
        assertThrows(IllegalArgumentException.class,
                () -> UploadPathResolver.resolve(BASE, "/files", "user", "../admin", ".png"));
    }

    @Test
    void fileRefPatternMatchesLegacyAndNestedPaths() {
        assertNames("/files/images/a.png", "a.png");
        assertNames("/files/admin/images/a.png", "a.png");
        assertNames("/files/user/images/a.png", "a.png");
        assertNames("/files/user/avatar/202612/abc123.webp", "abc123.webp");
        assertNames("<img src=\"/files/admin/food/202611/x.jpg\" alt=\"x\">", "x.jpg");
        assertTrue(UploadPathResolver.extractFileNames("https://example.com/a.png").isEmpty());
    }

    private static void assertNames(String text, String expected) {
        assertEquals(Set.of(expected), UploadPathResolver.extractFileNames(text));
    }
}
