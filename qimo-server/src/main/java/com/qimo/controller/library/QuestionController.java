package com.qimo.controller.library;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.FixAnswerDTO;
import com.qimo.service.library.LibraryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 题目接口（《04-接口设计》5.2、5.5）。
 */
@RestController
@RequestMapping("/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final LibraryService libraryService;

    /** 删除单道题，级联清理该题相关记录（5.2） */
    @DeleteMapping("/{questionId}")
    public Result<Void> delete(@PathVariable Long questionId) {
        libraryService.deleteQuestion(questionId);
        return Result.success();
    }

    /** 修正标准答案并全量重算历史作答（5.5） */
    @PutMapping("/{questionId}/answer")
    public Result<Void> fixAnswer(@PathVariable Long questionId, @Valid @RequestBody FixAnswerDTO dto) {
        libraryService.fixAnswer(questionId, dto.getNewAnswer());
        return Result.success();
    }
}
