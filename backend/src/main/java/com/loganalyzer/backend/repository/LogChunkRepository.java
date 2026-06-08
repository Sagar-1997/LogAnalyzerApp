package com.loganalyzer.backend.repository;

import com.loganalyzer.backend.entity.LogChunk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LogChunkRepository extends JpaRepository<LogChunk, Long> {

    List<LogChunk> findByDocumentIdOrderByChunkIndexAsc(Long documentId);
}