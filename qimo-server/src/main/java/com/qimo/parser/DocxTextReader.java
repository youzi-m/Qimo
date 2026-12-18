package com.qimo.parser;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.exception.BaseException;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.xwpf.usermodel.*;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTLvl;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTNumLvl;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * DOCX 正文读取器。
 * <p>把段落、表格、文本框按正文顺序读成文字行，并还原 Word 自动编号；
 * 只负责读文件，不判断题型、不校验题目。选择题与填空题解析器共用。
 */
@Slf4j
final class DocxTextReader {

    /** 独立成行的页码，例如「第 2 页」「2/5」，整行只有页码时忽略。 */
    private static final Pattern PAGE = Pattern.compile("(?:第\\s*\\d+\\s*页|共\\s*\\d+\\s*页|\\d+\\s*/\\s*\\d+)");
    /** Word 正文的 XML 命名空间，用于在段落里查文本框和图片。 */
    private static final String WORD_NS = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";

    /** 限制解压膨胀比，防止恶意 DOCX 撑爆内存。 */
    static {
        ZipSecureFile.setMinInflateRatio(0.01);
    }

    private DocxTextReader() {
    }

    /**
     * 摊平后的一段正文：段号从 1 起，text 已去首尾空白并统一全角空格。
     * marked = 任意非默认字体颜色或 Word 字符下划线（填空内联答案用）；
     * red = 其中的红色字体（选择题选项答案只看红色，不看下划线）。
     */
    record Line(int number, String text, BitSet marked, BitSet red) {
        Line(int number, String text) {
            this(number, text, new BitSet(), new BitSet());
        }
    }

    /** 一段正文的两种标记：任意颜色/下划线并集，红色字体子集。 */
    private record Marks(BitSet marked, BitSet red) {
    }

    /** 读取结果：按正文顺序的段落行 + 带下划线格式的段号集合。 */
    record Result(List<Line> lines, BitSet underlined) {
    }

    /**
     * 按正文顺序读出每一段文字。表格按行拼接、文本框读出内部文字、图片跳过、
     * Word 自动编号还原成文字；读取阶段不因为排版抛出异常。
     */
    static Result read(InputStream in) {
        List<Line> lines = new ArrayList<>();
        BitSet underlined = new BitSet();
        Map<BigInteger, Long> numberCounters = new HashMap<>();
        try (XWPFDocument document = new XWPFDocument(in, false)) {
            int number = 0;
            for (IBodyElement element : document.getBodyElements()) {
                number++;
                // 表格按行读：同一行各单元格的文字用空格连接，位置不变
                if (element instanceof XWPFTable table) {
                    for (XWPFTableRow row : table.getRows()) {
                        addTableRow(lines, number, row);
                    }
                    continue;
                }
                if (!(element instanceof XWPFParagraph paragraph)) {
                    // 目录域、内容控件等元素读不出有序文字，跳过
                    log.debug("跳过不支持的正文排版，段={}", number);
                    continue;
                }
                String text = paragraph.getText().replace('\u3000', ' ').strip();
                if (paragraph.getCTP().getDomNode() instanceof Element xml) {
                    // 文本框里的文字 POI 已经按原顺序并进段落正文；正文为空时才单独去读文本框：
                    // 不读会丢题，两种情况都读又会重复
                    NodeList boxes = xml.getElementsByTagNameNS(WORD_NS, "txbxContent");
                    if (boxes.getLength() > 0 && text.isBlank()) {
                        String lastInner = "";
                        for (int i = 0; i < boxes.getLength(); i++) {
                            for (Node node = boxes.item(i).getFirstChild(); node != null;
                                    node = node.getNextSibling()) {
                                if (node instanceof Element inner && "p".equals(inner.getLocalName())) {
                                    String innerText = textOf(inner);
                                    if (!innerText.isBlank() && !innerText.equals(lastInner)) {
                                        lines.add(new Line(number, innerText));
                                        lastInner = innerText;
                                    }
                                }
                            }
                        }
                        continue;
                    }
                    // 图片里的文字读不出来：跳过图片，段落上原有的文字照常保留
                    if (xml.getElementsByTagNameNS(WORD_NS, "drawing").getLength() > 0
                            || xml.getElementsByTagNameNS(WORD_NS, "pict").getLength() > 0) {
                        if (!text.isBlank()) {
                            addLine(lines, underlined, number, paragraph, text);
                        }
                        continue;
                    }
                }
                // Word 自动编号的题号不在正文里，无法按文本切题；沿样式继承链向上查
                var numId = paragraph.getNumID();
                String styleId = paragraph.getStyleID();
                Set<String> visited = new HashSet<>();
                while (numId == null && styleId != null && document.getStyles() != null
                        && visited.add(styleId)) {
                    XWPFStyle style = document.getStyles().getStyle(styleId);
                    if (style == null) {
                        break;
                    }
                    var properties = style.getCTStyle().getPPr();
                    if (properties != null && properties.isSetNumPr()
                            && properties.getNumPr().isSetNumId()) {
                        numId = properties.getNumPr().getNumId().getVal();
                    }
                    styleId = style.getBasisStyleID();
                }
                if (numId != null && numId.signum() != 0 && document.getNumbering() != null) {
                    BigInteger rawLevel = paragraph.getNumIlvl();
                    int level = rawLevel == null ? 0 : rawLevel.intValue();
                    String prefix = autoNumberPrefix(document.getNumbering(), numId, level, numberCounters);
                    if (!text.isBlank() && prefix != null && !prefix.isEmpty()) {
                        text = prefix + " " + text;
                    }
                }
                addLine(lines, underlined, number, paragraph, text);
            }
        } catch (IOException | RuntimeException ex) {
            log.warn("读取 DOCX 正文失败", ex);
            throw new BaseException(CodeEnum.PARSE_FAILED, "无法读取 DOCX 内容，请检查文件后重新上传");
        }
        return new Result(lines, underlined);
    }

