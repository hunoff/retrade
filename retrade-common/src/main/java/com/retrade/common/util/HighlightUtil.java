package com.retrade.common.util;

import org.springframework.web.util.HtmlUtils;

import java.util.regex.Pattern;

/**
 * 关键词高亮工具（搜索结果展示用，置于 retrade-common 便于各模块复用）。
 *
 * <p>策略：先对原文做 HTML 转义（防 XSS），再把关键词（大小写不敏感）包裹
 * {@code <em class="hl">{kw}</em>}，前端按白名单渲染该片段即可。
 * 预留：接入 ES 后改用其 {@code highlight} 字段，本工具退居兜底。</p>
 */
public final class HighlightUtil {

    /** 高亮标签（class 供前端样式化，纯静态结构无脚本） */
    private static final String HL_OPEN = "<em class=\"hl\">";
    private static final String HL_CLOSE = "</em>";

    private HighlightUtil() {
    }

    /**
     * 对文本做 HTML 转义后高亮关键词。
     *
     * @param text   原文（可为 null）
     * @param keyword 关键词（null/空 → 仅转义返回）
     * @return 转义后的文本；命中关键词处包裹高亮标签
     */
    public static String highlight(String text, String keyword) {
        if (text == null) {
            return null;
        }
        if (keyword == null || keyword.isEmpty()) {
            return HtmlUtils.htmlEscape(text);
        }
        String escaped = HtmlUtils.htmlEscape(text);
        String escapedKw = HtmlUtils.htmlEscape(keyword);
        if (escapedKw.isEmpty()) {
            return escaped;
        }
        // 大小写不敏感替换；关键词已转义，直接字面匹配，无需正则元字符处理
        return escaped.replaceAll("(?i)" + Pattern.quote(escapedKw), HL_OPEN + "$0" + HL_CLOSE);
    }
}
