package com.qimo.controller.quiz;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.SubmitAnswerDTO;
import com.qimo.pojo.vo.AnswerResultVO;
import com.qimo.pojo.vo.QuizItemsVO;
import com.qimo.pojo.vo.QuizQuestionPageVO;
import com.qimo.service.quiz.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 作答与取题接口（《04-接口设计》6.3、6.4、6.5）。
 */
@RestController
@RequestMapping("/quiz")
@RequiredArgsConstructor
public class AnswerController {

    private final QuizService quizService;

    /** 提交作答，服务端判分并返回结果（6.3） */
    @PostMapping("/{sessionId}/answers")
    public Result<AnswerResultVO> answer(@PathVariable Long sessionId, @Valid @RequestBody SubmitAnswerDTO dto) {
        return Result.success(quizService.answer(sessionId, dto));
    }

    /** 取第 position 道题，用于翻页、跳题与刷新恢复（6.4） */
    @GetMapping("/{sessionId}/questions/{position}")
    public Result<QuizQuestionPageVO> question(@PathVariable Long sessionId, @PathVariable Integer position) {
        return Result.success(quizService.question(sessionId, position));
    }

    /** 题号面板，全量返回每个位置的状态（6.5） */
    @GetMapping("/{sessionId}/items")
    public Result<QuizItemsVO> items(@PathVariable Long sessionId) {
        return Result.success(quizService.items(sessionId));
    }
}
