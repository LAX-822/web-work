package com.bmu.blog.util;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * CSV 报表安全生成工具类
 * 1. 自动写入 UTF-8 BOM (\uFEFF)，保证 Windows Excel 直接双击打开中文不乱码；
 * 2. 遵循 RFC 4180 标准转义逗号、双引号与换行符；
 * 3. 防御 CSV 公式注入（拦截以 =、+、-、@ 开头的非纯数字文本）。
 */
public final class CsvUtils {

    private static final String UTF8_BOM = "\uFEFF";

    private CsvUtils() {
    }

    public static byte[] buildCsvBytes(List<String> headers, List<List<Object>> rows) {
        StringBuilder sb = new StringBuilder(UTF8_BOM);
        appendRow(sb, headers);
        for (List<Object> row : rows) {
            appendRow(sb, row);
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void appendRow(StringBuilder sb, List<?> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCell(values.get(i)));
        }
        sb.append("\r\n");
    }

    static String escapeCell(Object raw) {
        if (raw == null) {
            return "";
        }
        String text = String.valueOf(raw);
        if (text.isEmpty()) {
            return "";
        }

        // 防御 Excel / WPS CSV 公式注入（如 =cmd|' /C calc'!A0）
        char first = text.charAt(0);
        if ((first == '=' || first == '+' || first == '-' || first == '@') && !isNumericValue(text)) {
            text = "'" + text;
        }

        boolean needQuotes = text.indexOf(',') >= 0
                || text.indexOf('"') >= 0
                || text.indexOf('\n') >= 0
                || text.indexOf('\r') >= 0;

        if (!needQuotes) {
            return text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private static boolean isNumericValue(String s) {
        return s.matches("^[+-]?\\d+(\\.\\d+)?$");
    }
}
