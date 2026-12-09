package com.qimo.service.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.ImportTaskMapper;
import com.qimo.mapper.LibraryMapper;
import com.qimo.mapper.QuestionMapper;
import com.qimo.parser.DocxParserRegistry;
import com.qimo.parser.DocxQuestionParser;
import com.qimo.parser.ParseResult;
import com.qimo.pojo.dto.QuestionCandidateDTO;
import com.qimo.pojo.entity.ImportTask;
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.entity.Question;
import com.qimo.pojo.support.OptionJson;
import com.qimo.service.ImportTaskWorker;
import com.qimo.support.OssStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

@Slf4j
@Service
public class ImportTaskWorkerImpl implements ImportTaskWorker {

    /** 单个题库的题目上限，超出整份失败 */
    private static final int MAX_QUESTIONS = 1000;
    /** 批量插入的每批条数 */
    private static final int BATCH_SIZE = 500;

    @Autowired
    private DocxParserRegistry parserRegistry;

    @Autowired
    private ImportTaskMapper importTaskMapper;

    @Autowired
    private LibraryMapper libraryMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private OssStorage ossStorage;

    @Autowired
    private PlatformTransactionManager transactionManager;

    /** 领取任务、解析文档、写入题库并回填任务状态。 */
    @Override
    public void run(Long taskId) {
        // 1. 原子领取，改到 1 行才算拿到任务
        if (importTaskMapper.updateStatusToProcessing(taskId) != 1L) {
            log.info("本次未领取到任务，taskId={}", taskId);
            return;
        }
        try {
            ImportTask task = importTaskMapper.selectById(taskId);
            if (task == null) {
                throw new IllegalStateException("领取后未查到任务，taskId=" + taskId);
            }

            // 2. 按题型取解析器，在事务外下载并解析
            DocxQuestionParser parser = parserRegistry.require(task.getQuestionType());
            ParseResult parsed;
            try (InputStream in = ossStorage.getDocx(task.getFileKey())) {
                parsed = parser.parse(in);
            }

            // 3. 一个事务写入题库、题目和任务结果
            saveResult(task, parsed);
        } catch (BaseException ex) {
            markFailed(taskId, ex.getCode(), ex.getMessage());
        } catch (Exception ex) {
            log.error("导入任务执行失败，taskId={}", taskId, ex);
            markFailed(taskId, CodeEnum.SYSTEM_ERROR.getCode(),
                    CodeEnum.SYSTEM_ERROR.getMessage());
        }
    }

    /** 在同一事务里创建题库、批量写题并回填任务结果。 */
    private void saveResult(ImportTask task, ParseResult parsed) {
        List<QuestionCandidateDTO> candidates = parsed.questions();

        // 1. 业务上限在入库侧挡，解析器不承担这条规则
        if (candidates.isEmpty()) {
            throw new BaseException(CodeEnum.PARSE_FAILED, "文档中没有可导入的题目");
        }
        if (candidates.size() > MAX_QUESTIONS) {
            throw new BaseException(CodeEnum.QUESTION_LIMIT_EXCEEDED);
        }

        LocalDateTime now = LocalDateTime.now();
        Library library = Library.builder()
                .userId(task.getUserId())
                .title(buildTitle(task.getFileName()))
                .questionType(task.getQuestionType())
                .questionCount(candidates.size())
                .createTime(now)
                .updateTime(now)
                .build();

        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> {
            // 2. 先建题库，拿到自增 id
            int row = libraryMapper.insertLibrary(library);
            if ( row!= 1 || library.getId() == null) {
                throw new IllegalStateException("创建题库失败");
            }

            // 3. 组装题目：seq 从 1 连续编号，空答案计入待补
            List<Question> questions = new ArrayList<>(candidates.size());
            int pendingAnswerCount = 0;
            int seq = 0;
            for (QuestionCandidateDTO candidate : candidates) {
                String answer = normalizeAnswer(candidate.getRawAnswer());
                if (answer == null) {
                    pendingAnswerCount++;
                }
                questions.add(Question.builder()
                        .libraryId(library.getId())
                        .seq(++seq)
                        .type(task.getQuestionType())
                        .stem(candidate.getStem())
                        .options(OptionJson.toJson(candidate.getOptions()))
                        .answer(answer)
                        .analysis(candidate.getAnalysis())
                        .createTime(now)
                        .updateTime(now)
                        .build());
            }

            // 4. 分批写入
            for (int start = 0; start < questions.size(); start += BATCH_SIZE) {
                int end = Math.min(start + BATCH_SIZE, questions.size());
                List<Question> batch = questions.subList(start, end);
                if (questionMapper.insertBatch(batch) != batch.size()) {
                    throw new IllegalStateException("题目写入数量不一致");
                }
            }

            // 5. 回填任务；返回 0 说明状态已被改过，必须回滚，避免留下孤儿题库
            int rows = importTaskMapper.updateStatusToSuccess(
                    task.getId(), library.getId(), candidates.size(),
                    parsed.skipCount(), pendingAnswerCount);
            if (rows != 1) {
                throw new IllegalStateException("任务状态更新失败，taskId=" + task.getId());
            }
        });
    }

    /** 题库标题只做去扩展名，长度由上传侧 120 字符限制保证。 */
    private String buildTitle(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "未命名题库";
        }
        String title = fileName;
        if (title.toLowerCase(Locale.ROOT).endsWith(".docx")) {
            title = title.substring(0, title.length() - ".docx".length()).strip();
        }
        return title.isBlank() ? "未命名题库" : title;
    }

    /** 解析器的紧凑答案 "AC" 转成入库约定的 "A,C"（升序、无空格）；空答案保持 null。 */
    private String normalizeAnswer(String rawAnswer) {
        if (rawAnswer == null || rawAnswer.isBlank()) {
            return null;
        }
        // 同一答案只能有一种入库形态，否则判分时字符串比较会误判
        TreeSet<Character> letters = new TreeSet<>();
        for (char letter : rawAnswer.toUpperCase(Locale.ROOT).toCharArray()) {
            if (letter >= 'A' && letter <= 'Z') {
                letters.add(letter);
            }
        }
        if (letters.isEmpty()) {
            return null;
        }
        StringBuilder answer = new StringBuilder();
        for (char letter : letters) {
            if (answer.length() > 0) {
                answer.append(',');
            }
            answer.append(letter);
        }
        return answer.toString();
    }

    /** 事务回滚后单独写失败状态，避免被回滚一起撤销。 */
    private void markFailed(Long taskId, String code, String message) {
        int rows = importTaskMapper.updateStatusToFailed(taskId, code, message);
        if (rows != 1) {
            log.warn("任务失败状态未更新，taskId={}，errorCode={}", taskId, code);
        }
    }
}
