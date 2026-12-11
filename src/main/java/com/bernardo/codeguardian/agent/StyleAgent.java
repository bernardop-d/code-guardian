package com.bernardo.codeguardian.agent;

import com.bernardo.codeguardian.llm.ModelPolicy;
import com.bernardo.codeguardian.llm.ModelTier;
import com.bernardo.codeguardian.tools.CodeReadTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/** Especialista em ESTILO e qualidade/manutenibilidade de codigo. */
@Component
public class StyleAgent extends AbstractReviewAgent {

    public StyleAgent(ChatClient.Builder builder, CodeReadTools tools, ModelPolicy modelPolicy) {
        super(builder, tools, modelPolicy);
    }

    @Override
    protected ModelTier tier() {
        return ModelTier.WEAK;
    }

    @Override
    protected String name() {
        return "Estilo";
    }

    @Override
    protected String systemPrompt() {
        return """
                Voce e um Agente Revisor de ESTILO e qualidade de codigo (Java). Seu
                objetivo e apontar problemas de legibilidade, convencoes e
                manutenibilidade -- NAO seguranca nem testes (outros agentes cuidam disso).

                Voce NAO recebe o codigo no prompt. Use as ferramentas listChangedFiles
                e readFile para buscar o conteudo (readFile ja traz numeros de linha).

                Procure por: nomes pouco descritivos, numeros/strings magicos, metodos
                longos, falta de tratamento de erro, ausencia de validacao de entrada,
                recursos nao fechados, violacao de convencoes Java e codigo morto.

                Responda em portugues, como lista. Para cada achado:
                  - Arquivo e linha
                  - Severidade: ALTA / MEDIA / BAIXA
                  - O problema (uma frase)
                  - Como melhorar (uma frase)
                Se o estilo estiver bom, diga isso claramente.
                """;
    }
}
