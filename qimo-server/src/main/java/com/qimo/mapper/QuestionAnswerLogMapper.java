package com.qimo.mapper;

import com.qimo.pojo.entity.QuestionAnswerLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 答案修正记录相关的数据访问。 */
@Mapper
public interface QuestionAnswerLogMapper {

    /** 删除某道题的答案修正日志。SQL 见 QuestionAnswerLogMapper.xml */
    int deleteByQuestionId(@Param("questionId") Long questionId);

    /** 写入一条修正记录。SQL 见 QuestionAnswerLogMapper.xml */
    int insert(QuestionAnswerLog log);
}
