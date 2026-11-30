package com.qimo.controller.upload;

import com.qimo.common.result.Result;
import com.qimo.pojo.vo.TaskStatusVO;
import com.qimo.service.upload.UploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 任务状态接口（《04-接口设计》4.2）。
 */
@RestController
@RequestMapping("/upload")
@RequiredArgsConstructor
public class TaskController {

    private final UploadService uploadService;

    /** 轮询解析状态与结果；到 SUCCESS / FAILED 即停止轮询 */
    @GetMapping("/{taskId}")
    public Result<TaskStatusVO> getTask(@PathVariable Long taskId) {
        return Result.success(uploadService.getTask(taskId));
    }
}
