package com.qimo.mapper.user;

import com.qimo.pojo.entity.Question;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/** 题目相关的数据访问。seq 是题库内题号，删题后不重排。 */
@Mapper
public interface QuestionMapper {

    /** 导入时批量写入同一题库的题目。SQL 见 QuestionMapper.xml */
    int insertBatch(@Param("questions") List<Question> questions);

    /**
     * 批量统计题库的题目总数与有答案题数，一次查询避免 N+1。
     * <p>详情传单个 id，列表传当前页的 id，两者共用同一条 SQL。
     * <p>返回的每一行含 libraryId / total / withAnswer 三个键。
     */
    List<Map<String, Object>> countAnswerStatByLibraries(@Param("libraryIds") List<Long> libraryIds);

    /** 题库预览分页取题，不查 analysis 大字段。SQL 见 QuestionMapper.xml */
    List<Question> selectPageByLibrary(@Param("libraryId") Long libraryId,
                                       @Param("offset") int offset,
                                       @Param("size") int size);

    /** 按 id 查题目，归属由 Service 校验。SQL 见 QuestionMapper.xml */
    Question selectById(@Param("questionId") Long questionId);

    /** 删除题目本身。SQL 见 QuestionMapper.xml */
    int deleteById(@Param("questionId") Long questionId);

    /** 修正答案时更新标准答案与修正时间。SQL 见 QuestionMapper.xml */
    int updateAnswer(@Param("questionId") Long questionId,
                     @Param("answer") String answer,
                     @Param("editTime") java.time.LocalDateTime editTime);

    /** 删库前先取题目 id，供清理无 library_id 的子表。SQL 见 QuestionMapper.xml */
    List<Long> selectIdsByLibrary(@Param("libraryId") Long libraryId);

    /** 删除题库下全部题目。SQL 见 QuestionMapper.xml */
    int deleteByLibrary(@Param("libraryId") Long libraryId);

    /** 批量查题目 id 与 seq，只取两列，避免读 stem/options 大字段。SQL 见 QuestionMapper.xml */
    List<Map<String, Object>> selectSeqByIds(@Param("questionIds") List<Long> questionIds);

    /** 统计题库题目数，开课时判空与算 total 共用。 */
    @Select("select count(*) from question where library_id = #{libraryId}")
    int countByLibrary(@Param("libraryId") Long libraryId);

    /** 查题库全部 id 与 seq，生成顺序快照用。SQL 见 QuestionMapper.xml */
    List<Map<String, Object>> selectSeqByLibrary(@Param("libraryId") Long libraryId);

    /** 按会话位置取题，开始刷题与续答返回当前题用。SQL 见 QuestionMapper.xml */
    Question selectBySessionPosition(@Param("sessionId") Long sessionId,
                                     @Param("position") Integer position);

    /** 题号面板：查会话内每个位置的题目。SQL 见 QuestionMapper.xml */
    List<Map<String, Object>> selectPositionWithQuestion(@Param("sessionId") Long sessionId);

    /** 结果页：会话内题目无标准答案的题数，不论是否作答。SQL 见 QuestionMapper.xml */
    int countUnjudgedBySession(@Param("sessionId") Long sessionId);
}
