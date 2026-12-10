package com.example.gestao.suporte.infraestructure.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import com.example.gestao.suporte.domain.port.out.KnowledgeBasePort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.DefaultApplicationArguments;

@ExtendWith(MockitoExtension.class)
class KnowledgeInfrastructureTest {

    @Mock
    private VectorStore vectorStore;

    @Test
    void shouldMapSimilaritySearchResultsToKnowledgeSnippets() {
        VectorStoreKnowledgeAdapter adapter = new VectorStoreKnowledgeAdapter(vectorStore);
        Document docWithSource = new Document("Regra checkout", Map.of("source", "runbook-payments.md"));
        Document docWithoutSource = new Document("Regra genérica", Map.of());

        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(docWithSource, docWithoutSource));

        List<KnowledgeBasePort.KnowledgeSnippet> results = adapter.searchRelevantRunbooks("checkout 500", 3);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).source()).isEqualTo("runbook-payments.md");
        assertThat(results.get(0).content()).isEqualTo("Regra checkout");
        assertThat(results.get(1).source()).isEqualTo("unknown");
    }

    @Test
    void shouldIngestInitialRunbooksOnStartup() {
        KnowledgeIngestionRunner runner = new KnowledgeIngestionRunner(vectorStore);

        runner.run(new DefaultApplicationArguments());

        verify(vectorStore).add(argThat(docs -> docs.size() == 3));
    }
}