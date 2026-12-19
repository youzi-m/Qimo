package com.qimo.controller.user;

import com.qimo.common.result.PageResult;
import com.qimo.common.result.Result;
import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.vo.LibraryDetailVO;
import com.qimo.pojo.vo.LibraryVO;
import com.qimo.service.user.LibraryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 题库接口。 */
@RestController
@RequestMapping("/libraries")
public class LibraryController {

    @Autowired
    private LibraryService libraryService;

    /** 题库详情与预览。 */
    @GetMapping("/{libraryId}")
    public Result<LibraryDetailVO> getLibraryDetail(
            @PathVariable("libraryId") Long libraryId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return Result.success(libraryService.getLibraryDetail(libraryId, page, size));
    }

    /** 题库卡片分页列表，支持名称与创建日期筛选。 */
    @GetMapping
    public Result<PageResult<LibraryVO>> listLibraries(
            @ModelAttribute LibraryQueryDTO dto) {
        return Result.success(libraryService.listLibraries(dto));
    }

    /** 删除题库。 */
    @DeleteMapping("/{libraryId}")
    public Result<Void> deleteLibrary(@PathVariable("libraryId") Long libraryId) {
        libraryService.deleteLibrary(libraryId);
        return Result.success();
    }
}
