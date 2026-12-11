package com.bernardo.codeguardian.llm;

/**
 * Nivel de capacidade que um agente pede, sem citar um modelo concreto. STRONG para
 * quem decide/raciocina ou escreve (seguranca, causa raiz, corretor); WEAK para coleta
 * e checagem mais mecanica (estilo, testes, log, metricas, mudancas). Quem traduz o
 * tier para um ID de modelo e a ModelPolicy, conforme o provedor ativo -- assim o
 * codigo do agente nunca conhece um modelo especifico e continua agnostico.
 */
public enum ModelTier {
    STRONG,
    WEAK
}
