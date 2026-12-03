# AgriBot knowledge base

AgriBot searches six publisher PDFs and the AgriQuest learner manual. The source manifest records each approved revision, publisher URL, topic and title. PDF citations count pages from the beginning of the file, including covers. The manual uses section names. Check individual publisher terms before redistributing PDFs.

## Run locally

From the project root, start the backend in a terminal that has the existing database credentials and Groq configuration:

```powershell
cd agriquest-backend
.\mvnw.cmd spring-boot:run
```

In a second terminal, run `npm.cmd run dev` from `agriquest-frontend`. Sign in, open AgriBot and ask **Why is drip irrigation useful for sustainable farming?** Check the Sources block against the cited PDF pages. Related reading accompanies the rule-based fallback if Groq is unavailable.

The backend defaults to `AGRIBOT_RAG_ENABLED=true` and resolves `../knowledge` from its working directory. For another working directory or packaged deployment, set `AGRIBOT_KNOWLEDGE_DIR` to the absolute path of the deployed knowledge folder. Existing `GROQ_API_KEY` and `GROQ_MODEL` settings control generation. Embeddings use the bundled English all-MiniLM-L6-v2 quantized model locally on CPU. Retrieval quality for Telugu or Hindi queries can vary because the documents and encoder are English.

## Enable semantic retrieval

In pgAdmin connect to the existing **agriquest** database and run:

```sql
SELECT name, default_version, installed_version
FROM pg_available_extensions WHERE name = 'vector';
```

An empty result means the server needs extension files matching its PostgreSQL major version, platform and architecture. Follow the [pgvector installation instructions](https://github.com/pgvector/pgvector#installation) for that server. When the extension is available, a privileged account can run:

```sql
CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public;
```

Restart the backend. On startup it checks for vector in public before running Flyway in the separate agriquest_rag schema. The application database account needs permission to create and manage that schema. Initial indexing uses CPU and can take several minutes. Look for **Vector index ready** in the backend log, then check:

```sql
SELECT count(*) AS indexed_passages, min(vector_dims(embedding)) AS dimensions
FROM agriquest_rag.chunks;
```

Expect 384 dimensions. Each chat retrieves up to three cosine-similar chunks. If pgvector is missing or fails, the backend searches the same approved passages by words and phrases. If the corpus cannot load, chat can still answer with a knowledge-gap instruction. H2 tests exercise this behavior independently of the local PostgreSQL installation.

## Add, revise or retire a source

1. Review the publisher, scope, reuse terms and text quality. Save the publisher's PDF under agriculture, or a UTF-8 Markdown or text guide under platform. PDFs need a selectable text layer. Markdown headings establish citation sections.
2. Add or edit the entry in sources.json. Give it a stable lowercase document ID, meaningful title, topic, source URL, relative file path and SHA-256 digest. In PowerShell use `(Get-FileHash -Algorithm SHA256 .\agriculture\filename.pdf).Hash.ToLowerInvariant()` from this directory.
3. Restart the backend. It checks every approved digest before publishing the corpus. Updated passages are embedded and stale entries are removed from the managed chunks table in one transaction. Unchanged IDs reuse their stored embeddings. To retire a source remove its manifest entry and restart.
4. Ask a question covered by the document and inspect its citation. An isolated PostgreSQL installation with pgvector is appropriate for testing ingestion. Run `.\mvnw.cmd test` from the backend directory for the H2 and mocked Groq tests.
