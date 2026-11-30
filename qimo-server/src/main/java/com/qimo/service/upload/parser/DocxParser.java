package com.qimo.service.upload.parser;

/**
 * docx 解析器（BR-DOCX-*）。
 * <p>纯算法，非接口：解析流水线为「读段落 → 切块 → 取字段 → 校验 → 组装 → 分批入库」
 * （《02-架构设计》4.3）。
 * <p>不依赖 Spring、不碰数据库，便于单测（NFR-TEST-01 行覆盖 ≥ 85%）。
 */
public class DocxParser {
}
