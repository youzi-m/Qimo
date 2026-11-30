package com.qimo.controller.quiz;

import com.qimo.common.result.Result;
import com.qimo.pojo.vo.QuizResultVO;
import com.qimo.service.quiz.QuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 结果页接口（《04-接口设计》6.6）。
 */
@RestController
@RequestMapping("/quiz")
@RequiredArgsConstructor
public class ResultController {

    private final QuizService quizService;

    /** 查看一次刷题的成绩统计 */
    @GetMapping("/{sessionId}/result")
    public Result<QuizResultVO> result(@PathVariable Long sessionId) {
        return Result.success(quizService.result(sessionId));
    }
}
