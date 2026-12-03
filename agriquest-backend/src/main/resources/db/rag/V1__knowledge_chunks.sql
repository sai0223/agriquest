CREATE TABLE chunks (
    id uuid PRIMARY KEY,
    content text NOT NULL,
    metadata json NOT NULL,
    embedding public.vector(384) NOT NULL
);
CREATE INDEX chunks_document_id ON chunks ((metadata->>'documentId'));
