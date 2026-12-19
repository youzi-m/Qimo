package com.qimo.controller.user;

import com.qimo.common.result.Result;
import com.qimo.pojo.dto.QuizStartDTO;
import com.qimo.pojo.dto.SubmitAnswerDTO;
import com.qimo.pojo.dto.WrongRedoDTO;
import com.qimo.pojo.dto.SwitchOrderDTO;
import com.qimo.pojo.vo.ActiveSessionVO;
import com.qimo.pojo.vo.AnswerResultVO;
import com.qimo.pojo.vo.OrderSwitchVO;
import com.qimo.pojo.vo.QuizItemsVO;
import com.qimo.pojo.vo.QuizResultVO;
import com.qimo.pojo.vo.QuizQuestionPageVO;
import com.qimo.pojo.vo.QuizSessionVO;
import com.qimo.service.user.QuizService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

    /** 开始或继续刷题。 */
    @PostMapping
    public Result<QuizSessionVO> startQuiz(@RequestBody @Valid QuizStartDTO dto) {
        return Result.success(quizService.startQuiz(dto.getLibraryId(), dto.getOrderMode()));
    }

    /** 查询进行中会话，无则返回 null。 */
    @GetMapping("/active")
    public Result<ActiveSessionVO> getActiveSession() {
        return Result.success(quizService.getActiveSession());
    }

    /** 查会话详情，用于刷新恢复与深链。 */
    @GetMapping("/{sessionId}")
    public Result<QuizSessionVO> getSessionDetail(@PathVariable("sessionId") Long sessionId) {
        return Result.success(quizService.getSessionDetail(sessionId));
    }

    /** 提交作答。 */
    @PostMapping("/{sessionId}/answers")
    public Result<AnswerResultVO> submitAnswer(@PathVariable("sessionId") Long sessionId,
                                               @RequestBody @Valid SubmitAnswerDTO dto) {
        return Result.success(quizService.submitAnswer(sessionId, dto));
    }

    /** 取指定位置的题。 */
    @GetMapping("/{sessionId}/questions/{position}")
    public Result<QuizQuestionPageVO> getQuestionAt(
            @PathVariable("sessionId") Long sessionId,
            @PathVariable("position") Integer position) {
        return Result.success(quizService.getQuestionAt(sessionId, position));
    }

    /** 题号面板。 */
    @GetMapping("/{sessionId}/items")
    public Result<QuizItemsVO> getSessionItems(@PathVariable("sessionId") Long sessionId) {
        return Result.success(quizService.getSessionItems(sessionId));
    }

    /** 结果页统计。 */
    @GetMapping("/{sessionId}/result")
    public Result<QuizResultVO> getSessionResult(@PathVariable("sessionId") Long sessionId) {
        return Result.success(quizService.getSessionResult(sessionId));
    }

    /** 结束本次刷题。 */
    @PostMapping("/{sessionId}/finish")
    public Result<Void> finishSession(@PathVariable("sessionId") Long sessionId) {
        quizService.finishSession(sessionId);
        return Result.success();
    }

    /** 全部重做：结束旧会话，按题库全量新建。 */
    @PostMapping("/redo")
    public Result<QuizSessionVO> redoAll(@RequestBody @Valid QuizStartDTO dto) {
        return Result.success(quizService.redoAll(dto.getLibraryId(), dto.getOrderMode()));
    }

    /** 重做错题：结果页带 sessionId，错题本不带。 */
    @PostMapping("/wrong-redo")
    public Result<QuizSessionVO> redoWrong(@RequestBody @Valid WrongRedoDTO dto) {
        return Result.success(quizService.redoWrong(
                dto.getLibraryId(), dto.getSessionId(), dto.getOrderMode()));
    }
}
