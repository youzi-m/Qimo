package com.qimo.mapper;

import com.qimo.pojo.entity.Question;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/** 题目相关的数据访问。 */
@Mapper
public interface QuestionMapper {

    /** 批量写入同一题库的题目。SQL 见 QuestionMapper.xml */
    int insertBatch(@Param("questions") List<Question> questions);

    /** 统计题库的题目总数与有答案题数，一条 SQL 拿两个数。SQL 见 QuestionMapper.xml */
    Map<String, Object> countAnswerStat(@Param("libraryId") Long libraryId);

    /** 批量统计多个题库的答案数，一次查询避免 N+1。SQL 见 QuestionMapper.xml */
    List<Map<String, Object>> countAnswerStatByLibraries(@Param("libraryIds") List<Long> libraryIds);

    /** 按题号升序分页取题，不查 analysis。SQL 见 QuestionMapper.xml */
    List<Question> selectPageByLibrary(@Param("libraryId") Long libraryId,
                                       @Param("offset") int offset,
                                       @Param("size") int size);
}
