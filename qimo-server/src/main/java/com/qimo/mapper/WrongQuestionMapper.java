package com.qimo.mapper;

import com.qimo.pojo.entity.WrongQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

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
}
