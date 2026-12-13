package com.qimo.mapper;

import com.qimo.pojo.entity.AnswerRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 答题记录相关的数据访问。 */
@Mapper
public interface AnswerRecordMapper {

    /** 删除某道题的全部答题记录。SQL 见 AnswerRecordMapper.xml */
    int deleteByQuestionId(@Param("questionId") Long questionId);

    /** 按题目查出全部作答记录，按作答时间升序。SQL 见 AnswerRecordMapper.xml */
    List<AnswerRecord> selectByQuestionId(@Param("questionId") Long questionId);

    /** 更新单条记录的判分。SQL 见 AnswerRecordMapper.xml */
    int updateCorrect(@Param("id") Long id,
                      @Param("correct") Boolean correct,
                      @Param("updateTime") LocalDateTime updateTime);

    /** 删除题库下全部答题记录。SQL 见 AnswerRecordMapper.xml */
    int deleteByLibrary(@Param("libraryId") Long libraryId);

    /** 查出会话内已作答的题目 id，用于区分已答/未答。SQL 见 AnswerRecordMapper.xml */
    List<Long> selectAnsweredQuestionIds(@Param("sessionId") Long sessionId);
}
