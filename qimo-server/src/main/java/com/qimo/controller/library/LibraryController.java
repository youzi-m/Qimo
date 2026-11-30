package com.qimo.controller.library;

import com.qimo.common.result.PageResult;
import com.qimo.common.result.Result;
import com.qimo.pojo.dto.PageQueryDTO;
import com.qimo.pojo.vo.LibraryDetailVO;
import com.qimo.pojo.vo.LibraryVO;
import com.qimo.service.library.LibraryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 题库接口（《04-接口设计》§5.1、5.3、5.4）。
 */
@RestController
@RequestMapping("/libraries")
@RequiredArgsConstructor
public class LibraryController {

    private final LibraryService libraryService;

    /** 题库卡片分页列表，按创建时间倒序（5.3） */
    @GetMapping
    public Result<PageResult<LibraryVO>> page(PageQueryDTO query) {
        return Result.success(libraryService.page(query));
    }

    /** 题库详情与只读预览，不创建会话、不产生记录（5.1） */
    @GetMapping("/{libraryId}")
    public Result<LibraryDetailVO> detail(@PathVariable Long libraryId,
                                          @RequestParam(defaultValue = "1") Integer page,
                                          @RequestParam(defaultValue = "100") Integer size) {
        return Result.success(libraryService.detail(libraryId, page, size));
    }

    /** 删除整个题库及其全部题目与相关记录（5.4） */
    @DeleteMapping("/{libraryId}")
    public Result<Void> delete(@PathVariable Long libraryId) {
        libraryService.delete(libraryId);
        return Result.success();
    }
}
