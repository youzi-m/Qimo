package com.qimo.mapper.library;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qimo.pojo.entity.Question;
import org.apache.ibatis.annotations.Mapper;

/**
 * 题目表 mapper。
 * <p>单表 CRUD 继承 BaseMapper；多表 / 聚合 / 子查询一律写 XML（《01-技术选型》3.4 规约 2）。
 */
@Mapper
public interface QuestionMapper extends BaseMapper<Question> {
}
