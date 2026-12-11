package com.bernardo.codeguardian.incident;

import com.bernardo.codeguardian.llm.ModelPolicy;
import com.bernardo.codeguardian.llm.ModelTier;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

/**
 * Base dos agentes do fluxo de incidente. Igual aos reviewers, cada especialista so
 * define nome e system prompt. A diferenca e que aqui alguns agentes recebem
 * ferramentas (pra ler log/metricas/deploys) e o de causa raiz nao recebe nenhuma --
 * ele so raciocina em cima do que os outros ja trouxeram.
 */
public abstract class AbstractIncidentAgent {

    private final ChatClient chat;
    private final Object[] tools;
    private final String model;

    protected AbstractIncidentAgent(ChatClient.Builder builder, ModelPolicy modelPolicy, Object... tools) {
        this.chat = builder.build();
        this.tools = tools;
        this.model = modelPolicy.modelFor(tier());
    }

    protected abstract String name();

    protected abstract String systemPrompt();

    /** Nivel do modelo que este agente pede; a ModelPolicy resolve o ID concreto. */
    protected abstract ModelTier tier();

    /**
     * Recebe o contexto acumulado dos agentes anteriores (no fluxo sequencial) e
     * devolve a analise deste especialista.
     */
    public String analyze(String context) {
        var request = chat.prompt()
                .system(systemPrompt())
                .user(context)
                .options(ToolCallingChatOptions.builder().model(model).build());
        if (tools.length > 0) {
            request = request.tools(tools);
        }
        return request.call().content();
    }

    public String displayName() {
        return name();
    }
}
