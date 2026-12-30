package com.bmu.blog.util;

import org.commonmark.Extension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.commonmark.renderer.text.TextContentRenderer;

import java.util.List;

/**
 * Markdown 文本解析与安全 HTML 渲染工具类
 * 开启 escapeHtml 防止 XSS 跨站脚本攻击，支持 GFM 表格语法
 */
public final class MarkdownUtils {

    private static final List<Extension> EXTENSIONS = List.of(TablesExtension.create());

    private static final Parser PARSER = Parser.builder()
            .extensions(EXTENSIONS)
            .build();

    private static final HtmlRenderer HTML_RENDERER = HtmlRenderer.builder()
            .extensions(EXTENSIONS)
            .escapeHtml(true)
            .softbreak("<br/>")
            .build();

    private static final TextContentRenderer TEXT_RENDERER = TextContentRenderer.builder()
            .extensions(EXTENSIONS)
            .build();

    private MarkdownUtils() {
    }

    /**
     * 将 Markdown 源码转换为安全的 HTML 字符串
     */
    public static String renderHtml(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return "";
        }
        Node document = PARSER.parse(markdown);
        return HTML_RENDERER.render(document);
    }

    /**
     * 从 Markdown 正文中提取纯文本摘要
     */
    public static String extractSummary(String markdown, int maxLength) {
        if (markdown == null || markdown.isBlank()) {
            return "";
        }
        Node document = PARSER.parse(markdown);
        String plain = TEXT_RENDERER.render(document)
                .replaceAll("\\s+", " ")
                .trim();
        if (plain.length() <= maxLength) {
            return plain;
        }
        return plain.substring(0, maxLength) + "...";
    }
}
