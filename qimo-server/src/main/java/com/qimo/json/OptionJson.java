package com.qimo.json;

import com.qimo.pojo.vo.OptionVO;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 选项序列化与反序列化。
 * <p>输出格式 {@code [{"key":"A","text":"..."}]} 是入库契约、前端解析依据，
 * 也是将来导入导出要认的格式，所以手写而不用 Jackson，保证字节序列稳定，
 * 不受全局 ObjectMapper 配置或版本变化影响。
 */
public final class OptionJson {

    /** 匹配一个 {"key":"..","text":".."}；text 允许出现转义序列。 */
    private static final Pattern ITEM = Pattern.compile(
            "\\{\\s*\"key\"\\s*:\\s*\"([^\"]*)\"\\s*,\\s*\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"\\s*}");

    private OptionJson() {
    }

    /** 序列化选项列表；null 按空数组处理。 */
    public static String toJson(List<OptionVO> options) {
        if (options == null || options.isEmpty()) {
            return "[]";
        }
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < options.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            OptionVO option = options.get(i);
            json.append("{\"key\":\"").append(escape(option.getKey()))
                    .append("\",\"text\":\"").append(escape(option.getText()))
                    .append("\"}");
        }
        return json.append(']').toString();
    }

    /**
     * 把入库的选项 JSON 还原成列表。
     * <p>格式由本类自己写出，只认 {@code [{"key":"..","text":".."}]} 这一种结构。
     * 输入损坏时返回空列表，不让单条脏数据拖垮整个题库页面。
     */
    public static List<OptionVO> parse(String json) {
        List<OptionVO> options = new ArrayList<>();
        if (json == null || json.isBlank()) {
            return options;
        }
        Matcher item = ITEM.matcher(json);
        while (item.find()) {
            options.add(new OptionVO(item.group(1), unescape(item.group(2))));
        }
        return options;
    }

    /** 转义 JSON 字符串：引号、反斜杠、换行制表符，以及全部小于 0x20 的控制字符。 */
    private static String escape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder escaped = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                default -> {
                    if (ch < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) ch));
                    } else {
                        escaped.append(ch);
                    }
                }
            }
        }
        return escaped.toString();
    }

    /** 还原 escape() 处理过的字符，与 escape 严格对称。 */
    private static String unescape(String text) {
        StringBuilder plain = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch != '\\' || i + 1 >= text.length()) {
                plain.append(ch);
                continue;
            }
            char next = text.charAt(++i);
            switch (next) {
                case '"' -> plain.append('"');
                case '\\' -> plain.append('\\');
                case 'n' -> plain.append('\n');
                case 'r' -> plain.append('\r');
                case 't' -> plain.append('\t');
                case 'b' -> plain.append('\b');
                case 'f' -> plain.append('\f');
                case 'u' -> {
                    if (i + 4 < text.length()) {
                        plain.append((char) Integer.parseInt(text.substring(i + 1, i + 5), 16));
                        i += 4;
                    }
                }
                default -> plain.append(next);
            }
        }
        return plain.toString();
    }
}
