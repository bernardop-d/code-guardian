package com.bernardo.codeguardian;

import com.bernardo.codeguardian.incident.IncidentResponsePipeline;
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
    private final IncidentResponsePipeline incidentPipeline;
    private final String demo;

    public DemoRunner(PullRequestPipeline prPipeline,
                      IncidentResponsePipeline incidentPipeline,
                      @Value("${codeguardian.demo:none}") String demo) {
        this.prPipeline = prPipeline;
        this.incidentPipeline = incidentPipeline;
        this.demo = demo;
    }

    @Override
    public void run(String... args) {
        if ("incident".equalsIgnoreCase(demo)) {
            runIncident();
        } else if ("pr".equalsIgnoreCase(demo)) {
            runPullRequest();
        }
        // "none": nao roda demo, so deixa o servidor no ar esperando o webhook.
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
        System.out.println("============ CODE GUARDIAN - Resposta a Incidente ============");
        System.out.println("Investiga (logs -> metricas -> mudancas -> causa raiz), e se for");
        System.out.println("leve/mediano o corretor propoe o fix, que volta pro quality gate.");
        System.out.println();
        System.out.println(incidentPipeline.run());
        System.out.println();
        System.out.println("==============================================================");
        System.out.println();
    }
}
