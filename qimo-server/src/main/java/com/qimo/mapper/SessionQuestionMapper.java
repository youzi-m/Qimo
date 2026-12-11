package com.qimo.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 会话题目顺序相关的数据访问。 */
@Mapper
public interface SessionQuestionMapper {

    /** 判断该题是否在任一进行中的会话里。SQL 见 SessionQuestionMapper.xml */
    int countInOngoingSession(@Param("questionId") Long questionId);

    /** 删除该题在全部会话中的顺序记录。SQL 见 SessionQuestionMapper.xml */
    int deleteByQuestionId(@Param("questionId") Long questionId);

    /** 按会话 id 批量删除顺序记录，用于删库。SQL 见 SessionQuestionMapper.xml */
    int deleteBySessionIds(@Param("sessionIds") List<Long> sessionIds);
}
