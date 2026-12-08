package com.bernardo.codeguardian.gate;

import com.bernardo.codeguardian.audit.AuditTrail;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.Console;

/**
 * Gate human-in-the-loop: fica ANTES de qualquer acao que escreve/altera o mundo
 * (ex: fazer merge, aplicar um patch). O principio: o sistema de agentes pode
 * investigar e recomendar sozinho, mas nao executa uma acao de escrita sem um humano.
 *
 * Comportamento:
 *  - auto-approve=true -> aprova (util para demos/CI).
 *  - com console interativo -> pergunta ao humano (s/n).
 *  - sem console e sem auto-approve -> PENDING: a acao fica retida, nada e executado.
 */
@Component
public class HumanApprovalGate {

    private final AuditTrail audit;
    private final boolean autoApprove;

    public HumanApprovalGate(AuditTrail audit,
                             @Value("${codeguardian.human.auto-approve:false}") boolean autoApprove) {
        this.audit = audit;
        this.autoApprove = autoApprove;
    }

    public ApprovalDecision requestApproval(String runId, String action) {
        audit.record(runId, "GATE", "sistema", "Acao requer aprovacao humana: " + action);

        if (autoApprove) {
            audit.record(runId, "GATE", "auto", "Aprovado automaticamente (auto-approve=true): " + action);
            return ApprovalDecision.APPROVED;
        }

        Console console = System.console();
        if (console == null) {
            audit.record(runId, "GATE", "sistema",
                    "Sem console interativo: acao mantida PENDENTE. Nada executado sem um humano.");
            return ApprovalDecision.PENDING;
        }

        System.out.println();
        System.out.println(">>> ACAO QUE PRECISA DE APROVACAO HUMANA:");
        System.out.println("    " + action);
        System.out.print(">>> Aprovar? (s/n): ");
        String answer = console.readLine();
        boolean ok = answer != null && answer.strip().toLowerCase().startsWith("s");

        ApprovalDecision decision = ok ? ApprovalDecision.APPROVED : ApprovalDecision.REJECTED;
        audit.record(runId, "GATE", "humano", "Decisao humana: " + decision + " para acao: " + action);
        return decision;
    }
}
