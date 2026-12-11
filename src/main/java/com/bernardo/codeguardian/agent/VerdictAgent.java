package com.bernardo.codeguardian.agent;

import com.bernardo.codeguardian.llm.ModelPolicy;
import com.bernardo.codeguardian.llm.ModelTier;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Agente VEREDITO (fan-in): recebe os relatorios dos tres reviewers e decide se o
 * PR passa ou e bloqueado. Nao tem ferramentas -- e puro raciocinio sobre o que os
 * especialistas reportaram.
 */
@Component
public class VerdictAgent {

    private static final String SYSTEM_PROMPT = """
            Voce e o agente VEREDITO de um quality gate de Pull Request. Voce recebe os
            relatorios de tres reviewers especialistas: Seguranca, Estilo e Testes.

            Sua tarefa:
            1. Consolidar os achados num unico relatorio, agrupados por categoria.
            2. Decidir o veredito segundo UMA regra estrita. Bloqueie (BLOCK) somente se:
               (a) houver achado do agente de SEGURANCA com severidade CRITICA ou ALTA; ou
               (b) o agente de TESTES relatar um teste JA EXISTENTE que esta FALHANDO.
               Em qualquer outro caso, o veredito e PASS.

            Para NAO bloquear errado, preste atencao:
               - Severidade atribuida pelos agentes de ESTILO e TESTES NAO bloqueia,
                 mesmo que eles marquem ALTA ou CRITICA. So a severidade do agente de
                 SEGURANCA conta para bloquear.
               - "Falta de teste", "lacuna de cobertura", "nao ha teste para X" sao
                 OBSERVACAO, nunca BLOCK. Isso e diferente de um teste que ja existe e
                 esta quebrando (esse sim bloqueia).
               - Achado de estilo e sempre observacao.

            Formato da resposta (portugues):
              - Primeira linha EXATAMENTE: "VEREDITO: PASS" ou "VEREDITO: BLOCK"
              - Segunda linha: o motivo em uma frase.
              - Depois: resumo consolidado por categoria (Seguranca / Estilo / Testes),
                mantendo as referencias de arquivo:linha.
            Nao invente achados; use apenas o que os reviewers reportaram.
            """;

    private final ChatClient chatClient;
    private final String model;

    public VerdictAgent(ChatClient.Builder builder, ModelPolicy modelPolicy) {
        this.chatClient = builder.build();
        this.model = modelPolicy.modelFor(ModelTier.STRONG);
    }

    public String decide(List<ReviewResult> results) {
        String joined = results.stream()
                .map(r -> "### Relatorio do agente: " + r.agent() + "\n" + r.report())
                .collect(Collectors.joining("\n\n"));

        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user("Relatorios dos especialistas:\n\n" + joined)
                .options(ChatOptions.builder().model(model).build())
                .call()
                .content();
    }
}