    /** 判断一段文字是否只是独立成行的页码。 */
    static boolean isPageNumber(String text) {
        return PAGE.matcher(text).matches();
    }

    /** 把表格的一行读成一段文字：各单元格用空格连接，横向合并造成的重复单元格只取一次。 */
    private static void addTableRow(List<Line> lines, int number, XWPFTableRow row) {
        StringBuilder text = new StringBuilder();
        String last = "";
        for (XWPFTableCell cell : row.getTableCells()) {
            String part = cell.getText().replace('\u3000', ' ').replace('\n', ' ')
                    .replaceAll("\\s+", " ").strip();
            if (part.isEmpty() || part.equals(last)) {
                continue;
            }
            if (text.length() > 0) {
                text.append(' ');
            }
            text.append(part);
            last = part;
        }
        if (text.length() > 0) {
            lines.add(new Line(number, text.toString()));
        }
    }

    /** 记下带下划线的段（留给后面判定填空题），再加入正文行。 */
    private static void addLine(List<Line> lines, BitSet underlined, int number,
                                XWPFParagraph paragraph, String text) {
        for (XWPFRun run : paragraph.getRuns()) {
            var underline = run.getUnderline();
            if (underline != null && underline != UnderlinePatterns.NONE) {
                underlined.set(number);
                break;
            }
        }
        Marks marks = markedRuns(paragraph, text);
        lines.add(new Line(number, text, marks.marked(), marks.red()));
    }

    /**
     * 找出段落正文里被任意非默认字体颜色或 Word 字符下划线标记的字符位置，并单独记下红色字体。
     * 先按 run 原文在最终行文本中定位，定位不到就退回去掉首尾空白的 run 文本；找不到时跳过该 run。
     */
    private static Marks markedRuns(XWPFParagraph paragraph, String lineText) {
        BitSet marked = new BitSet();
        BitSet red = new BitSet();
        if (lineText == null || lineText.isEmpty()) {
            return new Marks(marked, red);
        }
        int cursor = 0;
        for (XWPFRun run : paragraph.getRuns()) {
            String runText = run.text();
            if (runText == null || runText.isEmpty()) {
                continue;
            }
            runText = runText.replace('\u3000', ' ');
            int index = lineText.indexOf(runText, cursor);
            if (index < 0) {
                String trimmed = runText.strip();
                if (!trimmed.isEmpty()) {
                    index = lineText.indexOf(trimmed, cursor);
                    runText = trimmed;
                }
            }
            if (index < 0) {
                continue;
            }
            if (isMarkedRun(run)) {
                marked.set(index, index + runText.length());
            }
            if (isRedRun(run)) {
                red.set(index, index + runText.length());
            }
            cursor = index + runText.length();
        }
        return new Marks(marked, red);
    }

    /** 红色等非默认字体颜色，或 Word 字符下划线，都作为答案标记。 */
    private static boolean isMarkedRun(XWPFRun run) {
        UnderlinePatterns underline = run.getUnderline();
        if (underline != null && underline != UnderlinePatterns.NONE) {
            return true;
        }
        String color = run.getColor();
        return color != null && !color.isBlank()
                && !"auto".equalsIgnoreCase(color)
                && !"000000".equalsIgnoreCase(color)
                && !"FFFFFF".equalsIgnoreCase(color);
    }

