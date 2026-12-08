package com.bernardo.codeguardian.incident;

import org.springframework.ai.chat.client.ChatClient;

/**
 * Base dos agentes do fluxo de incidente. Igual aos reviewers, cada especialista so
 * define nome e system prompt. A diferenca e que aqui alguns agentes recebem
 * ferramentas (pra ler log/metricas/deploys) e o de causa raiz nao recebe nenhuma --
 * ele so raciocina em cima do que os outros ja trouxeram.
 */
public abstract class AbstractIncidentAgent {

    private final ChatClient chat;
    private final Object[] tools;

    protected AbstractIncidentAgent(ChatClient.Builder builder, Object... tools) {
        this.chat = builder.build();
        this.tools = tools;
    }

    protected abstract String name();

    protected abstract String systemPrompt();

    /**
     * Recebe o contexto acumulado dos agentes anteriores (no fluxo sequencial) e
     * devolve a analise deste especialista.
     */
    public String analyze(String context) {
        var request = chat.prompt().system(systemPrompt()).user(context);
        if (tools.length > 0) {
            request = request.tools(tools);
        }
        return request.call().content();
    }

    public String displayName() {
        return name();
    }
}
