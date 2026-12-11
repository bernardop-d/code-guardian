package com.bernardo.codeguardian.correction;

import com.bernardo.codeguardian.llm.ModelPolicy;
import com.bernardo.codeguardian.llm.ModelTier;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.stereotype.Component;

/**
 * Agente corretor: o unico que escreve. Pega a causa raiz, le o arquivo com o bug e
 * gera uma versao corrigida na pasta proposed-fix/. Ele NAO aplica em producao, so
 * propoe -- a aplicacao depende do quality gate e do gate humano.
 */
@Component
public class CorrectorAgent {

    private static final String SYSTEM_PROMPT = """
            Voce corrige incidentes de codigo. No contexto vem a causa raiz da
            investigacao e o caminho do arquivo com o bug.

            Passos:
              1. Use readSource para ler o arquivo com o bug.
              2. Faca a MENOR correcao que resolve a causa raiz, sem reescrever o resto
                 do arquivo nem mudar comportamento alheio ao bug.
              3. Use writeProposedFix para salvar o arquivo inteiro ja corrigido, com o
                 mesmo nome (sem o caminho), na pasta proposed-fix.

            No fim, explique em 2 ou 3 linhas o que voce mudou e por que resolve o
            problema. Nao aplique nada em producao -- isso e so uma proposta.
            """;

    private final ChatClient chatClient;
    private final CorrectorTools tools;
    private final String model;

    public CorrectorAgent(ChatClient.Builder builder, CorrectorTools tools, ModelPolicy modelPolicy) {
        this.chatClient = builder.build();
        this.tools = tools;
        this.model = modelPolicy.modelFor(ModelTier.STRONG);
    }

    public String propose(String context) {
        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(context)
                .tools(tools)
                .options(ToolCallingChatOptions.builder().model(model).build())
                .call()
                .content();
    }
}
