package com.touristattraction.system.utils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 富文本/纯文本入库前的统一清洗工具。
 *
 * 用户提交的内容最终会在详情页通过 v-html 渲染，必须在服务端建立白名单：
 * 禁止 script、on* 事件、style、javascript: 协议以及 iframe/object 等嵌入标签。
 * 这里直接遍历节点做白名单过滤（不用 Safelist），以便同时支持 /files/... 相对图片路径。
 */
public final class HtmlSanitizer {

    private static final Set<String> DROP_TAGS = Set.of(
            "script", "style", "iframe", "object", "embed", "form",
            "input", "button", "select", "textarea", "svg", "math", "link", "meta");

    private static final Set<String> ALLOWED_TAGS = Set.of(
            "p", "div", "span", "br", "strong", "b", "em", "i", "u", "s",
            "h1", "h2", "h3", "h4", "h5", "h6", "ul", "ol", "li", "blockquote",
            "code", "pre", "a", "img", "table", "thead", "tbody", "tr", "th", "td");

    private static final Set<String> ALLOWED_ATTRS = Set.of(
            "href", "src", "alt", "title", "class", "target", "rel", "colspan", "rowspan");

    private HtmlSanitizer() {}

    /**
     * 富文本（游记正文、文化图文）：保留排版与图片，去掉危险标签/属性/协议。
     */
    public static String rich(String html) {
        if (html == null) {
            return null;
        }
        Document doc = Jsoup.parseBodyFragment(html, "");
        doc.outputSettings(new Document.OutputSettings().prettyPrint(false));
        cleanElement(doc.body());
        return doc.body().html();
    }

    /**
     * 纯文本（评论、评价、回复）：只保留可见文本，避免数据库里存进 HTML 标签。
     */
    public static String plain(String html) {
        if (html == null) {
            return null;
        }
        // Jsoup.parse().text() 会解码实体，避免 {{ }} 渲染时出现双重转义
        return Jsoup.parse(html).text();
    }

    private static void cleanElement(Element parent) {
        for (Element child : new ArrayList<>(parent.children())) {
            String tag = child.tagName().toLowerCase();
            if (DROP_TAGS.contains(tag)) {
                child.remove();
                continue;
            }
            cleanElement(child);
            if (!ALLOWED_TAGS.contains(tag)) {
                // 未知标签展开为子节点，避免内容丢失
                child.unwrap();
                continue;
            }
            List<Attribute> attributes = new ArrayList<>();
            for (Attribute attr : child.attributes()) {
                attributes.add(attr);
            }
            for (Attribute attr : attributes) {
                String name = attr.getKey().toLowerCase();
                if (!ALLOWED_ATTRS.contains(name)) {
                    child.removeAttr(attr.getKey());
                    continue;
                }
                if ("href".equals(name) || "src".equals(name)) {
                    String url = safeUrl(attr.getValue());
                    if (url == null) {
                        child.removeAttr(attr.getKey());
                    } else {
                        child.attr(attr.getKey(), url);
                    }
                }
            }
            if ("a".equals(tag)) {
                child.attr("target", "_blank");
                child.attr("rel", "noopener noreferrer");
            }
        }
    }

    /** 只允许 http(s)/mailto 与站内相对路径，杜绝 javascript: / data: 协议 */
    private static String safeUrl(String value) {
        if (value == null) {
            return null;
        }
        String url = value.trim();
        if (url.startsWith("//")) {
            return null; // 协议相对地址，避免指向外部域名
        }
        if (url.toLowerCase().startsWith("javascript:")
                || url.toLowerCase().startsWith("data:")
                || url.toLowerCase().startsWith("vbscript:")) {
            return null;
        }
        return url.startsWith("/") || url.startsWith("#")
                || url.toLowerCase().startsWith("http://")
                || url.toLowerCase().startsWith("https://")
                || url.toLowerCase().startsWith("mailto:") ? url : null;
    }
}
