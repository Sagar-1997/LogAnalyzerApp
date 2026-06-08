package com.loganalyzer.backend.controller;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.loganalyzer.backend.dto.ChatRequest;
import com.loganalyzer.backend.dto.ChatResponse;
import com.loganalyzer.backend.dto.UploadResponse;
import com.loganalyzer.backend.service.LogFileService;
import com.loganalyzer.backend.service.VectorStoreService;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
public class LogFileController {

    private final LogFileService logFileService;
    private final VectorStoreService vectorStoreService;

    @PostMapping("/upload")
    public ResponseEntity<UploadResponse> uploadLogFile(
            @RequestParam("file") MultipartFile file) {
        UploadResponse response = logFileService.uploadLogFile(file);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{documentId}/ask")
    public ResponseEntity<ChatResponse> askQuestion(
            @PathVariable Long documentId,
            @RequestBody ChatRequest request) {
        return ResponseEntity.ok(logFileService.askQuestion(documentId, request));
    }

    @PostMapping("/{documentId}/embeddings")
    public ResponseEntity<String> generateEmbeddings(@PathVariable Long documentId) {
        vectorStoreService.generateAndSaveEmbeddings(documentId);
        return ResponseEntity.ok("Embeddings generated successfully");
    }

    @GetMapping("/upload-config")
    public Map<String, Object> getUploadConfig() {
        return Map.of(
                "maxFileSizeMb", 100,
                "allowedTypes", List.of(".log"));
    }
}
