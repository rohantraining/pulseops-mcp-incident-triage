package com.pulseops.pulseops_mcp.agent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class IncidentTriageService {

    private static final Logger log = LoggerFactory.getLogger(IncidentTriageService.class);

    private final ChatClient chatClient;

    public record TriageResult(
            String requestId,
            long durationMs,
            String response
    ) {}

    public IncidentTriageService(
            ChatClient.Builder chatClientBuilder,
            ObjectProvider<ToolCallbackProvider> toolCallbackProviders
    ) {
        ChatClient.Builder builder = chatClientBuilder
                .defaultSystem("""
                        You are an incident triage assistant for a payment gateway system.
                        Use your MCP tools to check service health, recent deployments, and logs before answering.
                        Cite exact timestamps, error messages, and config changes.
                        Do NOT call createIncidentTicket unless the user explicitly says "APPROVED_CREATE_TICKET".
                        """);

        List<ToolCallbackProvider> providers = toolCallbackProviders.orderedStream().toList();
        if (!providers.isEmpty()) {
            builder.defaultTools(providers.toArray(new ToolCallbackProvider[0]));
        }

        this.chatClient = builder.build();
    }

    public TriageResult ask(String prompt) {
        String requestId = UUID.randomUUID().toString().substring(0, 8);
        long startNs = System.nanoTime();
        log.info("[Triage reqId={}] Starting triage request", requestId);
        try {
            String answer = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
            log.info("[Triage reqId={}] Completed in {} ms", requestId, elapsedMs);
            return new TriageResult(requestId, elapsedMs, answer);
        } catch (RuntimeException ex) {
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
            log.error("[Triage reqId={}] Failed after {} ms: {}", requestId, elapsedMs, ex.getMessage());
            throw ex;
        }
    }
}