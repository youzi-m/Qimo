package com.qimo.mapper;

import com.qimo.pojo.entity.ImportTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/** 导入任务相关的数据访问。 */
@Mapper
public interface ImportTaskMapper {

    /** 查询同用户、同文件、同题型最近 24 小时成功导入的题库。SQL 见 ImportTaskMapper.xml */
    Long selectReusableLibraryId(@Param("userId") Long userId,
                                 @Param("fileHash") String fileHash,
                                 @Param("questionType") String questionType);

    /** 统计该用户待处理和进行中的任务。 */
    @Select("select count(*) from import_task where user_id = #{userId} and status in (0, 1)")
    long countUnfinishedByUserId(@Param("userId") Long userId);

    /** 统计全局待处理任务。 */
    @Select("select count(*) from import_task where status = 0")
    long countPending();

    /** 新增导入任务，插入后将自增主键回填到 id。SQL 见 ImportTaskMapper.xml */
    int insertTask(ImportTask task);

    /** 更新任务状态为处理中。 */
    @Update("update import_task set status = 1, start_time = now() where id = #{taskId} and status = 0")
    Long updateStatusToProcessing(Long taskId);

    /** 根据任务 id 查询任务详情。 */
    @Select("select * from import_task where id = #{taskId} and status = 1")
    ImportTask selectById(Long taskId);

    /** 按 id 查询任务，不限状态，供状态查询接口使用。SQL 见 ImportTaskMapper.xml */
    ImportTask selectAnyStatusById(@Param("taskId") Long taskId);

    /** 更新任务状态为失败。SQL 见 ImportTaskMapper.xml */
    int updateStatusToFailed(@Param("taskId") Long taskId,
                             @Param("errorCode") String errorCode,
                             @Param("errorMsg") String errorMsg);

    /** 回填题库与统计，把任务置为成功。SQL 见 ImportTaskMapper.xml */
    int updateStatusToSuccess(@Param("taskId") Long taskId,
                              @Param("libraryId") Long libraryId,
                              @Param("importedCount") int importedCount,
                              @Param("skipCount") int skipCount,
                              @Param("pendingAnswerCount") int pendingAnswerCount);

    /** 把所有 RUNNING 任务置为失败，用于启动补偿。返回受影响行数。 */
    @Update("update import_task set status = 3, finish_time = now(), " +
            "error_code = #{errorCode}, error_msg = #{errorMsg} " +
            "where status = 1")
    int failRunningTasks(@Param("errorCode") String errorCode,
                         @Param("errorMsg") String errorMsg);

    /** 题库删除后置空任务上的关联，任务记录本身保留。SQL 见 ImportTaskMapper.xml */
    int clearLibraryId(@Param("libraryId") Long libraryId);

    /** 按提交时间升序取出待处理任务 id，用于补投。 */
    @Select("select id from import_task where status = 0 " +
            "order by create_time asc, id asc limit #{limit}")
    List<Long> selectPendingIds(@Param("limit") int limit);
}
