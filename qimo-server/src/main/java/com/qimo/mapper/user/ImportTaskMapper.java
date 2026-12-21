package com.qimo.mapper.user;

import com.qimo.pojo.entity.ImportTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/** 导入任务相关的数据访问。状态机 PENDING → RUNNING → SUCCESS / FAILED。 */
@Mapper
public interface ImportTaskMapper {

    /** 上传查复用：同用户、同文件、同题型的成功任务。SQL 见 ImportTaskMapper.xml */
    Long selectReusableLibraryId(@Param("userId") Long userId,
                                 @Param("fileHash") String fileHash,
                                 @Param("questionType") String questionType);

    /** 单用户并发检查：PENDING 与 RUNNING 都算未完成。 */
    @Select("select count(*) from import_task where user_id = #{userId} and status in (0, 1)")
    long countUnfinishedByUserId(@Param("userId") Long userId);

    /** 全局准入检查：PENDING 数是否超上限。 */
    @Select("select count(*) from import_task where status = 0")
    long countPending();

    /** 上传受理时建 PENDING 任务。SQL 见 ImportTaskMapper.xml */
    int insertTask(ImportTask task);

    /** Worker 原子领取：只改 PENDING 行，改到 1 行才算领到。 */
    @Update("update import_task set status = 1, start_time = now() where id = #{taskId} and status = 0")
    Long updateStatusToProcessing(Long taskId);

    /** Worker 领取后查任务详情，只查 RUNNING。 */
    @Select("select * from import_task where id = #{taskId} and status = 1")
    ImportTask selectById(Long taskId);

    /** Worker 入库事务内重读任务所属用户并锁行（合并事务可能已把任务改挂到新根）。 */
    @Select("select user_id from import_task where id = #{taskId} for update")
    Long selectUserIdForUpdate(@Param("taskId") Long taskId);

    /** 前端轮询查任务，不限状态。SQL 见 ImportTaskMapper.xml */
    ImportTask selectAnyStatusById(@Param("taskId") Long taskId);

    /** 解析失败时写入失败码与可读原因。SQL 见 ImportTaskMapper.xml */
    int updateStatusToFailed(@Param("taskId") Long taskId,
                             @Param("errorCode") String errorCode,
                             @Param("errorMsg") String errorMsg);

    /** 入库成功后回填题库与三个计数。SQL 见 ImportTaskMapper.xml */
    int updateStatusToSuccess(@Param("taskId") Long taskId,
                              @Param("libraryId") Long libraryId,
                              @Param("importedCount") int importedCount,
                              @Param("skipCount") int skipCount,
                              @Param("pendingAnswerCount") int pendingAnswerCount);

    /** 启动补偿：把遗留 RUNNING 全置为失败。 */
    @Update("update import_task set status = 3, finish_time = now(), " +
            "error_code = #{errorCode}, error_msg = #{errorMsg} " +
            "where status = 1")
    int failRunningTasks(@Param("errorCode") String errorCode,
                         @Param("errorMsg") String errorMsg);

    /** 删库后置空任务上的 library_id，任务记录保留。SQL 见 ImportTaskMapper.xml */
    int clearLibraryId(@Param("libraryId") Long libraryId);

    /** 扫描器取待补投的任务 id，按提交时间升序。 */
    @Select("select id from import_task where status = 0 " +
            "order by create_time asc, id asc limit #{limit}")
    List<Long> selectPendingIds(@Param("limit") int limit);
}
