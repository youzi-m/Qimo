package com.qimo.service.user.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.user.ImportTaskMapper;
import com.qimo.mapper.user.LibraryMapper;
import com.qimo.parser.DocxParserRegistry;
import com.qimo.pojo.entity.ImportTask;
import com.qimo.pojo.enums.TaskStatusEnum;
import com.qimo.pojo.vo.TaskStatusVO;
import com.qimo.pojo.vo.UploadVO;
import com.qimo.service.user.UploadService;
import com.qimo.task.ImportTaskDispatcher;
import com.qimo.infra.oss.OssStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

/** 文档上传业务实现。 */
@Slf4j
@Service
public class UploadServiceImpl implements UploadService {

    // 上传文档最大大小 10MB
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    // 上传文档最大题库数量 200
    private static final int MAX_LIBRARY_COUNT = 200;
    // 日期格式 yyyy/MM/dd
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    /** 单进程内，所有上传请求共用同一把准入锁。 */
    private final Object uploadLock = new Object();

    @Autowired
    private ImportTaskMapper importTaskMapper;

    @Autowired
    private DocxParserRegistry parserRegistry;

    @Autowired
    private LibraryMapper libraryMapper;

    @Autowired
    private OssStorage ossStorage;

    @Autowired
    private ImportTaskDispatcher importTaskDispatcher;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Value("${qimo.upload.pending-limit:100}")
    private int pendingLimit;

    /** 上传文档。新文件先保存到 OSS，再创建待处理任务。 */
    @Override
    public UploadVO upload(MultipartFile file, String questionType) {
        // 1. 取当前用户，校验文档和题型
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BaseException(CodeEnum.UNAUTHORIZED);
        }
        //拿到原始文件名
        String fileName = validateUpload(file, questionType);

        // 2. 算文件指纹，命中复用时直接返回题库
        String fileHash = calculateFileHash(file);
        Long libraryId = importTaskMapper.selectReusableLibraryId(userId, fileHash, questionType);
        if (libraryId != null) {
            return UploadVO.builder()
                    .reused(true)
                    .libraryId(libraryId)
                    .build();
        }

        // 3. 上传前预检，名额已经用完时尽早返回
        checkUploadLimit(userId);

        // 4. 保存原文件。建任务和清理共用本次生成的对象路径
        String fileKey = "qimo/docx/" + LocalDate.now().format(DATE_FORMAT)
                + "/" + UUID.randomUUID() + ".docx";
        uploadToOss(file, fileKey);

        // 5. 锁内复查并建任务。命中复用时，清理本次多传的文件
        ImportTask task = ImportTask.builder()
                .userId(userId)
                .fileName(fileName)
                .fileKey(fileKey)
                .fileHash(fileHash)
                .questionType(questionType)
                .status(TaskStatusEnum.PENDING.getCode())
                .build();
        UploadVO result = saveTaskWithLock(task);
        // 5.1 命中复用时，清理本次多传的文件
        if (Boolean.TRUE.equals(result.getReused())) {
            ossStorage.deleteDocxBestEffort(fileKey);
            return result;
        }