    /** 字体颜色是否为红色系（红色分量最高且不太暗）；Word 下划线不算。 */
    private static boolean isRedRun(XWPFRun run) {
        String color = run.getColor();
        if (color == null || color.isBlank() || "auto".equalsIgnoreCase(color)) {
            return false;
        }
        String hex = color.startsWith("#") ? color.substring(1) : color;
        try {
            int rgb = Integer.parseInt(hex, 16);
            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;
            return r >= 0x80 && r > g && r > b;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    /** 取一个段落元素里全部文字节点的内容，用来读文本框里的段落。 */
    private static String textOf(Element paragraph) {
        StringBuilder text = new StringBuilder();
        NodeList texts = paragraph.getElementsByTagNameNS(WORD_NS, "t");
        for (int i = 0; i < texts.getLength(); i++) {
            // 底层 XML 库没有实现 getTextContent()，要自己把文字节点拼起来
            for (Node child = texts.item(i).getFirstChild(); child != null; child = child.getNextSibling()) {
                short type = child.getNodeType();
                if (type == Node.TEXT_NODE || type == Node.CDATA_SECTION_NODE) {
                    text.append(child.getNodeValue());
                }
            }
        }
        return text.toString().replace('\u3000', ' ').strip();
    }

    /**
     * 按 Word 的编号设置，算出一个自动编号段落在页面上显示的编号，例如「1.」「（1）」「一、」。
     * <p>每个编号列表单独计数，起始值取文件里的设置；只还原最外层的编号。
     * 项目符号返回空串；还原不了的格式返回 null，这一段就按普通正文处理。
     */
    private static String autoNumberPrefix(XWPFNumbering numbering, BigInteger numId, int level,
                                           Map<BigInteger, Long> counters) {
        if (level != 0) {
            return null;
        }
        XWPFNum num = numbering.getNum(numId);
        if (num == null || num.getCTNum().getAbstractNumId() == null) {
            return null;
        }
        long start = 1;
        boolean startOverridden = false;
        for (CTNumLvl override : num.getCTNum().getLvlOverrideList()) {
            if (override.getIlvl().intValue() == 0 && override.isSetStartOverride()) {
                start = override.getStartOverride().getVal().longValue();
                startOverridden = true;
            }
        }
        String format = "decimal";
        String text = "%1.";
        XWPFAbstractNum abstractNum = numbering.getAbstractNum(num.getCTNum().getAbstractNumId().getVal());
        if (abstractNum != null) {
            for (CTLvl definition : abstractNum.getCTAbstractNum().getLvlList()) {
                if (definition.getIlvl().intValue() != 0) {
                    continue;
                }
                if (definition.getNumFmt() != null) {
                    format = definition.getNumFmt().getVal().toString();
                }
                if (definition.getLvlText() != null) {
                    text = definition.getLvlText().getVal();
                }
                if (!startOverridden && definition.getStart() != null) {
                    start = definition.getStart().getVal().longValue();
                }
            }
        }
        // 空段落也占一个编号，这样后面算出的编号才和页面上显示的一致
        long current = counters.merge(numId, start, (previous, unused) -> previous + 1);
        if ("bullet".equals(format) || "none".equals(format)) {
            return "";
        }
        String digits;
        switch (format) {
            case "decimal", "decimalZero", "decimalFullWidth", "decimalHalfWidth" -> digits = String.valueOf(current);
            case "chineseCounting", "chineseCountingThousand", "japaneseCounting" -> digits = chineseNumber(current);
            case "upperLetter" -> digits = current >= 1 && current <= 26 ? String.valueOf((char) ('A' + current - 1)) : null;
            default -> {
                return null;
            }
        }
        if (digits == null || text == null || text.contains("%2")) {
            return null;
        }
        return text.replace("%1", digits).strip();
    }

    /** 把 1～99 转成中文数字，超出范围返回 null。 */
    private static String chineseNumber(long value) {
        String[] digits = {"", "一", "二", "三", "四", "五", "六", "七", "八", "九"};
        if (value >= 1 && value <= 9) {
            return digits[(int) value];
        }
        if (value == 10) {
            return "十";
        }
        if (value >= 11 && value <= 19) {
            return "十" + digits[(int) (value % 10)];
        }
        if (value >= 20 && value <= 99) {
            return digits[(int) (value / 10)] + "十" + (value % 10 == 0 ? "" : digits[(int) (value % 10)]);
        }
        return null;
    }
}
