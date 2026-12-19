package com.qimo.mapper.user;

import com.qimo.pojo.entity.SessionQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 会话题目顺序相关的数据访问。开课时写入，之后只读不重排。 */
@Mapper
public interface SessionQuestionMapper {

    /** 删单题前检查：进行中会话里的题不能删。SQL 见 SessionQuestionMapper.xml */
    int countInOngoingSession(@Param("questionId") Long questionId);

    /** 删单题时清掉它在所有会话里的引用。SQL 见 SessionQuestionMapper.xml */
    int deleteByQuestionId(@Param("questionId") Long questionId);

    /** 删库时按会话 id 批量清理。SQL 见 SessionQuestionMapper.xml */
    int deleteBySessionIds(@Param("sessionIds") List<Long> sessionIds);

    /** 按 position 升序读快照，前端导航依赖这个顺序。SQL 见 SessionQuestionMapper.xml */
    List<SessionQuestion> selectBySession(@Param("sessionId") Long sessionId);

    /** 切换顺序时只删未作答的题。SQL 见 SessionQuestionMapper.xml */
    int deleteBySessionAndQuestions(@Param("sessionId") Long sessionId,
                                    @Param("questionIds") List<Long> questionIds);

    /** 开课生成快照与重排写回共用。SQL 见 SessionQuestionMapper.xml */
    int insertBatch(@Param("records") List<SessionQuestion> records);

    /** 第一道未作答的 position，全答完返回 null。SQL 见 SessionQuestionMapper.xml */
    Integer selectFirstUnansweredPosition(@Param("sessionId") Long sessionId);

    /** 校验题目是否属于该会话，返回记录或 null。SQL 见 SessionQuestionMapper.xml */
    SessionQuestion selectBySessionAndQuestion(@Param("sessionId") Long sessionId,
                                               @Param("questionId") Long questionId);

    /** 按会话与位置查顺序记录，查不到说明越界。SQL 见 SessionQuestionMapper.xml */
    SessionQuestion selectBySessionAndPosition(@Param("sessionId") Long sessionId,
                                               @Param("position") Integer position);
}
