package com.loganalyzer.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.loganalyzer.backend.dto.ChatRequest;
import com.loganalyzer.backend.dto.ChatResponse;
import com.loganalyzer.backend.dto.UploadResponse;
import com.loganalyzer.backend.entity.LogChunk;
import com.loganalyzer.backend.entity.LogDocument;
import com.loganalyzer.backend.exception.FileUploadException;
import com.loganalyzer.backend.repository.LogChunkRepository;
import com.loganalyzer.backend.repository.LogDocumentRepository;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LogFileService {

    private static final long MAX_FILE_SIZE = 100 * 1024 * 1024;

    private final LogDocumentRepository logDocumentRepository;
    private final LogChunkRepository logChunkRepository;
    private final VectorStoreService vectorStoreService;
    private final AiAnswerService aiAnswerService;

    public UploadResponse uploadLogFile(MultipartFile file) {

        validateFile(file);

        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);

            LogDocument logDocument = LogDocument.builder()
                    .originalFileName(file.getOriginalFilename())
                    .fileSize(file.getSize())
                    .uploadedAt(LocalDateTime.now())
                    .content(content)
                    .build();

            LogDocument savedDocument = logDocumentRepository.save(logDocument);
            saveLogChunks(savedDocument.getId(), content);
            return new UploadResponse(
                    "File uploaded successfully",
                    savedDocument.getId(),
                    savedDocument.getOriginalFileName(),
                    savedDocument.getFileSize());

        } catch (Exception e) {
            throw new FileUploadException("Failed to upload file");
        }
    }

    private void saveLogChunks(Long documentId, String content) {

        String[] lines = content.split("\\R");

        int chunkSize = 50;
        int chunkIndex = 0;

        StringBuilder chunkBuilder = new StringBuilder();

        for (int i = 0; i < lines.length; i++) {
            chunkBuilder.append(lines[i]).append(System.lineSeparator());

            if ((i + 1) % chunkSize == 0 || i == lines.length - 1) {
                LogChunk chunk = LogChunk.builder()
                        .documentId(documentId)
                        .chunkText(chunkBuilder.toString())
                        .chunkIndex(chunkIndex++)
                        .createdAt(LocalDateTime.now())
                        .build();

                logChunkRepository.save(chunk);
                chunkBuilder.setLength(0);
            }
        }
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new FileUploadException("File cannot be empty");
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null || !fileName.toLowerCase().endsWith(".log")) {
            throw new FileUploadException("Upload only valid file format");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new FileUploadException("File size must be less than or equal to 100MB");
        }
    }

    public ChatResponse askQuestion(Long documentId, ChatRequest request) {

        String question = request.question();

        if (question == null || question.isBlank()) {
            return new ChatResponse("Question cannot be empty");
        }

        List<String> relevantChunks = vectorStoreService.searchSimilarChunks(documentId, question, 3);

        if (relevantChunks.isEmpty()) {
            return new ChatResponse("No relevant log data found. Please generate embeddings first.");
        }

        String context = String.join("\n\n", relevantChunks);

        String answer = aiAnswerService.generateAnswer(question, context);

        return new ChatResponse(answer);
    }
}