package com.qimo.controller.user;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.FixAnswerDTO;
import com.qimo.service.user.QuestionService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 题目接口。 */
@RestController
@RequestMapping("/questions")
public class QuestionController {

    @Autowired
    private QuestionService questionService;

    /** 删除单题。 */
    @DeleteMapping("/{questionId}")
    public Result<Void> deleteQuestion(@PathVariable("questionId") Long questionId) {
        questionService.deleteQuestion(questionId);
        return Result.success();
    }

    /** 修正标准答案。 */
    @PutMapping("/{questionId}/answer")
    public Result<Void> fixAnswer(@PathVariable("questionId") Long questionId,
                                  @RequestBody @Valid FixAnswerDTO dto) {
        questionService.fixAnswer(questionId, dto.getNewAnswer());
        return Result.success();
    }
}
