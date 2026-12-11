package com.qimo.mapper;

import com.qimo.pojo.entity.WrongQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 错题相关的数据访问。 */
@Mapper
public interface WrongQuestionMapper {

    /** 删除某道题的错题记录。SQL 见 WrongQuestionMapper.xml */
    int deleteByQuestionId(@Param("questionId") Long questionId);

    /** 按用户与题目删除错题记录。SQL 见 WrongQuestionMapper.xml */
    int deleteByUserAndQuestion(@Param("userId") Long userId,
                                @Param("questionId") Long questionId);

    /** 收录或更新错题，唯一键冲突时刷新最近答错信息。SQL 见 WrongQuestionMapper.xml */
    int upsert(WrongQuestion wrongQuestion);

    /** 删除题库下全部错题记录。SQL 见 WrongQuestionMapper.xml */
    int deleteByLibrary(@Param("libraryId") Long libraryId);
}
