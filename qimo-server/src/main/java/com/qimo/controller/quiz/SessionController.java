package com.qimo.controller.quiz;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.QuizStartDTO;
import com.qimo.pojo.dto.SwitchOrderDTO;
import com.qimo.pojo.vo.OrderSwitchVO;
import com.qimo.pojo.vo.QuizSessionVO;
import com.qimo.service.quiz.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 刷题会话接口（《04-接口设计》6.1、6.2、6.7）。
 */
@RestController
@RequestMapping("/quiz")
@RequiredArgsConstructor
public class SessionController {

    private final QuizService quizService;

    /** 开始、继续或重做（6.2） */
    @PostMapping
    public Result<QuizSessionVO> start(@Valid @RequestBody QuizStartDTO dto) {
        return Result.success(quizService.startOrResume(dto));
    }

    /** 切换出题顺序，只重排未作答的题（6.1） */
    @PutMapping("/{sessionId}/order")
    public Result<OrderSwitchVO> switchOrder(@PathVariable Long sessionId, @Valid @RequestBody SwitchOrderDTO dto) {
        return Result.success(quizService.switchOrder(sessionId, dto.getOrderMode()));
    }

    /** 结束练习，幂等（6.7） */
    @PostMapping("/{sessionId}/finish")
    public Result<Void> finish(@PathVariable Long sessionId) {
        quizService.finish(sessionId);
        return Result.success();
    }
}
