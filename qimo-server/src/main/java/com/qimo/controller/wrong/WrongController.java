package com.qimo.controller.wrong;

import com.qimo.common.result.PageResult;
import com.qimo.common.result.Result;
import com.qimo.pojo.dto.PageQueryDTO;
import com.qimo.pojo.vo.WrongLibraryVO;
import com.qimo.pojo.vo.WrongQuestionPageVO;
import com.qimo.service.wrong.WrongService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 错题本接口（《04-接口设计》§7）。
 * <p>错题本按「道」计，与统计页按「次」计刻意不同（BR-WRONG-06）。
 */
@RestController
@RequestMapping("/wrong")
@RequiredArgsConstructor
public class WrongController {

    private final WrongService wrongService;

    /** 错题库列表：哪些题库有错题、各多少道（7.1） */
    @GetMapping("/libraries")
    public Result<PageResult<WrongLibraryVO>> listLibraries(PageQueryDTO query) {
        return Result.success(wrongService.listLibraries(query));
    }

    /** 清空某题库的错题（7.2） */
    @DeleteMapping("/libraries/{libraryId}")
    public Result<Void> clearLibrary(@PathVariable Long libraryId) {
        wrongService.clearLibrary(libraryId);
        return Result.success();
    }

    /** 某题库的错题清单（7.4） */
    @GetMapping("/libraries/{libraryId}/questions")
    public Result<WrongQuestionPageVO> pageByLibrary(@PathVariable Long libraryId,
                                                     @RequestParam(defaultValue = "1") Integer page,
                                                     @RequestParam(defaultValue = "100") Integer size) {
        return Result.success(wrongService.pageByLibrary(libraryId, page, size));
    }

    /** 把单道题移出错题本（7.3） */
    @DeleteMapping("/questions/{questionId}")
    public Result<Void> removeOne(@PathVariable Long questionId) {
        wrongService.removeOne(questionId);
        return Result.success();
    }
}
