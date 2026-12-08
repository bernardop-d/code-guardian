package com.bernardo.codeguardian.orchestration;

import com.bernardo.codeguardian.agent.ReviewResult;

import java.util.List;

/**
 * Resultado consolidado do fluxo de revisao: os relatorios dos reviewers, o texto
 * do veredito e se o PR passou (PASS) ou foi bloqueado (BLOCK).
 */
public record ReviewOutcome(List<ReviewResult> reviews, String verdictReport, boolean passed) {
}
