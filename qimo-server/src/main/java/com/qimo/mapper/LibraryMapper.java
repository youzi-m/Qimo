package com.qimo.mapper;

import com.qimo.pojo.entity.Library;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** 题库相关的数据访问。一次导入产出一个题库，标题取文件名。 */
@Mapper
public interface LibraryMapper {

    /** 统计题库数，上传前检查 200 个上限。 */
    @Select("select count(*) from library where user_id = #{userId}")
    long countByUserId(@Param("userId") Long userId);

    /** 新建题库，插入后把自增主键回填到 id。SQL 见 LibraryMapper.xml */
    int insertLibrary(Library library);

    /** 按 id 查询题库，不限归属，归属由 Service 校验。SQL 见 LibraryMapper.xml */
    Library selectById(@Param("libraryId") Long libraryId);

    /** 题库列表按创建时间倒序分页。SQL 见 LibraryMapper.xml */
    List<Library> selectPageByUser(@Param("userId") Long userId,
                                   @Param("offset") int offset,
                                   @Param("size") int size);

    /** 删单题后题目数原子减 1，避免并发丢更新。SQL 见 LibraryMapper.xml */
    int decrementQuestionCount(@Param("libraryId") Long libraryId);

    /** 删除题库本身。SQL 见 LibraryMapper.xml */
    int deleteById(@Param("libraryId") Long libraryId);
}
