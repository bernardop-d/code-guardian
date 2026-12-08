package com.bernardo.codeguardian.orchestration;

import com.bernardo.codeguardian.audit.AuditTrail;
import com.bernardo.codeguardian.gate.ApprovalDecision;
import com.bernardo.codeguardian.gate.HumanApprovalGate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Pipeline completo do quality gate de PR, com human-in-the-loop:
 *   1. revisa (reviewers em paralelo -> veredito)
 *   2. se BLOCK, para -- nao ha o que mergear.
 *   3. se PASS, a acao de escrita (merge) passa pelo gate humano antes de executar.
 *
 * Tudo registrado na trilha de auditoria sob um runId.
 */
@Component
public class PullRequestPipeline {

    private static final String MERGE_ACTION = "Fazer merge do PR na branch principal";

    private final ReviewOrchestrator orchestrator;
    private final HumanApprovalGate gate;
    private final AuditTrail audit;

    public PullRequestPipeline(ReviewOrchestrator orchestrator, HumanApprovalGate gate, AuditTrail audit) {
        this.orchestrator = orchestrator;
        this.gate = gate;
        this.audit = audit;
    }

    public String run(String instruction) {
        String runId = UUID.randomUUID().toString().substring(0, 8);
        audit.record(runId, "INICIO", "sistema", "Iniciando quality gate de PR");

        ReviewOutcome outcome = orchestrator.review(runId, instruction);

        StringBuilder out = new StringBuilder();
        out.append(outcome.verdictReport()).append("\n\n");

        if (!outcome.passed()) {
            audit.record(runId, "FIM", "sistema", "PR BLOQUEADO pelo quality gate. Nenhuma acao executada.");
            out.append("Resultado: PR BLOQUEADO -> nenhuma acao executada (nao ha o que mergear).");
            return withFooter(out, runId);
        }

        // PASS: a escrita (merge) precisa de aprovacao humana.
        ApprovalDecision decision = gate.requestApproval(runId, MERGE_ACTION);
        switch (decision) {
            case APPROVED -> {
                audit.record(runId, "ACAO", "sistema", "MERGE executado (simulado) apos aprovacao.");
                out.append("Resultado: aprovado -> merge executado (simulado).");
            }
            case REJECTED -> {
                audit.record(runId, "FIM", "sistema", "Merge recusado pelo humano. Nenhuma acao executada.");
                out.append("Resultado: humano recusou -> nenhuma acao executada.");
            }
            case PENDING -> {
                audit.record(runId, "FIM", "sistema", "Aguardando aprovacao humana. Merge nao executado.");
                out.append("Resultado: aguardando aprovacao humana -> merge NAO executado.\n")
                        .append("(Rode com -Dcodeguardian.human.auto-approve=true para simular a aprovacao,\n")
                        .append(" ou execute o jar num terminal interativo para aprovar com s/n.)");
            }
        }
        return withFooter(out, runId);
    }

    private String withFooter(StringBuilder out, String runId) {
        out.append("\n\n(Trilha de auditoria registrada em ")
                .append(audit.file())
                .append(" | runId=").append(runId).append(")");
        return out.toString();
    }
}
