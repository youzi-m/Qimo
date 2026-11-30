package com.qimo.controller.upload;

import com.qimo.common.result.Result;
import com.qimo.pojo.vo.UploadVO;
import com.qimo.service.upload.UploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 上传接口（《04-接口设计》4.1）。
 * <p>转存对象存储 + 写任务记录后立刻返回，不等解析。
 */
@RestController
@RequestMapping("/upload")
@RequiredArgsConstructor
public class UploadController {

    private final UploadService uploadService;

    /** 上传 docx，创建解析任务，立即返回任务 id */
    @PostMapping
    public Result<UploadVO> submit(@RequestParam("file") MultipartFile file,
                                   @RequestParam("questionType") String questionType) {
        return Result.success(uploadService.submit(file, questionType));
    }
}
