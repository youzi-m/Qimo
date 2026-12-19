package com.qimo.service.user;

import com.qimo.pojo.vo.TaskStatusVO;
import com.qimo.pojo.vo.UploadVO;
import org.springframework.web.multipart.MultipartFile;

/** 文档上传业务。 */
public interface UploadService {

    /**
     * 上传文档并创建导入任务，命中复用时返回已有题库。
     *
     * @param file DOCX 文件
     * @param questionType 文档题型：choice 选择题 / fill 填空题；是否支持由解析器注册表判断，未注册返回 A0409
     * @return 任务 ID 或已有题库 ID
     */
    UploadVO upload(MultipartFile file, String questionType);

    /**
     * 查询导入任务状态。
     *
     * @param taskId 任务 id
     * @return 任务状态与解析结果
     */
    TaskStatusVO getTaskStatus(Long taskId);
}
