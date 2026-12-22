package com.qimo.mapper.user;

import com.qimo.pojo.entity.User;
import com.qimo.pojo.entity.UserMergeLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 账号互通合并相关的数据访问。
 */
@Mapper
public interface AccountBindMapper {

    /**
     * 按 id 升序锁住两个用户根行（SELECT ... FOR UPDATE）。
     */
    List<User> lockUsers(@Param("ids") Collection<Long> ids);

    /**
     * 某用户名下的题库数（迁移前统计）。
     */
    int countLibraries(@Param("userId") Long userId);

    /**
     * 某用户名下题库覆盖的题目数（question 通过 library_id 关联）。
     */
    int countQuestions(@Param("userId") Long userId);

    int moveLibraries(@Param("fromUserId") Long fromUserId, @Param("toUserId") Long toUserId);

    int moveImportTasks(@Param("fromUserId") Long fromUserId, @Param("toUserId") Long toUserId);

    int moveQuizSessions(@Param("fromUserId") Long fromUserId, @Param("toUserId") Long toUserId);

    /**
     * 锁定并返回该用户最新一局进行中会话的 id，没有则为 null（排序与 QuizSessionMapper.selectOngoingByUser 一致）。
     */
    Long lockLatestOngoingSessionId(@Param("userId") Long userId);

    /**
     * 结束该用户除 keepId 以外的进行中会话。
     */
    int finishOtherOngoingSessions(@Param("userId") Long userId,
                                   @Param("keepId") Long keepId,
                                   @Param("finishTime") LocalDateTime finishTime);

    int moveAnswerRecords(@Param("fromUserId") Long fromUserId, @Param("toUserId") Long toUserId);

    int moveWrongQuestions(@Param("fromUserId") Long fromUserId, @Param("toUserId") Long toUserId);

    int moveAnswerLogs(@Param("fromUserId") Long fromUserId, @Param("toUserId") Long toUserId);

    /**
     * 六张表里仍归属该用户的行数合计；正常应为 0。
     */
    int countResidual(@Param("userId") Long userId);

    int deleteUser(@Param("userId") Long userId);

    int updateRootWxId(@Param("userId") Long userId,
                       @Param("wxId") Long wxId,
                       @Param("updateTime") LocalDateTime updateTime);

    int insertMergeLog(UserMergeLog log);
}
