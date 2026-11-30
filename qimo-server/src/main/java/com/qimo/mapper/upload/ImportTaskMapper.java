package com.qimo.mapper.upload;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.qimo.pojo.entity.ImportTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 上传任务表 mapper。
 * <p>单表 CRUD 继承 BaseMapper；多表 / 聚合 / 子查询一律写 XML（《01-技术选型》3.4 规约 2）。
 */
@Mapper
public interface ImportTaskMapper extends BaseMapper<ImportTask> {
}
