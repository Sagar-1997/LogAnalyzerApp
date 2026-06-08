package com.loganalyzer.backend.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PgVectorInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void init() {

        jdbcTemplate.execute("""
                CREATE EXTENSION IF NOT EXISTS vector
                """);

        jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS log_chunks (
                    id BIGSERIAL PRIMARY KEY,
                    document_id BIGINT,
                    chunk_text TEXT,
                    chunk_index INTEGER,
                    created_at TIMESTAMP
                )
                """);

        jdbcTemplate.execute("""
                ALTER TABLE log_chunks
                ADD COLUMN IF NOT EXISTS embedding vector(1024)
                """);
    }
}