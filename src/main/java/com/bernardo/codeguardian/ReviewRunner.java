package com.bernardo.codeguardian;

import com.bernardo.codeguardian.orchestration.PullRequestPipeline;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Demo: dispara o quality gate de PR completo (3 reviewers em paralelo -> veredito
 * -> gate human-in-the-loop) sobre a pasta samples/ e imprime o resultado.
 */
@Component
public class ReviewRunner implements CommandLineRunner {

    private final PullRequestPipeline pipeline;

    public ReviewRunner(PullRequestPipeline pipeline) {
        this.pipeline = pipeline;
    }

    @Override
    public void run(String... args) {
        System.out.println();
        System.out.println("============ CODE GUARDIAN - Quality Gate de PR ============");
        System.out.println("Revisores especialistas rodando em paralelo sobre samples/ ...");
        System.out.println();

        String resultado = pipeline.run(
                "Revise o Pull Request: analise todos os arquivos disponiveis para revisao.");

        System.out.println(resultado);
        System.out.println();
        System.out.println("============================================================");
        System.out.println();
    }
}
