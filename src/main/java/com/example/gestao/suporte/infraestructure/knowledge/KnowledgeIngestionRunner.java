package com.example.gestao.suporte.infraestructure.knowledge;


import java.util.List;
import java.util.Map;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;


@Component
@ConditionalOnProperty(
        name = "app.knowledge.ingestion.enabled",
        havingValue = "true",
        matchIfMissing = false
)
public class KnowledgeIngestionRunner implements ApplicationRunner {

    private final VectorStore vectorStore;

    public KnowledgeIngestionRunner(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<Document> runbooks = List.of(
                new Document(
                        "Runbook Pagamentos: Erros HTTP 500 ou timeout no serviço de checkout " +
                                "em horário comercial devem ser classificados como CRITICAL. " +
                                "Escalonar imediatamente para o time Core-Payments.",
                        Map.of("source", "runbook-payments.md", "team", "core-payments")
                ),
                new Document(
                        "Runbook SSO / Autenticação: Falhas HTTP 502 intermitentes no login federado " +
                                "são classificadas como HIGH se houver login local como contorno, " +
                                "ou CRITICAL se bloquear 100% dos acessos.",
                        Map.of("source", "runbook-sso.md", "team", "identity")
                ),
                new Document(
                        "Política de SLA: Dúvidas de uso, ajustes visuais ou relatórios sem impacto " +
                                "em faturamento são classificadas como LOW (SLA 48h).",
                        Map.of("source", "sla-policy.md", "team", "service-desk")
                )
        );

        vectorStore.add(runbooks);
    }
}