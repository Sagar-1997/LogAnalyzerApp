package com.loganalyzer.backend.service;

import com.loganalyzer.backend.dto.ChatRequest;
import com.loganalyzer.backend.dto.ChatResponse;
import com.loganalyzer.backend.dto.UploadResponse;
import com.loganalyzer.backend.entity.LogDocument;
import com.loganalyzer.backend.exception.FileUploadException;
import com.loganalyzer.backend.repository.LogChunkRepository;
import com.loganalyzer.backend.repository.LogDocumentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LogFileServiceTest {

    @Mock
    private LogDocumentRepository logDocumentRepository;

    @Mock
    private LogChunkRepository logChunkRepository;

    @Mock
    private VectorStoreService vectorStoreService;

    @Mock
    private AiAnswerService aiAnswerService;

    @InjectMocks
    private LogFileService logFileService;

    @Test
    void uploadLogFile_savesDocumentAndChunks() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "application.log",
                "text/plain",
                "line1\nline2\nline3\n".getBytes());

        LogDocument savedDocument = LogDocument.builder()
                .id(1L)
                .originalFileName("application.log")
                .fileSize((long) file.getSize())
                .uploadedAt(LocalDateTime.now())
                .content(new String(file.getBytes()))
                .build();

        when(logDocumentRepository.save(any(LogDocument.class))).thenReturn(savedDocument);

        UploadResponse response = logFileService.uploadLogFile(file);

        assertThat(response.documentId()).isEqualTo(1L);
        assertThat(response.fileName()).isEqualTo("application.log");
        assertThat(response.fileSize()).isEqualTo((long) file.getSize());

        verify(logDocumentRepository).save(any(LogDocument.class));
        verify(logChunkRepository, atLeastOnce()).save(any());
    }

    @Test
    void uploadLogFile_rejectsNonLogFile() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "application.txt",
                "text/plain",
                "hello".getBytes());

        assertThrows(FileUploadException.class, () -> logFileService.uploadLogFile(file));

        verifyNoInteractions(logDocumentRepository, logChunkRepository);
    }

    @Test
    void askQuestion_returnsValidationMessageWhenQuestionBlank() {
        ChatResponse response = logFileService.askQuestion(1L, new ChatRequest(" "));

        assertThat(response.answer()).isEqualTo("Question cannot be empty");
    }

    @Test
    void askQuestion_returnsNoDataWhenEmbeddingsMissing() {
        when(vectorStoreService.searchSimilarChunks(1L, "why did it fail", 3)).thenReturn(List.of());

        ChatResponse response = logFileService.askQuestion(1L, new ChatRequest("why did it fail"));

        assertThat(response.answer()).isEqualTo("No relevant log data found. Please generate embeddings first.");
    }

    @Test
    void askQuestion_forwardsRequestToAiAnswerService() {
        when(vectorStoreService.searchSimilarChunks(1L, "why crash", 3)).thenReturn(List.of("line1", "line2"));
        when(aiAnswerService.generateAnswer(eq("why crash"), any(String.class))).thenReturn("AI answer");

        ChatResponse response = logFileService.askQuestion(1L, new ChatRequest("why crash"));

        assertThat(response.answer()).isEqualTo("AI answer");
    }
}