        // 6. PENDING 任务已提交，尝试交给后台
        importTaskDispatcher.trySubmit(result.getTaskId());
        return result;
    }

    /** 校验文件和题型，返回原始文件名。 */
    private String validateUpload(MultipartFile file, String questionType) {
        if (file == null || file.isEmpty()) {
            throw new BaseException(CodeEnum.PARAM_INVALID, "请选择要上传的文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BaseException(CodeEnum.FILE_TOO_LARGE);
        }
        if (questionType == null) {
            throw new BaseException(CodeEnum.PARAM_INVALID, "请选择文档题型");
        }
        // 支持哪些题型交给解析器注册表判断，新增题型不用改这里
        parserRegistry.require(questionType);
        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            throw new BaseException(CodeEnum.PARAM_INVALID, "文件名不能为空");
        }
        // 某些客户端会传来本地路径，数据库只保存最后一段文件名
        String path = originalName.replace('\\', '/');
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".docx")) {
            throw new BaseException(CodeEnum.FILE_TYPE_INVALID);
        }
        // 题库标题取文件名去掉 .docx 后缀，library.title 为 varchar(128)；
        // 文件名上限 120 含后缀，去后缀后最多 115 字符，低于 128
        if (fileName.codePointCount(0, fileName.length()) > 120) {
            throw new BaseException(CodeEnum.PARAM_INVALID, "文件名不能超过 120 个字符");
        }
        return fileName;
    }

    /** 检查 PK 文件头，分段计算整个文件的 SHA-256。 */
    private String calculateFileHash(MultipartFile file) {
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(2);
            if (header.length != 2 || header[0] != 'P' || header[1] != 'K') {
                throw new BaseException(CodeEnum.FILE_TYPE_INVALID);
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(header);
            byte[] buffer = new byte[8192];
            int length;
            while ((length = input.read(buffer)) != -1) {
                digest.update(buffer, 0, length);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException ex) {
            log.error("读取文档或计算文件指纹失败", ex);
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }
    }

    /** 上传前预检和锁内最终检查共用同一套规则。 */
    private void checkUploadLimit(Long userId) {
        // 1. 检查是否有未完成的任务
        if (importTaskMapper.countUnfinishedByUserId(userId) > 0) {
            throw new BaseException(CodeEnum.TASK_BUSY);
        }
        // 2. 检查题库数量是否超过最大限制
        if (libraryMapper.countByUserId(userId) >= MAX_LIBRARY_COUNT) {
            throw new BaseException(CodeEnum.LIBRARY_LIMIT);
        }
        // 3. 检查全局待处理任务是否超过最大限制
        if (importTaskMapper.countPending() >= pendingLimit) {
            throw new BaseException(CodeEnum.QUEUE_FULL);
        }
    }

    /** 重新打开输入流，将文档保存到私有 OSS。 */
    private void uploadToOss(MultipartFile file, String fileKey) {
        try (InputStream input = file.getInputStream()) {
            ossStorage.putDocx(fileKey, input, file.getSize());
        } catch (IOException ex) {
            log.error("读取待上传文档失败，fileKey={}", fileKey, ex);
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }
    }

    /** 持锁完成最终准入和事务提交。 */
    private UploadVO saveTaskWithLock(ImportTask task) {
        // 开启新事务
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        // 事务传播行为：新事务
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        // 事务隔离级别：可重复读
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        try {
            synchronized (uploadLock) {
                // execute 返回时已提交，随后才释放锁
                return transaction.execute(status -> checkAndInsertTask(task));
            }
        } catch (BaseException | CannotCreateTransactionException ex) {
            // 事务未开启或业务操作已回滚。提交结果未知时保留对象，交给生命周期清理
            ossStorage.deleteDocxBestEffort(task.getFileKey());
            throw ex;
        }
    }

    /** 在同一事务内复查复用、检查名额并插入任务。 */
    private UploadVO checkAndInsertTask(ImportTask task) {
        try {
            Long libraryId = importTaskMapper.selectReusableLibraryId(
                    task.getUserId(), task.getFileHash(), task.getQuestionType());
            if (libraryId != null) {
                return UploadVO.builder()
                        .reused(true)
                        .libraryId(libraryId)
                        .build();
            }
            // 4. 检查名额是否足够
            checkUploadLimit(task.getUserId());
            // 5. 插入任务
            task.setCreateTime(LocalDateTime.now());
            // 6. 插入任务
            int rows = importTaskMapper.insertTask(task);
            if (rows != 1 || task.getId() == null) {
                throw new IllegalStateException("导入任务插入后未取得任务 ID");
            }
            return UploadVO.builder()
                    .reused(false)
                    .taskId(task.getId())
                    .build();
        } catch (BaseException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("查询或写入导入任务失败，fileKey={}", task.getFileKey(), ex);
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }
    }

    /** 查询导入任务状态；只允许查本人任务。 */
    @Override
    public TaskStatusVO getTaskStatus(Long taskId) {
        // 1. 先查存在性，再判归属，两者错误码不同
        ImportTask task = importTaskMapper.selectAnyStatusById(taskId);
        if (task == null) {
            throw new BaseException(CodeEnum.TASK_NOT_FOUND);
        }
        if (!task.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 状态转枚举名，不暴露数字
        TaskStatusEnum status = TaskStatusEnum.of(task.getStatus());
        if (status == null) {
            log.error("任务状态非法，taskId={}，status={}", taskId, task.getStatus());
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }

        TaskStatusVO vo = TaskStatusVO.builder()
                .status(status.name())
                .libraryId(task.getLibraryId())
                .build();

        // 3. 三个计数只在终态有值：SUCCESS 真实值，FAILED 补 0，进行中留 null
        if (status == TaskStatusEnum.SUCCESS) {
            vo.setImportedCount(task.getImportedCount());
            vo.setSkipCount(task.getSkipCount());
            vo.setPendingAnswerCount(task.getPendingAnswerCount());
        } else if (status == TaskStatusEnum.FAILED) {
            vo.setImportedCount(0);
            vo.setSkipCount(0);
            vo.setPendingAnswerCount(0);
            vo.setErrorCode(task.getErrorCode());
            vo.setErrorMsg(task.getErrorMsg());
        }
        return vo;
    }
}
