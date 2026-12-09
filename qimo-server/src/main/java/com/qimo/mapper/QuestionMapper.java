package com.qimo.mapper;

import com.qimo.pojo.entity.Question;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 题目相关的数据访问。 */
@Mapper
public interface QuestionMapper {

    /** 批量写入同一题库的题目。SQL 见 QuestionMapper.xml */
    int insertBatch(@Param("questions") List<Question> questions);
}
