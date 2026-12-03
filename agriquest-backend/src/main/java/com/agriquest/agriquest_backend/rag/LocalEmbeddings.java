package com.agriquest.agriquest_backend.rag;

import dev.langchain4j.model.embedding.onnx.allminilml6v2q.AllMiniLmL6V2QuantizedEmbeddingModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.*;
import java.util.ArrayList;

final class LocalEmbeddings implements EmbeddingModel {
    private final AllMiniLmL6V2QuantizedEmbeddingModel encoder = new AllMiniLmL6V2QuantizedEmbeddingModel();
    public int dimensions() { return 384; }
    public float[] embed(Document document) { return encoder.embed(document.getText()).content().vector(); }
    public EmbeddingResponse call(EmbeddingRequest request) {
        var result = new ArrayList<Embedding>();
        for (String text : request.getInstructions())
            result.add(new Embedding(encoder.embed(text).content().vector(), result.size()));
        return new EmbeddingResponse(result);
    }
}
