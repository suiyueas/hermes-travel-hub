package com.touristattraction.system.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HtmlSanitizerTest {

    @Test
    void richRemovesScriptsEventsAndDangerousProtocols() {
        String html = "<p onclick=\"alert(1)\">你好"
                + "<script>alert(2)</script>"
                + "<img src=\"x\" onerror=\"alert(3)\">"
                + "<a href=\"javascript:alert(4)\">链接</a>"
                + "<iframe src=\"https://evil.example\"></iframe></p>";

        String clean = HtmlSanitizer.rich(html);

        assertTrue(clean.contains("你好"));
        assertTrue(clean.contains("<p>"));
        assertFalse(clean.contains("script"), clean);
        assertFalse(clean.contains("onclick"), clean);
        assertFalse(clean.contains("onerror"), clean);
        assertFalse(clean.contains("javascript:"), clean);
        assertFalse(clean.contains("iframe"), clean);
    }

    @Test
    void richKeepsSafeFormattingAndImages() {
        String html = "<h2>标题</h2><p><strong>加粗</strong><br>"
                + "<img src=\"/files/images/a.png\" alt=\"景区\"></p>"
                + "<a href=\"https://example.com\">详情</a>";

        String clean = HtmlSanitizer.rich(html);

        assertTrue(clean.contains("<h2>标题</h2>"), "实际输出: " + clean);
        assertTrue(clean.contains("<strong>加粗</strong>"));
        assertTrue(clean.contains("src=\"/files/images/a.png\""), "实际输出: " + clean);
        assertTrue(clean.contains("href=\"https://example.com\""));
    }

    @Test
    void plainReturnsVisibleTextWithoutTags() {
        String clean = HtmlSanitizer.plain("<div>真<span>好</span>玩<script>alert(1)</script></div>");
        assertTrue(clean.contains("真好玩"));
        assertFalse(clean.contains("<span>"));
        assertFalse(clean.contains("<script>"));
    }

    @Test
    void nullInputStaysNull() {
        assertNull(HtmlSanitizer.rich(null));
        assertNull(HtmlSanitizer.plain(null));
    }
}
