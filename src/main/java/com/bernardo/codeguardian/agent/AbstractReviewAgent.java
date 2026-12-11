package com.bernardo.codeguardian.agent;

import com.bernardo.codeguardian.llm.ModelPolicy;
import com.bernardo.codeguardian.llm.ModelTier;
import com.bernardo.codeguardian.tools.CodeReadTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

/**
 * Base dos agentes reviewers especialistas. Toda a mecanica (montar o ChatClient,
 * rodar o loop de tool-calling, empacotar o resultado) fica aqui; cada especialista
 * so define sua IDENTIDADE enxuta: um nome e um system prompt focado.
 *
 * E o principio do multi-agente em codigo: nao copiamos tres agentes quase iguais --
 * parametrizamos a especialidade.
 */
public abstract class AbstractReviewAgent {

    private final ChatClient chatClient;
    private final CodeReadTools tools;
    private final String model;

    protected AbstractReviewAgent(ChatClient.Builder chatClientBuilder, CodeReadTools tools,
                                  ModelPolicy modelPolicy) {
        this.chatClient = chatClientBuilder.build();
        this.tools = tools;
        this.model = modelPolicy.modelFor(tier());
    }

    /** Nome curto do especialista (ex: "Seguranca"). */
    protected abstract String name();

    /** System prompt que define a especialidade enxuta do agente. */
    protected abstract String systemPrompt();

    /** Nivel do modelo que este especialista pede; a ModelPolicy resolve o ID concreto. */
    protected abstract ModelTier tier();

    /** Roda o loop do agente (tool-calling via Spring AI) e empacota o relatorio. */
    public ReviewResult review(String instruction) {
        String report = chatClient.prompt()
                .system(systemPrompt())
                .user(instruction)
                .tools(tools)
                .options(ToolCallingChatOptions.builder().model(model).build())
                .call()
                .content();
        return new ReviewResult(name(), report);
    }

    public String displayName() {
        return name();
    }
}
