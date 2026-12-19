package com.qimo.mapper.user;

import com.qimo.pojo.entity.QuizSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 刷题会话相关的数据访问。同一用户同时只允许一条进行中会话。 */
@Mapper
public interface QuizSessionMapper {

    /** 删库前先取会话 id，供清理 session_question。SQL 见 QuizSessionMapper.xml */
    List<Long> selectIdsByLibrary(@Param("libraryId") Long libraryId);

    /** 删库时连进行中会话一起删。SQL 见 QuizSessionMapper.xml */
    int deleteByLibrary(@Param("libraryId") Long libraryId);

    /** 按 id 查会话，状态校验放 Service。SQL 见 QuizSessionMapper.xml */
    QuizSession selectById(@Param("sessionId") Long sessionId);

    /** 切换顺序后更新会话的模式标记。SQL 见 QuizSessionMapper.xml */
    int updateOrderMode(@Param("sessionId") Long sessionId,
                        @Param("orderMode") Integer orderMode);

    /** 查该用户的进行中会话，最多一条。SQL 见 QuizSessionMapper.xml */
    QuizSession selectOngoingByUser(@Param("userId") Long userId);

    /** 切换题库或重做时结束旧会话。SQL 见 QuizSessionMapper.xml */
    int finishOngoingByUser(@Param("userId") Long userId,
                            @Param("finishTime") LocalDateTime finishTime);

    /** 新建会话，插入后把自增主键回填到 id。SQL 见 QuizSessionMapper.xml */
    int insert(QuizSession session);

    /** 结束指定会话；只改进行中的，已结束返回 0 行。SQL 见 QuizSessionMapper.xml */
    int finishById(@Param("sessionId") Long sessionId,
                   @Param("finishTime") LocalDateTime finishTime);
}
