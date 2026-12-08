package com.bernardo.codeguardian;

import com.bernardo.codeguardian.audit.AuditTrail;
import com.bernardo.codeguardian.correction.CorrectorAgent;
import com.bernardo.codeguardian.gate.ApprovalDecision;
import com.bernardo.codeguardian.gate.HumanApprovalGate;
import com.bernardo.codeguardian.incident.IncidentOrchestrator;
import com.bernardo.codeguardian.incident.IncidentOutcome;
import com.bernardo.codeguardian.incident.IncidentResponsePipeline;
import com.bernardo.codeguardian.orchestration.ReviewOrchestrator;
import com.bernardo.codeguardian.orchestration.ReviewOutcome;
import com.bernardo.codeguardian.orchestration.ReviewWorkspace;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Testa a decisao do fluxo de resposta a incidente com tudo mockado: so corrige
 * sozinho incidentes leves/medianos com confianca ok; grave ou baixa confianca escala
 * pra humano; e se a correcao nao passar na revisao, nao vai pro gate.
 */
class IncidentResponsePipelineTest {

    private final IncidentOrchestrator incidentOrchestrator = mock(IncidentOrchestrator.class);
    private final CorrectorAgent corrector = mock(CorrectorAgent.class);
    private final ReviewOrchestrator reviewOrchestrator = mock(ReviewOrchestrator.class);
    private final ReviewWorkspace workspace = mock(ReviewWorkspace.class);
    private final HumanApprovalGate gate = mock(HumanApprovalGate.class);
    private final AuditTrail audit = mock(AuditTrail.class);

    private final IncidentResponsePipeline pipeline = new IncidentResponsePipeline(
            incidentOrchestrator, corrector, reviewOrchestrator, workspace, gate, audit);

    private void stubWorkspace() {
        when(workspace.reviewDir()).thenReturn(Path.of("samples"));
        when(workspace.projectRoot()).thenReturn(Path.of(".").toAbsolutePath().normalize());
    }

    @Test
    void incidenteGraveEhEscaladoSemTentarCorrigir() {
        when(incidentOrchestrator.investigate()).thenReturn(
                new IncidentOutcome("run1", "CAUSA RAIZ: X\nCONFIANCA: ALTA\nGRAVIDADE: grave"));

        String resultado = pipeline.run();

        assertTrue(resultado.toLowerCase().contains("escalado"));
        verifyNoInteractions(corrector);
        verify(reviewOrchestrator, never()).review(anyString(), anyString());
        verify(gate, never()).requestApproval(anyString(), anyString());
    }

    @Test
    void incidenteMedianoComCorrecaoAprovadaEhAplicado() {
        when(incidentOrchestrator.investigate()).thenReturn(
                new IncidentOutcome("run2", "CAUSA RAIZ: X\nCONFIANCA: ALTA\nGRAVIDADE: mediana"));
        stubWorkspace();
        when(corrector.propose(anyString())).thenReturn("troquei A por B");
        when(reviewOrchestrator.review(anyString(), anyString()))
                .thenReturn(new ReviewOutcome(List.of(), "VEREDITO: PASS", true));
        when(gate.requestApproval(anyString(), anyString())).thenReturn(ApprovalDecision.APPROVED);

        String resultado = pipeline.run();

        verify(corrector).propose(anyString());
        verify(reviewOrchestrator).review(eq("run2"), anyString());
        verify(gate).requestApproval(eq("run2"), anyString());
        assertTrue(resultado.toLowerCase().contains("aplicad"));
    }

    @Test
    void correcaoReprovadaNaRevisaoNaoVaiProGate() {
        when(incidentOrchestrator.investigate()).thenReturn(
                new IncidentOutcome("run3", "CAUSA RAIZ: X\nCONFIANCA: MEDIA\nGRAVIDADE: leve"));
        stubWorkspace();
        when(corrector.propose(anyString())).thenReturn("tentei corrigir");
        when(reviewOrchestrator.review(anyString(), anyString()))
                .thenReturn(new ReviewOutcome(List.of(), "VEREDITO: BLOCK", false));

        String resultado = pipeline.run();

        verify(gate, never()).requestApproval(anyString(), anyString());
        assertTrue(resultado.toUpperCase().contains("REPROVADA"));
    }
}
