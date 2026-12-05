package com.qimo.mapper;

import com.qimo.pojo.entity.ImportTask;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 导入任务相关的数据访问。 */
@Mapper
public interface ImportTaskMapper {

    /** 查询同用户、同文件最近 24 小时成功导入的题库。 */
    @Select("""
            select library_id from import_task
            where user_id = #{userId} and file_hash = #{fileHash}
              and status = 2 and library_id is not null
              and finish_time >= now() - interval 24 hour
            order by finish_time desc, id desc limit 1
            """)
    Long selectReusableLibraryId(@Param("userId") Long userId,
                                 @Param("fileHash") String fileHash);

    /** 统计该用户待处理和进行中的任务。 */
    @Select("select count(*) from import_task where user_id = #{userId} and status in (0, 1)")
    long countUnfinishedByUserId(@Param("userId") Long userId);

    /** 统计全局待处理任务。 */
    @Select("select count(*) from import_task where status = 0")
    long countPending();

    /** 新增导入任务，插入后将自增主键回填到 id。 */
    @Insert("""
            insert into import_task
                (user_id, file_name, file_key, file_hash, question_type, status, create_time)
            values (#{userId}, #{fileName}, #{fileKey}, #{fileHash}, #{questionType}, #{status}, #{createTime})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertTask(ImportTask task);
}
