package com.bernardo.codeguardian.incident;

import com.bernardo.codeguardian.audit.AuditTrail;
import com.bernardo.codeguardian.correction.CorrectorAgent;
import com.bernardo.codeguardian.gate.ApprovalDecision;
import com.bernardo.codeguardian.gate.HumanApprovalGate;
import com.bernardo.codeguardian.orchestration.ReviewOrchestrator;
import com.bernardo.codeguardian.orchestration.ReviewOutcome;
import com.bernardo.codeguardian.orchestration.ReviewWorkspace;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Locale;

/**
 * Fluxo completo de resposta a incidente, fechando o ciclo:
 *   1. investiga (cadeia de agentes -> causa raiz)
 *   2. se for grave ou de baixa confianca, escala para humano e para.
 *   3. se for leve/mediano e com confianca ok, o corretor gera uma correcao proposta.
 *   4. a correcao volta pro quality gate (os mesmos reviewers do PR).
 *   5. se passar, aplicar (merge) ainda depende do gate humano.
 *
 * Tudo sob o mesmo runId da investigacao, pra ficar tudo numa trilha so.
 */
@Component
public class IncidentResponsePipeline {

    private static final String BUGGY_FILE = "samples-incident/OrderService.java";

    private final IncidentOrchestrator incidentOrchestrator;
    private final CorrectorAgent corrector;
    private final ReviewOrchestrator reviewOrchestrator;
    private final ReviewWorkspace workspace;
    private final HumanApprovalGate gate;
    private final AuditTrail audit;

    public IncidentResponsePipeline(IncidentOrchestrator incidentOrchestrator,
                                    CorrectorAgent corrector,
                                    ReviewOrchestrator reviewOrchestrator,
                                    ReviewWorkspace workspace,
                                    HumanApprovalGate gate,
                                    AuditTrail audit) {
        this.incidentOrchestrator = incidentOrchestrator;
        this.corrector = corrector;
        this.reviewOrchestrator = reviewOrchestrator;
        this.workspace = workspace;
        this.gate = gate;
        this.audit = audit;
    }

    public String run() {
        IncidentOutcome incident = incidentOrchestrator.investigate();
        String runId = incident.runId();

        StringBuilder out = new StringBuilder();
        out.append(incident.rootCauseReport()).append("\n\n");

        if (!isAutoFixEligible(incident.rootCauseReport())) {
            audit.record(runId, "FIM", "sistema",
                    "Incidente grave ou de baixa confianca: escalado para humano, sem auto-correcao.");
            out.append("Decisao: grave ou baixa confianca -> escalado para um humano, sem tentar corrigir sozinho.");
            return footer(out, runId);
        }

        // Leve/mediano com confianca ok: o corretor propoe uma correcao.
        audit.record(runId, "CORRECAO", "Corretor", "Gerando correcao proposta");
        String fixSummary = corrector.propose("""
                Causa raiz da investigacao:
                %s

                O arquivo com o bug e: %s
                Gere a correcao proposta.
                """.formatted(incident.rootCauseReport(), BUGGY_FILE));
        out.append("--- Proposta do corretor ---\n").append(fixSummary).append("\n\n");

        // A correcao volta pro quality gate, agora apontando para proposed-fix/.
        Path anterior = workspace.reviewDir();
        workspace.setReviewDir(workspace.projectRoot().resolve("proposed-fix"));
        try {
            ReviewOutcome review = reviewOrchestrator.review(runId,
                    "Revise a correcao proposta disponivel para revisao.");
            out.append(review.verdictReport()).append("\n\n");

            if (!review.passed()) {
                audit.record(runId, "FIM", "sistema", "Correcao reprovada no quality gate. Nao aplicada.");
                out.append("Resultado: a correcao foi REPROVADA na revisao -> nao aplicada, escalar para humano.");
                return footer(out, runId);
            }

            // Passou na revisao: aplicar (merge) precisa de aprovacao humana.
            ApprovalDecision decision = gate.requestApproval(runId, "Aplicar a correcao e fazer merge do PR");
            switch (decision) {
                case APPROVED -> {
                    audit.record(runId, "ACAO", "sistema", "Correcao aplicada e merge feito (simulado).");
                    out.append("Resultado: aprovado -> correcao aplicada e merge feito (simulado).");
                }
                case REJECTED -> {
                    audit.record(runId, "FIM", "sistema", "Humano recusou a correcao. Nao aplicada.");
                    out.append("Resultado: humano recusou -> correcao nao aplicada.");
                }
                case PENDING -> {
                    audit.record(runId, "FIM", "sistema", "Aguardando aprovacao humana para aplicar a correcao.");
                    out.append("Resultado: correcao aprovada na revisao, aguardando aprovacao humana para aplicar.\n")
                            .append("(Rode com -Dcodeguardian.human.auto-approve=true para simular a aprovacao.)");
                }
            }
            return footer(out, runId);
        } finally {
            workspace.setReviewDir(anterior);
        }
    }

    /** So corrige sozinho incidentes que nao sao graves e com confianca razoavel. */
    private boolean isAutoFixEligible(String rootCause) {
        String up = rootCause == null ? "" : rootCause.toUpperCase(Locale.ROOT);
        boolean grave = up.contains("GRAVIDADE: GRAVE") || up.contains("GRAVIDADE:GRAVE");
        boolean baixaConfianca = up.contains("CONFIANCA: BAIXA") || up.contains("CONFIANCA:BAIXA")
                || up.contains("CONFIANÇA: BAIXA");
        return !grave && !baixaConfianca;
    }

    private String footer(StringBuilder out, String runId) {
        out.append("\n\n(Trilha de auditoria em ").append(audit.file())
                .append(" | runId=").append(runId).append(")");
        return out.toString();
    }
}
