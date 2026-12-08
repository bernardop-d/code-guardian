package com.bernardo.codeguardian.agent;

/**
 * Resultado do trabalho de um agente reviewer: o nome do especialista e o relatorio
 * que ele produziu. E o que o orquestrador coleta no fan-in e entrega ao Veredito.
 */
public record ReviewResult(String agent, String report) {
}
