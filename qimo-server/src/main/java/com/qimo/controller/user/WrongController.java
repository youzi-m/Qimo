package com.qimo.controller.user;

import com.qimo.common.result.PageResult;
import com.qimo.common.result.Result;
import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.vo.WrongLibraryVO;
import com.qimo.pojo.vo.WrongQuestionPageVO;
import com.qimo.service.user.WrongService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 错题本接口。 */
@RestController
@RequestMapping("/wrong")
public class WrongController {

    @Autowired
    private WrongService wrongService;

    /** 7.1 错题库列表，支持名称、题型与最近答错日期筛选。 */
    @GetMapping("/libraries")
    public Result<PageResult<WrongLibraryVO>> listWrongLibraries(
            @ModelAttribute LibraryQueryDTO dto) {
        return Result.success(wrongService.listWrongLibraries(dto));
    }

    /** 7.2 删除某题库的错题库，题库本身保留。 */
    @DeleteMapping("/libraries/{libraryId}")
    public Result<Void> clearWrongLibrary(@PathVariable("libraryId") Long libraryId) {
        wrongService.clearWrongLibrary(libraryId);
        return Result.success();
    }

    /** 7.3 删除单道错题，把该题移出错题库。 */
    @DeleteMapping("/questions/{questionId}")
    public Result<Void> removeWrongQuestion(@PathVariable("questionId") Long questionId) {
        wrongService.removeWrongQuestion(questionId);
        return Result.success();
    }

    /** 7.4 某题库的错题列表，用于错题本右侧逐题浏览。 */
    @GetMapping("/libraries/{libraryId}/questions")
    public Result<WrongQuestionPageVO> listWrongQuestions(
            @PathVariable("libraryId") Long libraryId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return Result.success(wrongService.getWrongQuestions(libraryId, page, size));
    }

    /** 7.5 错题总数，供侧栏徽标使用。 */
    @GetMapping("/total")
    public Result<Map<String, Long>> countWrongQuestions() {
        return Result.success(Map.of("count", wrongService.countWrongQuestions()));
    }
}
