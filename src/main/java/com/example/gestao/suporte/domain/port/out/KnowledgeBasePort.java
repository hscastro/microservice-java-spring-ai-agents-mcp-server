package com.example.gestao.suporte.domain.port.out;

import java.util.List;

public interface KnowledgeBasePort {
    record KnowledgeSnippet(String source, String content) {}
    List<KnowledgeSnippet> searchRelevantRunbooks(String query, int topK);
}