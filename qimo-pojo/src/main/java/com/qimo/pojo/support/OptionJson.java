package com.qimo.pojo.support;

import com.qimo.pojo.vo.OptionVO;

import java.util.List;

/**
 * 选项序列化。
 * <p>输出格式 {@code [{"key":"A","text":"..."}]} 是入库契约、前端解析依据，
 * 也是将来导入导出要认的格式，所以手写而不用 Jackson，保证字节序列稳定，
 * 不受全局 ObjectMapper 配置或版本变化影响。
 */
public final class OptionJson {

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
}
