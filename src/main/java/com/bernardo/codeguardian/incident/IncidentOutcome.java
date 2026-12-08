package com.bernardo.codeguardian.incident;

/** Resultado da investigacao de incidente: o id da execucao e o relatorio de causa raiz. */
public record IncidentOutcome(String runId, String rootCauseReport) {
}
