package com.bernardo.codeguardian;

import com.bernardo.codeguardian.orchestration.ReviewOrchestrator;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Demo da Fase 1: dispara o quality gate de PR (3 reviewers em paralelo + Veredito)
 * sobre a pasta samples/ e imprime o veredito consolidado.
 */
@Component
public class ReviewRunner implements CommandLineRunner {

    private final ReviewOrchestrator orchestrator;

    public ReviewRunner(ReviewOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @Override
    public void run(String... args) {
        System.out.println();
        System.out.println("============ CODE GUARDIAN - Quality Gate de PR ============");
        System.out.println("Revisores especialistas rodando em paralelo sobre samples/ ...");
        System.out.println();

        String veredito = orchestrator.reviewPullRequest(
                "Revise o Pull Request: analise todos os arquivos disponiveis para revisao.");

        System.out.println(veredito);
        System.out.println();
        System.out.println("============================================================");
        System.out.println();
    }
}
