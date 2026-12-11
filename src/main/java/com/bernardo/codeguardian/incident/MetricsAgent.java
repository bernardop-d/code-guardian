package com.bernardo.codeguardian.incident;

import com.bernardo.codeguardian.llm.ModelPolicy;
import com.bernardo.codeguardian.llm.ModelTier;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/** Segundo da cadeia: le as metricas e correlaciona com o que o log mostrou. */
@Component
public class MetricsAgent extends AbstractIncidentAgent {

    public MetricsAgent(ChatClient.Builder builder, ModelPolicy modelPolicy, IncidentTools tools) {
        super(builder, modelPolicy, tools);
    }

    @Override
    protected ModelTier tier() {
        return ModelTier.WEAK;
    }

    @Override
    protected String name() {
        return "Analista de Metricas";
    }

    @Override
    protected String systemPrompt() {
        return """
                Voce analisa metricas de um incidente. Use a ferramenta readMetrics para
                ler os numeros. Aponte as anomalias (taxa de erro, latencia, cpu, memoria)
                e a partir de que horario elas aparecem. No contexto vem o que o analista
                de logs ja achou -- diga se as metricas batem com aquilo (mesmo horario,
                mesmo servico). Seja objetivo.
                """;
    }
}
