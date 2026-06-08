package com.loganalyzer.backend.service;

import com.loganalyzer.backend.entity.LogChunk;
import com.loganalyzer.backend.repository.LogChunkRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VectorStoreServiceTest {

    @Mock
    private LogChunkRepository logChunkRepository;

    @Mock
    private EmbeddingService embeddingService;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private VectorStoreService vectorStoreService;

    @Test
    void generateAndSaveEmbeddings_updatesBackendVectorColumn() {
        LogChunk chunk = LogChunk.builder()
                .id(42L)
                .chunkText("sample log text")
                .build();

        when(logChunkRepository.findByDocumentIdOrderByChunkIndexAsc(1L)).thenReturn(List.of(chunk));
        when(embeddingService.generateEmbedding("sample log text")).thenReturn(new float[] { 0.1f, 0.2f, 0.3f });

        vectorStoreService.generateAndSaveEmbeddings(1L);

        verify(jdbcTemplate).update(
                eq("UPDATE log_chunks SET embedding = ?::vector WHERE id = ?"),
                eq("[0.1,0.2,0.3]"),
                eq(42L));
    }

    @Test
    void searchSimilarChunks_returnsMatchingChunkTexts() {
        when(embeddingService.generateEmbedding("how to fix this")).thenReturn(new float[] { 0.2f, 0.4f });
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), anyLong(), anyString(), anyInt()))
                .thenReturn(List.of("chunk A", "chunk B"));

        List<String> results = vectorStoreService.searchSimilarChunks(2L, "how to fix this", 2);

        assertThat(results).containsExactly("chunk A", "chunk B");
        verify(jdbcTemplate).query(anyString(), any(RowMapper.class), eq(2L), eq("[0.2,0.4]"), eq(2));
    }
}
