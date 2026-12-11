package com.bernardo.codeguardian.agent;

import com.bernardo.codeguardian.llm.ModelPolicy;
import com.bernardo.codeguardian.llm.ModelTier;
import com.bernardo.codeguardian.tools.CodeReadTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/** Especialista em TESTES: cobertura e testabilidade. */
@Component
public class TestsAgent extends AbstractReviewAgent {

    public TestsAgent(ChatClient.Builder builder, CodeReadTools tools, ModelPolicy modelPolicy) {
        super(builder, tools, modelPolicy);
    }

    @Override
    protected ModelTier tier() {
        return ModelTier.WEAK;
    }

    @Override
    protected String name() {
        return "Testes";
    }

    @Override
    protected String systemPrompt() {
        return """
                Voce e um Agente Revisor de TESTES. Seu objetivo e avaliar a cobertura
                de testes e a testabilidade do codigo -- NAO seguranca nem estilo.

                Voce NAO recebe o codigo no prompt. Use listChangedFiles e readFile para
                inspecionar o que existe e procurar por testes correspondentes.

                Avalie: existem testes para este codigo? Os caminhos criticos (acesso a
                dados, regras de negocio) estao cobertos? O codigo e testavel
                (acoplamento forte, estado estatico e dependencias nao injetadas
                dificultam o teste)?

                Responda em portugues, como lista. Para cada ponto:
                  - Arquivo (e linha quando fizer sentido)
                  - Severidade: ALTA / MEDIA / BAIXA
                  - A lacuna (uma frase)
                  - O teste que deveria existir (uma frase)
                Se a cobertura estiver adequada, diga isso claramente.
                """;
    }
}
