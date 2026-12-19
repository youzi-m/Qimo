package com.qimo.mapper.user;

import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.dto.WrongQuestionRow;
import com.qimo.pojo.entity.WrongQuestion;
import com.qimo.pojo.vo.WrongLibraryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 错题相关的数据访问。只存当前未消灭的错题，答对即删。 */
@Mapper
public interface WrongQuestionMapper {

    /** 删单题时清掉它的错题记录。SQL 见 WrongQuestionMapper.xml */
    int deleteByQuestionId(@Param("questionId") Long questionId);

    /** 答对或重算变对时移出错题库。SQL 见 WrongQuestionMapper.xml */
    int deleteByUserAndQuestion(@Param("userId") Long userId,
                                @Param("questionId") Long questionId);

    /** 答错收录，已存在则刷新最近答错信息。SQL 见 WrongQuestionMapper.xml */
    int upsert(WrongQuestion wrongQuestion);

    /** 删库时清掉该库全部错题。SQL 见 WrongQuestionMapper.xml */
    int deleteByLibrary(@Param("libraryId") Long libraryId);

    /** 结果页：本会话答错且当前仍在错题库的题数。SQL 见 WrongQuestionMapper.xml */
    int countRedoWrong(@Param("userId") Long userId,
                       @Param("sessionId") Long sessionId);

    /** 结果页重做错题：本会话答错且仍在错题库的题目 id，按 seq 升序。SQL 见 WrongQuestionMapper.xml */
    List<Long> selectRedoQuestionIds(@Param("userId") Long userId,
                                     @Param("sessionId") Long sessionId);

    /** 错题本只做错题：该题库当前错题库的题目 id，按 seq 升序。SQL 见 WrongQuestionMapper.xml */
    List<Long> selectQuestionIdsByLibrary(@Param("userId") Long userId,
                                          @Param("libraryId") Long libraryId);

    /** 7.1 统计满足筛选条件的错题库数量。SQL 见 WrongQuestionMapper.xml */
    long countWrongLibraries(LibraryQueryDTO query);

    /** 7.1 错题库分页，按最近答错时间倒序。SQL 见 WrongQuestionMapper.xml */
    List<WrongLibraryVO> selectWrongLibraries(LibraryQueryDTO query);

    /** 7.2 清空某题库的错题库；带 user_id 防越权。SQL 见 WrongQuestionMapper.xml */
    int deleteByUserAndLibrary(@Param("userId") Long userId,
                               @Param("libraryId") Long libraryId);

    /** 7.4 统计某题库当前的错题数，作 7.4 的分页总数。SQL 见 WrongQuestionMapper.xml */
    int countWrongQuestionsByLibrary(@Param("userId") Long userId,
                                     @Param("libraryId") Long libraryId);

    /** 7.4 某题库当前错题分页，按题库 seq 升序，带出最后一次错误答案。SQL 见 WrongQuestionMapper.xml */
    List<WrongQuestionRow> selectWrongQuestionRows(@Param("userId") Long userId,
                                                   @Param("libraryId") Long libraryId,
                                                   @Param("offset") int offset,
                                                   @Param("size") int size);

    /** 7.5 当前用户的错题总数，侧栏徽标用。SQL 见 WrongQuestionMapper.xml */
    long countWrongQuestions(@Param("userId") Long userId);
}
