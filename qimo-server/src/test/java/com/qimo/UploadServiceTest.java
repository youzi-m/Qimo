package com.qimo;

import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.ImportTaskMapper;
import com.qimo.mapper.LibraryMapper;
import com.qimo.pojo.entity.ImportTask;
import com.qimo.pojo.vo.UploadVO;
import com.qimo.service.impl.UploadServiceImpl;
import com.qimo.support.ImportTaskDispatcher;
import com.qimo.support.OssStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UploadServiceTest {
    private final UploadServiceImpl service = new UploadServiceImpl();
    private final ImportTaskMapper tasks = mock(ImportTaskMapper.class);
    private final OssStorage storage = mock(OssStorage.class);
    private final ImportTaskDispatcher dispatcher = mock(ImportTaskDispatcher.class);
    private final PlatformTransactionManager tx = mock(PlatformTransactionManager.class);
    private final MockMultipartFile file = new MockMultipartFile("file", "试卷.docx", null, new byte[]{'P', 'K', 1});

    @BeforeEach
    void setUp() {
        UserContext.setUserId(7L);
        ReflectionTestUtils.setField(service, "importTaskMapper", tasks);
        ReflectionTestUtils.setField(service, "libraryMapper", mock(LibraryMapper.class));
        ReflectionTestUtils.setField(service, "ossStorage", storage);
        ReflectionTestUtils.setField(service, "importTaskDispatcher", dispatcher);
        ReflectionTestUtils.setField(service, "transactionManager", tx);
        ReflectionTestUtils.setField(service, "pendingLimit", 100);
        // MyBatis 查不到题库时返回 null，显式覆盖 Mockito 对 Long 的默认值 0。
        when(tasks.selectReusableLibraryId(eq(7L), anyString())).thenReturn(null);
        when(tx.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
    }

    @AfterEach
    void clearUser() { UserContext.clear(); }

    @Test
    void createTaskAndDispatchAfterCommit() {
        when(tasks.insertTask(any())).thenAnswer(call -> {
            ImportTask task = call.getArgument(0);
            assertEquals("试卷.docx", task.getFileName());
            assertEquals("choice", task.getQuestionType());
            assertEquals(0, task.getStatus());
            task.setId(88L);
            return 1;
        });
        UploadVO result = service.upload(file, "choice");
        assertFalse(result.getReused());
        assertEquals(88L, result.getTaskId());
        assertNull(result.getLibraryId());
        var order = inOrder(storage, tasks, tx, dispatcher);
        order.verify(storage).putDocx(startsWith("qimo/docx/"), any(), eq(3L));
        order.verify(tasks).insertTask(any());
        order.verify(tx).commit(any());
        order.verify(dispatcher).trySubmit(88L);
    }

    @Test
    void existingLibrarySkipsOssAndTask() {
        when(tasks.selectReusableLibraryId(eq(7L), anyString())).thenReturn(12L);
        UploadVO result = service.upload(file, "choice");
        assertTrue(result.getReused());
        assertEquals(12L, result.getLibraryId());
        assertNull(result.getTaskId());
        verifyNoInteractions(storage, dispatcher, tx);
    }

    @Test
    void finalAdmissionRejectsAndCleansObject() {
        when(tasks.countPending()).thenReturn(99L, 100L);
        BaseException error = assertThrows(BaseException.class, () -> service.upload(file, "choice"));
        assertEquals("A0503", error.getCode());
        verify(tx).rollback(any());
        verify(storage).deleteDocxBestEffort(startsWith("qimo/docx/"));
        verify(tasks, never()).insertTask(any());
        verifyNoInteractions(dispatcher);
    }

    @Test
    void repeatedCheckReusesLibraryAndCleansObject() {
        when(tasks.selectReusableLibraryId(eq(7L), anyString())).thenReturn(null, 12L);
        assertEquals(12L, service.upload(file, "choice").getLibraryId());
        verify(storage).deleteDocxBestEffort(startsWith("qimo/docx/"));
        verify(tasks, never()).insertTask(any());
        verifyNoInteractions(dispatcher);
    }

    @Test
    void badHeaderFailsBeforeDatabaseAndOss() {
        var invalid = new MockMultipartFile("file", "试卷.docx", null, new byte[]{1, 2});
        BaseException error = assertThrows(BaseException.class, () -> service.upload(invalid, "choice"));
        assertEquals("A0408", error.getCode());
        verifyNoInteractions(tasks, storage, dispatcher);
    }
}
