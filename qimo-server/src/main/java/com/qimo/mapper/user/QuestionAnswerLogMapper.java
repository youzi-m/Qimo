package com.qimo.mapper.user;

import com.qimo.pojo.entity.QuestionAnswerLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 答案修正记录相关的数据访问。每次修正留一条旧值快照。 */
@Mapper
public interface QuestionAnswerLogMapper {

    /** 删单题时清掉它的修正日志。SQL 见 QuestionAnswerLogMapper.xml */
    int deleteByQuestionId(@Param("questionId") Long questionId);

    /** 修正答案时写入旧值与新值。SQL 见 QuestionAnswerLogMapper.xml */
    int insert(QuestionAnswerLog log);

    /** 删库时按题目 id 批量清理。SQL 见 QuestionAnswerLogMapper.xml */
    int deleteByQuestionIds(@Param("questionIds") List<Long> questionIds);
}
