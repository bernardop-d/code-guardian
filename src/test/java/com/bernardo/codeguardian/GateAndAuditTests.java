package com.bernardo.codeguardian;

import com.bernardo.codeguardian.audit.AuditTrail;
import com.bernardo.codeguardian.gate.ApprovalDecision;
import com.bernardo.codeguardian.gate.HumanApprovalGate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes da logica do gate e da auditoria. Nao chamam o modelo, entao rodam no
 * build sem exigir a OPENAI_API_KEY.
 */
class GateAndAuditTests {

    @Test
    void auditTrailGravaLinhaJson(@TempDir Path tmp) throws IOException {
        Path logFile = tmp.resolve("audit.jsonl");
        AuditTrail audit = new AuditTrail(logFile.toString());

        audit.record("run1", "TESTE", "unit", "mensagem de teste");

        List<String> lines = Files.readAllLines(logFile);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("\"runId\":\"run1\""));
        assertTrue(lines.get(0).contains("\"summary\":\"mensagem de teste\""));
    }

    @Test
    void gateComAutoApproveAprova(@TempDir Path tmp) throws IOException {
        AuditTrail audit = new AuditTrail(tmp.resolve("a.jsonl").toString());
        HumanApprovalGate gate = new HumanApprovalGate(audit, true);

        ApprovalDecision decision = gate.requestApproval("run2", "merge");

        assertEquals(ApprovalDecision.APPROVED, decision);
    }

    @Test
    void gateSemConsoleESemAutoApproveFicaPendente(@TempDir Path tmp) throws IOException {
        // No JVM de teste nao ha console interativo (System.console() == null), entao
        // o default seguro deve ser PENDING: nada e executado sem um humano.
        AuditTrail audit = new AuditTrail(tmp.resolve("b.jsonl").toString());
        HumanApprovalGate gate = new HumanApprovalGate(audit, false);

        ApprovalDecision decision = gate.requestApproval("run3", "merge");

        assertEquals(ApprovalDecision.PENDING, decision);
    }
}
