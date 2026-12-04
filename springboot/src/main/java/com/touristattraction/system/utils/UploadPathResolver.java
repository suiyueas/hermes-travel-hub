package com.touristattraction.system.utils;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 上传路径与 URL 的唯一出口。
 *
 * 目录结构：uploads/{admin|user}/{scene}/{yyyyMM}/{uuid}.ext
 * 访问 URL：/files/{admin|user}/{scene}/{yyyyMM}/{uuid}.ext
 *
 * 客户端只能传入 scene 白名单中的枚举值；路径片段一律取自白名单常量，
 * 绝不拼接原始请求字符串，避免目录穿越。旧版扁平路径（/files/images/xxx、
 * /files/(admin|user)/images/xxx）仍可正常访问，并由清理服务继续兼容。
 */
public final class UploadPathResolver {

    public static final String SCOPE_ADMIN = "admin";
    public static final String SCOPE_USER = "user";

    /** 允许的图片场景，新增场景只需在此登记 */
    public static final Set<String> ALLOWED_SCENES = Set.of(
            "avatar", "review", "travelogue", "spot", "food", "culture", "content");

    private static final Set<String> ALLOWED_EXT = Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");

    /**
     * 匹配 /files/ 下任意层级的本地图片引用，捕获组 1 = 文件名。
     * 同时覆盖旧版 /files/images/a.png 与 /files/(admin|user)/images/a.png。
     */
    public static final Pattern FILE_REF = Pattern.compile(
            "/files/(?:[A-Za-z0-9_-]+/)*([A-Za-z0-9._-]+)");

    private UploadPathResolver() {}

    /** 归一化并校验场景；非法值返回 null，由调用方返回 400 */
    public static String normalizeScene(String scene) {
        if (scene == null) return null;
        String normalized = scene.trim().toLowerCase(Locale.ROOT);
        return ALLOWED_SCENES.contains(normalized) ? normalized : null;
    }

    /** 归一化并校验扩展名；非法值返回 null */
    public static String normalizeExt(String ext) {
        if (ext == null) return null;
        String normalized = ext.toLowerCase(Locale.ROOT);
        return ALLOWED_EXT.contains(normalized) ? normalized : null;
    }

    /** 从任意新旧 /files/ 文本（含富文本 HTML）中提取全部文件名 */
    public static Set<String> extractFileNames(String text) {
        Set<String> names = new HashSet<>();
        if (text == null) return names;
        Matcher matcher = FILE_REF.matcher(text);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }

    /**
     * 构造本次上传的落盘目录、文件名与访问 URL。
     * scope/scene/ext 必须已经过白名单校验，这里只使用白名单内的字符串。
     */
    public static UploadTarget resolve(Path basePath, String urlPrefix,
                                       String scope, String scene, String ext) {
        if (!SCOPE_ADMIN.equals(scope) && !SCOPE_USER.equals(scope)) {
            throw new IllegalArgumentException("invalid scope: " + scope);
        }
        if (scene == null || !ALLOWED_SCENES.contains(scene)) {
            throw new IllegalArgumentException("invalid scene: " + scene);
        }
        String safeExt = normalizeExt(ext);
        if (safeExt == null) {
            throw new IllegalArgumentException("invalid ext: " + ext);
        }

        String month = LocalDate.now().format(MONTH_FORMAT);
        String fileName = UUID.randomUUID().toString().replace("-", "") + safeExt;
        String relative = scope + "/" + scene + "/" + month + "/" + fileName;

        return new UploadTarget(
                basePath.resolve(scope).resolve(scene).resolve(month),
                fileName,
                trimTrailingSlash(urlPrefix) + "/" + relative);
    }

    private static String trimTrailingSlash(String prefix) {
        String value = prefix == null ? "/files" : prefix.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value.isEmpty() ? "/files" : value;
    }

    /** 上传目标：落盘目录 + UUID 文件名 + 可访问的 URL */
    public record UploadTarget(Path directory, String fileName, String url) {
        public Path file() {
            return directory.resolve(fileName);
        }
    }
}
