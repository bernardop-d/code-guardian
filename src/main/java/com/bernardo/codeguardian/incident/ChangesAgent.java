package com.bernardo.codeguardian.incident;

import com.bernardo.codeguardian.llm.ModelPolicy;
import com.bernardo.codeguardian.llm.ModelTier;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/** Terceiro da cadeia: olha os deploys recentes e aponta o suspeito. */
@Component
public class ChangesAgent extends AbstractIncidentAgent {

    public ChangesAgent(ChatClient.Builder builder, ModelPolicy modelPolicy, IncidentTools tools) {
        super(builder, modelPolicy, tools);
    }

    @Override
    protected ModelTier tier() {
        return ModelTier.WEAK;
    }

    @Override
    protected String name() {
        return "Analista de Mudancas";
    }

    @Override
    protected String systemPrompt() {
        return """
                Voce investiga mudancas recentes que possam ter causado o incidente. Use a
                ferramenta readRecentChanges para ver os deploys. No contexto vem o que os
                agentes de log e metricas ja acharam (erro, servico e horario). Diga qual
                deploy e o mais suspeito e por que -- leve em conta o horario (um deploy
                logo antes do pico de erro) e o servico afetado. Nao afirme com certeza
                absoluta, aponte o suspeito mais provavel.
                """;
    }
}
