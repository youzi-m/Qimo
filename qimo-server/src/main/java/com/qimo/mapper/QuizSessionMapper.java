package com.qimo.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 刷题会话相关的数据访问。 */
@Mapper
public interface QuizSessionMapper {

    /** 查出题库下全部会话 id，供级联清理先删子表。SQL 见 QuizSessionMapper.xml */
    List<Long> selectIdsByLibrary(@Param("libraryId") Long libraryId);

    /** 删除题库下全部会话，不论进行中还是已结束。SQL 见 QuizSessionMapper.xml */
    int deleteByLibrary(@Param("libraryId") Long libraryId);
}
