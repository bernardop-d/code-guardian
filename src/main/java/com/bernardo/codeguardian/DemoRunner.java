package com.bernardo.codeguardian;

import com.bernardo.codeguardian.incident.IncidentOrchestrator;
import com.bernardo.codeguardian.orchestration.PullRequestPipeline;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Escolhe qual fluxo rodar na demo:
 *   codeguardian.demo=pr        -> quality gate de PR (default)
 *   codeguardian.demo=incident  -> investigacao de incidente
 */
@Component
public class DemoRunner implements CommandLineRunner {

    private final PullRequestPipeline prPipeline;
    private final IncidentOrchestrator incidentOrchestrator;
    private final String demo;

    public DemoRunner(PullRequestPipeline prPipeline,
                      IncidentOrchestrator incidentOrchestrator,
                      @Value("${codeguardian.demo:pr}") String demo) {
        this.prPipeline = prPipeline;
        this.incidentOrchestrator = incidentOrchestrator;
        this.demo = demo;
    }

    @Override
    public void run(String... args) {
        if ("incident".equalsIgnoreCase(demo)) {
            runIncident();
        } else {
            runPullRequest();
        }
    }

    private void runPullRequest() {
        System.out.println();
        System.out.println("============ CODE GUARDIAN - Quality Gate de PR ============");
        System.out.println("Revisores especialistas rodando em paralelo sobre samples/ ...");
        System.out.println();
        System.out.println(prPipeline.run(
                "Revise o Pull Request: analise todos os arquivos disponiveis para revisao."));
        System.out.println();
        System.out.println("============================================================");
        System.out.println();
    }

    private void runIncident() {
        System.out.println();
        System.out.println("============ CODE GUARDIAN - Investigacao de Incidente ============");
        System.out.println("Agentes em cadeia: logs -> metricas -> mudancas -> causa raiz ...");
        System.out.println();
        System.out.println(incidentOrchestrator.investigate());
        System.out.println();
        System.out.println("===================================================================");
        System.out.println();
    }
}
