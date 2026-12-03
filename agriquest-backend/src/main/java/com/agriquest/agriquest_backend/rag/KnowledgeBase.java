package com.agriquest.agriquest_backend.rag;

import org.flywaydb.core.Flyway;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class KnowledgeBase implements ApplicationRunner {
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger(KnowledgeBase.class);
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final ObjectMapper json;
    private final Path root;
    private final boolean enabled;
    private List<Document> corpus = List.of();
    private Map<String,Document> approved = Map.of();
    private PgVectorStore store;

    public KnowledgeBase(JdbcTemplate jdbc, TransactionTemplate tx, ObjectMapper json,
                         @Value("${agribot.rag.path:../knowledge}") String path,
                         @Value("${agribot.rag.enabled:false}") boolean enabled) {
        this.jdbc=jdbc; this.tx=tx; this.json=json; this.root=Path.of(path); this.enabled=enabled;
    }

    public void run(ApplicationArguments args) {
        if (!enabled) return;
        try {
            corpus=Corpus.load(root,json);
            approved=corpus.stream().collect(Collectors.toUnmodifiableMap(Document::getId,d -> d));
            LOG.info("Approved {} knowledge chunks", corpus.size());
            Boolean ready=jdbc.queryForObject("select exists(select 1 from pg_extension e join pg_namespace n on n.oid=e.extnamespace where e.extname='vector' and n.nspname='public')", Boolean.class);
            if (!Boolean.TRUE.equals(ready)) { LOG.info("Using local passage search; pgvector is unavailable"); return; }
            var encoder=new LocalEmbeddings();
            Flyway.configure().dataSource(jdbc.getDataSource()).schemas("agriquest_rag")
                    .locations("classpath:db/rag").load().migrate();
            var vector=PgVectorStore.builder(jdbc,encoder).schemaName("agriquest_rag").vectorTableName("chunks")
                    .dimensions(encoder.dimensions()).initializeSchema(false).build();
            tx.executeWithoutResult(status -> synchronizeIndex(vector));
            store=vector;
        } catch (Exception | LinkageError ex) {
            LOG.warn("Knowledge initialization incomplete: {}",ex.getClass().getSimpleName());
        }
    }

    private void synchronizeIndex(PgVectorStore vector) {
        jdbc.execute("select pg_advisory_xact_lock(71590213)");
        var ids=new HashSet<>(jdbc.queryForList("select id::text from agriquest_rag.chunks",String.class));
        var pending=corpus.stream().filter(d -> !ids.contains(d.getId())).toList();
        for (int i=0;i<pending.size();i+=32) vector.add(pending.subList(i,Math.min(i+32,pending.size())));
        ids.removeAll(approved.keySet());
        if (!ids.isEmpty()) vector.delete(List.copyOf(ids));
        LOG.info("Vector index ready: {} approved chunks, {} embedded this run", corpus.size(), pending.size());
    }

    public List<Document> retrieve(String question,String snapshot) {
        if (corpus.isEmpty()) return List.of();
        String query=question;
        if (!snapshot.isEmpty()) {
            var data=json.readTree(snapshot);
            if (data.path("route").asString("").equals("/farm")) query+=" virtual farm "+data.path("liveFarm").path("cropId").asString("");
            else query+=" "+data.path("topic").asString("");
        }
        if (store!=null) {
            try {
                return store.similaritySearch(SearchRequest.builder().query(query).topK(3).similarityThreshold(0.43).build())
                    .stream().map(d -> approved.get(d.getId())).filter(Objects::nonNull).toList();
            } catch (RuntimeException ex) { LOG.warn("Vector search unavailable; using local passages"); }
        }
        return localSearch(query,corpus);
    }

    static List<Document> localSearch(String query,List<Document> docs) {
        var terms=new HashSet<>(Arrays.asList(query.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")));
        terms.removeIf(t -> t.length()<3 || Set.of("what","why","how","the","for","and","are","does","with","useful","can","that","this","about","please","explain").contains(t));
        if (terms.isEmpty()) return List.of();
        record Hit(Document doc,double score) {}
        return docs.stream().map(d -> {
            String text=d.getText().toLowerCase(Locale.ROOT);
            long matches=terms.stream().filter(text::contains).count();
            double score=matches;
            String previous = "";
            for (String word : query.toLowerCase(Locale.ROOT).split("\\s+")) {
                if (terms.contains(previous) && terms.contains(word) && text.contains(previous + " " + word)) score += 2;
                previous = word;
            }
            return new Hit(d,score);
        }).filter(h -> h.score()>=Math.min(2,terms.size()))
          .sorted(Comparator.comparingDouble(Hit::score).reversed()).limit(3).map(Hit::doc).toList();
    }

    public static String references(List<Document> docs) {
        var out=new StringBuilder();
        for (var doc:docs) {
            var m=doc.getMetadata();
            out.append("[").append(docs.indexOf(doc)+1).append("] ").append(m.get("title"))
               .append(", ").append(m.get("location")).append(" — ").append(m.get("url")).append("\n");
        }
        return out.toString().strip();
    }

    public String evidence(List<Document> docs) {
        if (!enabled) return "";
        if (docs.isEmpty()) return "No relevant approved passage was retrieved. Be explicit about evidence gaps.";
        var passages=new StringBuilder();
        for (int i=0;i<docs.size();i++) passages.append("[").append(i+1).append("] ").append(docs.get(i).getText()).append("\n");
        return passages.toString();
    }
}
