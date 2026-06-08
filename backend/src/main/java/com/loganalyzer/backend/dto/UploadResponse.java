package com.loganalyzer.backend.dto;

public record UploadResponse(
        String message,
        Long documentId,
        String fileName,
        long fileSize) {
}