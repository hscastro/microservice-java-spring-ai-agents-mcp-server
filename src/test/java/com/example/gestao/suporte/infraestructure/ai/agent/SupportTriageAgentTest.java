package com.example.gestao.suporte.infraestructure.ai.agent;


import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import com.example.gestao.suporte.infraestructure.ai.agents.SupportTriageAgent;
import com.example.gestao.suporte.infraestructure.ai.tools.TicketAgentTools;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

class SupportTriageAgentTest {

    @Test
    void shouldInvokeChatClientWithTicketIdAndReturnResponse() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class, RETURNS_SELF);
        ChatClient chatClient = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec requestSpec = mock(ChatClient.ChatClientRequestSpec.class, RETURNS_SELF);
        ChatClient.CallResponseSpec callResponseSpec = mock(ChatClient.CallResponseSpec.class);
        TicketAgentTools tools = mock(TicketAgentTools.class);

        when(builder.build()).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callResponseSpec);
        when(callResponseSpec.content()).thenReturn("Triagem concluída.");

        SupportTriageAgent agent = new SupportTriageAgent(builder, tools);
        UUID ticketId = UUID.randomUUID();

        String output = agent.triageTicket(ticketId);

        assertThat(output).isEqualTo("Triagem concluída.");
        verify(builder).defaultTools(tools);
        verify(requestSpec).user(anyString());
        verify(builder).defaultSystem(any(String.class));
    }
}
