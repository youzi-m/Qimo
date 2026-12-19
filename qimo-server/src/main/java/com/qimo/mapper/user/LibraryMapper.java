package com.qimo.mapper.user;

import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.vo.StatLibraryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/** 题库相关的数据访问。一次导入产出一个题库，标题取文件名。 */
@Mapper
public interface LibraryMapper {

    /** 统计题库数；上传前检查 200 上限与 §8.1 分页总数共用。 */
    @Select("select count(*) from library where user_id = #{userId}")
    long countByUserId(Long userId);

    /** 新建题库，插入后把自增主键回填到 id。SQL 见 LibraryMapper.xml */
    int insertLibrary(Library library);

    /** 按 id 查询题库，不限归属，归属由 Service 校验。SQL 见 LibraryMapper.xml */
    Library selectById(Long libraryId);

    /** 统计满足筛选条件的题库数量。SQL 见 LibraryMapper.xml */
    long countLibraries(LibraryQueryDTO query);

    /** 按创建时间倒序分页，支持名称、题型与创建日期筛选。SQL 见 LibraryMapper.xml */
    List<Library> selectPageByUser(LibraryQueryDTO query);

    /**
     * 8.1 统计用题库列表：按最近作答时间倒序，从未作答取创建时间。
     * SQL 见 LibraryMapper.xml
     */
    List<StatLibraryVO> selectStatLibraries(@Param("userId") Long userId,
                                            @Param("offset") long offset,
                                            @Param("size") int size);

    /** 删单题后题目数原子减 1，避免并发丢更新。SQL 见 LibraryMapper.xml */
    int decrementQuestionCount(Long libraryId);

    /** 删除题库本身。SQL 见 LibraryMapper.xml */
    int deleteById(Long libraryId);
}
