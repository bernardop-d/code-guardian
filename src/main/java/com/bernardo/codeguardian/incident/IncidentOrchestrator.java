package com.bernardo.codeguardian.incident;

import com.bernardo.codeguardian.audit.AuditTrail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Orquestrador do fluxo de incidente. Aqui os agentes rodam EM CADEIA SEQUENCIAL,
 * nao em paralelo: cada um usa o resultado do anterior. Log -> Metricas -> Mudancas
 * -> Causa Raiz. Paralelizar aqui nao faria sentido, porque o agente de metricas
 * precisa do que o de log achou pra correlacionar, e assim por diante.
 *
 * (Esse e o contraste com o fluxo de PR, onde os reviewers sao independentes e rodam
 * em paralelo.)
 */
@Component
public class IncidentOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(IncidentOrchestrator.class);

    private final LogAnalystAgent logAnalyst;
    private final MetricsAgent metricsAgent;
    private final ChangesAgent changesAgent;
    private final RootCauseAgent rootCauseAgent;
    private final AuditTrail audit;

    public IncidentOrchestrator(LogAnalystAgent logAnalyst,
                                MetricsAgent metricsAgent,
                                ChangesAgent changesAgent,
                                RootCauseAgent rootCauseAgent,
                                AuditTrail audit) {
        this.logAnalyst = logAnalyst;
        this.metricsAgent = metricsAgent;
        this.changesAgent = changesAgent;
        this.rootCauseAgent = rootCauseAgent;
        this.audit = audit;
    }

    public String investigate() {
        String runId = UUID.randomUUID().toString().substring(0, 8);
        audit.record(runId, "INICIO", "sistema", "Iniciando investigacao de incidente");

        String logFindings = logAnalyst.analyze("Analise o log do incidente.");
        audit.record(runId, "INCIDENTE", logAnalyst.displayName(), "Log analisado");

        String metricsFindings = metricsAgent.analyze("""
                Achados do analista de logs:
                %s

                Agora analise as metricas e diga se batem com isso.
                """.formatted(logFindings));
        audit.record(runId, "INCIDENTE", metricsAgent.displayName(), "Metricas analisadas");

        String changesFindings = changesAgent.analyze("""
                Achados ate agora.

                [Logs]
                %s

                [Metricas]
                %s

                Agora olhe os deploys recentes e aponte o suspeito.
                """.formatted(logFindings, metricsFindings));
        audit.record(runId, "INCIDENTE", changesAgent.displayName(), "Mudancas analisadas");

        String rootCause = rootCauseAgent.analyze("""
                Investigacao do incidente. Feche a causa raiz com base nestes achados.

                [Logs]
                %s

                [Metricas]
                %s

                [Mudancas]
                %s
                """.formatted(logFindings, metricsFindings, changesFindings));
        audit.record(runId, "CAUSA_RAIZ", rootCauseAgent.displayName(), "Causa raiz formulada");
        audit.record(runId, "FIM", "sistema", "Investigacao concluida");

        return """
                %s

                (Trilha de auditoria em %s | runId=%s)
                """.formatted(rootCause, audit.file(), runId);
    }
}
