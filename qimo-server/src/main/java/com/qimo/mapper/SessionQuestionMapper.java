package com.qimo.mapper;

import com.qimo.pojo.entity.SessionQuestion;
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

    /** 按会话查出全部题目顺序，按 position 升序。SQL 见 SessionQuestionMapper.xml */
    List<SessionQuestion> selectBySession(@Param("sessionId") Long sessionId);

    /** 删除会话内指定题目的顺序记录。SQL 见 SessionQuestionMapper.xml */
    int deleteBySessionAndQuestions(@Param("sessionId") Long sessionId,
                                    @Param("questionIds") List<Long> questionIds);

    /** 批量插入顺序记录。SQL 见 SessionQuestionMapper.xml */
    int insertBatch(@Param("records") List<SessionQuestion> records);
}
