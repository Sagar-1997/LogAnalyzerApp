package com.loganalyzer.backend.service;

import com.loganalyzer.backend.entity.LogChunk;
import com.loganalyzer.backend.repository.LogChunkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VectorStoreService {

    private final LogChunkRepository logChunkRepository;
    private final EmbeddingService embeddingService;
    private final JdbcTemplate jdbcTemplate;

    public void generateAndSaveEmbeddings(Long documentId) {

        List<LogChunk> chunks = logChunkRepository.findByDocumentIdOrderByChunkIndexAsc(documentId);

        for (LogChunk chunk : chunks) {
            float[] embedding = embeddingService.generateEmbedding(chunk.getChunkText());

            String vectorString = toVectorString(embedding);

            jdbcTemplate.update(
                    "UPDATE log_chunks SET embedding = ?::vector WHERE id = ?",
                    vectorString,
                    chunk.getId());
        }
    }

    public List<String> searchSimilarChunks(Long documentId,
            String question,
            int limit) {

        float[] embedding = embeddingService.generateEmbedding(question);

        String vectorString = toVectorString(embedding);

        String sql = """
                SELECT chunk_text
                FROM log_chunks
                WHERE document_id = ?
                AND embedding IS NOT NULL
                ORDER BY embedding <-> CAST(? AS vector)
                LIMIT ?
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getString("chunk_text"),
                documentId,
                vectorString,
                limit);
    }

    private String toVectorString(float[] embedding) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < embedding.length; i++) {
            builder.append(embedding[i]);
            if (i < embedding.length - 1) {
                builder.append(",");
            }
        }
        builder.append("]");
        return builder.toString();
    }
}
