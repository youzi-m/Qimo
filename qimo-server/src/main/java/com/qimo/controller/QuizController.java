package com.qimo.controller;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.SwitchOrderDTO;
import com.qimo.pojo.vo.OrderSwitchVO;
import com.qimo.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 刷题接口。 */
@RestController
@RequestMapping("/quiz")
public class QuizController {

    @Autowired
    private QuizService quizService;

    /** 切换出题顺序。 */
    @PutMapping("/{sessionId}/order")
    public Result<OrderSwitchVO> switchOrder(@PathVariable("sessionId") Long sessionId,
                                             @RequestBody @Valid SwitchOrderDTO dto) {
        return Result.success(quizService.switchOrder(sessionId, dto.getOrderMode()));
    }
}
