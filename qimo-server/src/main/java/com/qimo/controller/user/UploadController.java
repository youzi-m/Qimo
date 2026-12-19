package com.qimo.controller.user;

import com.qimo.common.result.Result;
import com.qimo.pojo.vo.TaskStatusVO;
import com.qimo.pojo.vo.UploadVO;
import com.qimo.service.user.UploadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 文档上传接口。 */
@RestController
@RequestMapping("/upload")
public class UploadController {

    @Autowired
    private UploadService uploadService;

    /** 上传 DOCX 试卷。 */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<UploadVO> upload(
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "questionType", required = false) String questionType) {
        UploadVO result = uploadService.upload(file, questionType);
        if (Boolean.TRUE.equals(result.getReused())) {
            return Result.success("该文件已按此题型导入过，已为你打开原题库。如需重新解析，请先删除原题库后再上传", result);
        }
        return Result.success(result);
    }

    /** 查询导入任务状态。 */
    @GetMapping("/{taskId}")
    public Result<TaskStatusVO> getTaskStatus(@PathVariable("taskId") Long taskId) {
        return Result.success(uploadService.getTaskStatus(taskId));
    }
}
