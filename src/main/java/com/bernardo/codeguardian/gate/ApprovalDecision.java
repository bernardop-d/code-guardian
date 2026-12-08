package com.bernardo.codeguardian.gate;

/**
 * Resultado do gate human-in-the-loop.
 *  - APPROVED: um humano (ou a politica de auto-aprovacao) liberou a acao.
 *  - REJECTED: um humano recusou a acao.
 *  - PENDING: nao ha humano disponivel para decidir; a acao fica retida e NADA e
 *    executado. E o default seguro: o sistema nunca escreve sozinho.
 */
public enum ApprovalDecision {
    APPROVED,
    REJECTED,
    PENDING
}
