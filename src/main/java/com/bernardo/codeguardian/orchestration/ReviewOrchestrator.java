package com.bernardo.codeguardian.orchestration;

import com.bernardo.codeguardian.agent.AbstractReviewAgent;
import com.bernardo.codeguardian.agent.ReviewResult;
import com.bernardo.codeguardian.agent.VerdictAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Orquestrador do fluxo de PR. E CODIGO DETERMINISTICO, nao um LLM: o gatilho ja diz
 * qual fluxo e, entao nao gastamos um modelo so para rotear.
 *
 * Padrao fan-out / fan-in:
 *   - fan-out: dispara os reviewers especialistas EM PARALELO (tarefas independentes).
 *   - fan-in: espera todos terminarem e entrega os relatorios ao agente Veredito.
 *
 * O Spring injeta a lista com todos os beans que estendem AbstractReviewAgent
 * (Seguranca, Estilo, Testes) -- adicionar um novo reviewer e so criar a classe.
 */
@Component
public class ReviewOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(ReviewOrchestrator.class);

    private final List<AbstractReviewAgent> reviewers;
    private final VerdictAgent verdictAgent;
    private final ExecutorService executor;

    public ReviewOrchestrator(List<AbstractReviewAgent> reviewers,
                              VerdictAgent verdictAgent,
                              ExecutorService reviewExecutor) {
        this.reviewers = reviewers;
        this.verdictAgent = verdictAgent;
        this.executor = reviewExecutor;
    }

    public String reviewPullRequest(String instruction) {
        long start = System.currentTimeMillis();
        log.info("Disparando {} reviewers em paralelo: {}", reviewers.size(),
                reviewers.stream().map(AbstractReviewAgent::displayName).toList());

        // fan-out: cada reviewer roda numa virtual thread, em paralelo
        List<CompletableFuture<ReviewResult>> futures = reviewers.stream()
                .map(agent -> CompletableFuture.supplyAsync(() -> agent.review(instruction), executor))
                .toList();

        // fan-in: espera todos
        List<ReviewResult> results = futures.stream()
                .map(CompletableFuture::join)
                .toList();

        log.info("Reviewers concluidos em {} ms. Consolidando veredito...",
                System.currentTimeMillis() - start);

        return verdictAgent.decide(results);
    }
}
