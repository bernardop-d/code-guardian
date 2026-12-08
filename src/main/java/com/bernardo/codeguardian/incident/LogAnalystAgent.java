package com.bernardo.codeguardian.incident;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/** Primeiro da cadeia: le o log e extrai os erros relevantes. */
@Component
public class LogAnalystAgent extends AbstractIncidentAgent {

    public LogAnalystAgent(ChatClient.Builder builder, IncidentTools tools) {
        super(builder, tools);
    }

    @Override
    protected String name() {
        return "Analista de Logs";
    }

    @Override
    protected String systemPrompt() {
        return """
                Voce analisa logs de incidente. Use a ferramenta readLog para ler o log.
                Extraia os erros e excecoes relevantes: a mensagem, a classe/metodo e a
                linha quando aparecer, e a partir de que horario comecaram. Seja objetivo,
                nao especule ainda sobre a causa -- isso e de outro agente.
                """;
    }
}
