package com.example.gestao.suporte.infraestructure.knowledge;

import com.example.gestao.suporte.domain.port.out.KnowledgeBasePort;
import java.util.List;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

@Component
public class VectorStoreKnowledgeAdapter implements KnowledgeBasePort {

    private final VectorStore vectorStore;

    public VectorStoreKnowledgeAdapter(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Override
    public List<KnowledgeSnippet> searchRelevantRunbooks(String query, int topK) {
        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(topK)
                .similarityThreshold(0.65)
                .build();

        return vectorStore.similaritySearch(request).stream()
                .map(doc -> new KnowledgeBasePort.KnowledgeSnippet(
                        String.valueOf(doc.getMetadata().getOrDefault("source", "unknown")),
                        doc.getText()
                ))
                .toList();
    }
}
