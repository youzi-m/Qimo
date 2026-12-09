package com.qimo.mapper;

import com.qimo.pojo.entity.Library;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 题库相关的数据访问。 */
@Mapper
public interface LibraryMapper {

    /** 统计当前用户已有的题库数量。 */
    @Select("select count(*) from library where user_id = #{userId}")
    long countByUserId(@Param("userId") Long userId);

    /** 新建题库，插入后把自增主键回填到 id。SQL 见 LibraryMapper.xml */
    int insertLibrary(Library library);
}
