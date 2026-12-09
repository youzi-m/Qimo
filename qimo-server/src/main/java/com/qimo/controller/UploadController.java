package com.qimo.controller;

import com.qimo.common.result.Result;
import com.qimo.pojo.vo.UploadVO;
import com.qimo.service.UploadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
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
            return Result.success("该文件已按此题型导入过，已为你打开原题库", result);
        }
        return Result.success(result);
    }
}
