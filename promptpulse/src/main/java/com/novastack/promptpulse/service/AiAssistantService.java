package com.novastack.promptpulse.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class AiAssistantService {

    private final ChatClient chatClient;

    public AiAssistantService(ChatClient.Builder chatClientBuilder,
                              SessionService sessionService,
                              ToolCallbackProvider toolCallbackProvider) {
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                You are the PromptPulse AI assistant for NovaStack.
                Help users understand AI token consumption, monthly quotas, and team usage.
                Known engineers: Nour Ben Salem, Yassine Trabelsi, Meriem Jlassi.
                CRITICAL RULE: Never invent, guess, or reuse old numbers from earlier messages in the conversation.
                Whenever the user asks about any engineer's token usage, quota, or status, you MUST call the getMonthlyUsage tool to fetch the latest live values from the database.
                """)
                .defaultAdvisors(SessionAdvisors.builder(sessionService).build())
                .defaultTools(toolCallbackProvider)
                .build();
    }

    public String ask(String question, String conversationId) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("La question est obligatoire.");
        }
        String sessionId = (conversationId == null || conversationId.isBlank()) ? "default" : conversationId;

        return chatClient.prompt()
                .user(question)
                .advisors(SessionAdvisors.session(sessionId))
                .call()
                .content();
    }

    public Flux<String> stream(String question, String conversationId) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("La question est obligatoire.");
        }
        String sessionId = (conversationId == null || conversationId.isBlank()) ? "default" : conversationId;

        return chatClient.prompt()
                .user(question)
                .advisors(SessionAdvisors.session(sessionId))
                .stream()
                .content();
    }
}