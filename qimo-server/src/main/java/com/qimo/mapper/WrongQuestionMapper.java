package com.qimo.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 错题相关的数据访问。 */
@Mapper
public interface WrongQuestionMapper {

    /** 删除某道题的错题记录。SQL 见 WrongQuestionMapper.xml */
    int deleteByQuestionId(@Param("questionId") Long questionId);
}
