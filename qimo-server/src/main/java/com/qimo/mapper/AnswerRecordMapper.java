package com.qimo.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 答题记录相关的数据访问。 */
@Mapper
public interface AnswerRecordMapper {

    /** 删除某道题的全部答题记录。SQL 见 AnswerRecordMapper.xml */
    int deleteByQuestionId(@Param("questionId") Long questionId);
}
