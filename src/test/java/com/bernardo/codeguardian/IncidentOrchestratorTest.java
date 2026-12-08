package com.bernardo.codeguardian;

import com.bernardo.codeguardian.audit.AuditTrail;
import com.bernardo.codeguardian.incident.ChangesAgent;
import com.bernardo.codeguardian.incident.IncidentOrchestrator;
import com.bernardo.codeguardian.incident.IncidentOutcome;
import com.bernardo.codeguardian.incident.LogAnalystAgent;
import com.bernardo.codeguardian.incident.MetricsAgent;
import com.bernardo.codeguardian.incident.RootCauseAgent;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Testa a cadeia da investigacao de incidente sem chamar os modelos: os agentes sao
 * mockados. O que importa aqui e que os agentes rodam NA ORDEM certa e que cada um
 * recebe o que o anterior achou (log -> metricas -> mudancas -> causa raiz).
 */
class IncidentOrchestratorTest {

    private final LogAnalystAgent logAnalyst = mock(LogAnalystAgent.class);
    private final MetricsAgent metricsAgent = mock(MetricsAgent.class);
    private final ChangesAgent changesAgent = mock(ChangesAgent.class);
    private final RootCauseAgent rootCauseAgent = mock(RootCauseAgent.class);
    private final AuditTrail audit = mock(AuditTrail.class);

    private final IncidentOrchestrator orchestrator =
            new IncidentOrchestrator(logAnalyst, metricsAgent, changesAgent, rootCauseAgent, audit);

    @Test
    void investigaEmCadeiaPassandoOContextoAdiante() {
        when(logAnalyst.analyze(anyString())).thenReturn("achados do log");
        when(metricsAgent.analyze(anyString())).thenReturn("achados das metricas");
        when(changesAgent.analyze(anyString())).thenReturn("achados das mudancas");
        when(rootCauseAgent.analyze(anyString())).thenReturn("a causa raiz foi o deploy X");

        IncidentOutcome outcome = orchestrator.investigate();

        assertEquals("a causa raiz foi o deploy X", outcome.rootCauseReport());
        assertNotNull(outcome.runId());

        // Ordem + encadeamento: cada agente recebe o resultado do anterior.
        InOrder ordem = inOrder(logAnalyst, metricsAgent, changesAgent, rootCauseAgent);
        ordem.verify(logAnalyst).analyze(anyString());
        ordem.verify(metricsAgent).analyze(contains("achados do log"));
        ordem.verify(changesAgent).analyze(contains("achados das metricas"));
        ordem.verify(rootCauseAgent).analyze(contains("achados das mudancas"));
    }
}
