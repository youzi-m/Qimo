package com.qimo.mapper.user;

import com.qimo.pojo.dto.AnswerStatDTO;
import com.qimo.pojo.entity.AnswerRecord;
import com.qimo.pojo.vo.TopWrongVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 答题记录相关的数据访问。一次作答一行，判分可因修正重算。 */
@Mapper
public interface AnswerRecordMapper {

    /** 删单题时清掉它的全部作答流水。SQL 见 AnswerRecordMapper.xml */
    int deleteByQuestionId(@Param("questionId") Long questionId);

    /** 修正答案后重算判分，升序保证最后一条最新。SQL 见 AnswerRecordMapper.xml */
    List<AnswerRecord> selectByQuestionId(@Param("questionId") Long questionId);

    /** 重算时只改判分，用户作答不可变。SQL 见 AnswerRecordMapper.xml */
    int updateCorrect(@Param("id") Long id,
                      @Param("correct") Boolean correct,
                      @Param("updateTime") LocalDateTime updateTime);

    /** 删库时清掉该库全部作答流水。SQL 见 AnswerRecordMapper.xml */
    int deleteByLibrary(@Param("libraryId") Long libraryId);

    /** 会话内已作答的题目 id，用来区分已答与未答。SQL 见 AnswerRecordMapper.xml */
    List<Long> selectAnsweredQuestionIds(@Param("sessionId") Long sessionId);

    /** 查某题在本会话的作答，一题一答最多一行。SQL 见 AnswerRecordMapper.xml */
    AnswerRecord selectBySessionAndQuestion(@Param("sessionId") Long sessionId,
                                            @Param("questionId") Long questionId);

    /** 写入一条答题记录，插入后回填自增主键。SQL 见 AnswerRecordMapper.xml */
    int insert(AnswerRecord record);

    /** 题号面板：查会话内全部作答记录。SQL 见 AnswerRecordMapper.xml */
    List<AnswerRecord> selectBySession(@Param("sessionId") Long sessionId);

    /** 结果页：会话内答对题数。SQL 见 AnswerRecordMapper.xml */
    int countCorrectBySession(@Param("sessionId") Long sessionId);

    /** 结果页：会话内答错题数。SQL 见 AnswerRecordMapper.xml */
    int countWrongBySession(@Param("sessionId") Long sessionId);

    /** 8.2 单库答题统计：总数、答对、答错一次聚合。SQL 见 AnswerRecordMapper.xml */
    AnswerStatDTO selectLibraryStat(@Param("userId") Long userId,
                                    @Param("libraryId") Long libraryId);

    /** 8.2 错题次数排行：答错次数前 10，join question 带出 seq。SQL 见 AnswerRecordMapper.xml */
    List<TopWrongVO> selectTopWrongByLibrary(@Param("userId") Long userId,
                                             @Param("libraryId") Long libraryId);
}
