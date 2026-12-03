package com.agriquest.agriquest_backend.rag;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="AGRIBOT_VERIFY_INDEX", matches="true")
class IndexedKnowledgeTests {
    @Test void dripIrrigationReturnsIndexedPassagesWithCitations() {
        var env = System.getenv();
        var db = new DriverManagerDataSource(env.getOrDefault("SPRING_DATASOURCE_URL",
                "jdbc:postgresql://localhost:5432/agriquest"),env.getOrDefault("SPRING_DATASOURCE_USERNAME","postgres"),
                env.getOrDefault("SPRING_DATASOURCE_PASSWORD",env.get("PGPASSWORD")));
        var jdbc = new JdbcTemplate(db);
        var encoder = new LocalEmbeddings();
        var store = PgVectorStore.builder(jdbc,encoder).schemaName("agriquest_rag").vectorTableName("chunks")
                .dimensions(encoder.dimensions()).initializeSchema(false).build();
        var hits = store.similaritySearch(SearchRequest.builder().query("Why is drip irrigation useful for sustainable farming?")
                .topK(3).similarityThreshold(0.43).build());
        assertFalse(hits.isEmpty());
        assertTrue(hits.stream().anyMatch(doc -> doc.getText().toLowerCase(java.util.Locale.ROOT).contains("drip")));
        for (var hit : hits) {
            for (var field : java.util.List.of("title","url","location","documentId"))
                assertFalse(hit.getMetadata().get(field).toString().isBlank());
        }
    }
}
