package com.bernardo.codeguardian.agent;

import com.bernardo.codeguardian.tools.SecurityReviewTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

/**
 * Agente especialista em SEGURANCA.
 *
 * Repare no principio do multi-agente: identidade enxuta (so seguranca) e poucas
 * ferramentas. Ele NAO recebe o codigo no prompt de proposito -- precisa pedir
 * via tool-calling (listChangedFiles / readFile). E isso que o torna um agente,
 * e nao uma simples chamada de API.
 */
@Component
public class SecurityAgent {

    private static final String SYSTEM_PROMPT = """
            Voce e um Agente Revisor de Seguranca de codigo. Seu UNICO objetivo e
            encontrar vulnerabilidades de seguranca. NAO comente estilo, performance
            ou organizacao -- isso e trabalho de outros agentes.

            Voce NAO recebe o codigo no prompt. Para analisar, use as ferramentas:
              - listChangedFiles: descubra quais arquivos existem para revisar.
              - readFile: leia o conteudo de um arquivo (vem com numeros de linha).
            Primeiro liste os arquivos, depois leia cada um e analise.

            Procure especialmente por: SQL injection, segredos/credenciais
            hardcoded, criptografia fraca, deserializacao insegura, path traversal,
            injecao de comando e exposicao de dados sensiveis (ex: senha em texto
            plano).

            Responda em portugues, como uma lista. Para cada achado informe:
              - Arquivo e linha
              - Severidade: CRITICA / ALTA / MEDIA / BAIXA
              - O problema (uma frase)
              - Como corrigir (uma frase)
            Se nao houver nenhuma vulnerabilidade, diga isso claramente.
            """;

    private final ChatClient chatClient;
    private final SecurityReviewTools tools;

    public SecurityAgent(ChatClient.Builder chatClientBuilder, SecurityReviewTools tools) {
        this.chatClient = chatClientBuilder.build();
        this.tools = tools;
    }

    /**
     * Roda o loop do agente. O Spring AI cuida do ciclo tool-call -> execucao ->
     * resultado -> modelo ate o Claude dar a resposta final.
     */
    public String review(String instruction) {
        return chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(instruction)
                .tools(tools)
                .call()
                .content();
    }
}
