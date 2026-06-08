package com.loganalyzer.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.loganalyzer.backend.entity.LogDocument;

public interface LogDocumentRepository extends JpaRepository<LogDocument, Long> {
}