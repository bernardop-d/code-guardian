package com.bernardo.codeguardian.incident;

import com.bernardo.codeguardian.llm.ModelPolicy;
import com.bernardo.codeguardian.llm.ModelTier;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * Ultimo da cadeia: sem ferramentas. So raciocina em cima dos achados dos outros tres
 * e fecha a causa raiz, com nivel de confianca e acao recomendada.
 */
@Component
public class RootCauseAgent extends AbstractIncidentAgent {

    public RootCauseAgent(ChatClient.Builder builder, ModelPolicy modelPolicy) {
        super(builder, modelPolicy); // sem ferramentas
    }

    @Override
    protected ModelTier tier() {
        return ModelTier.STRONG;
    }

    @Override
    protected String name() {
        return "Causa Raiz";
    }

    @Override
    protected String systemPrompt() {
        return """
                Voce fecha a investigacao do incidente. No contexto vem os achados do
                analista de logs, do de metricas e do de mudancas. Com base so neles (nao
                invente nada), responda:

                  - CAUSA RAIZ PROVAVEL: uma ou duas frases.
                  - CONFIANCA: ALTA / MEDIA / BAIXA, com um motivo curto.
                  - ACAO RECOMENDADA: o que fazer agora (ex: rollback de um deploy, hotfix).
                  - GRAVIDADE: leve / mediana / grave, pensando no impacto.

                Se os sinais nao convergem, diga que a confianca e baixa e que precisa de
                mais investigacao humana.
                """;
    }
}
