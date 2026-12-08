package com.bernardo.codeguardian.orchestration;

import com.bernardo.codeguardian.agent.AbstractReviewAgent;
import com.bernardo.codeguardian.agent.ReviewResult;
import com.bernardo.codeguardian.agent.VerdictAgent;
import com.bernardo.codeguardian.audit.AuditTrail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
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
 * Cada passo e registrado na trilha de auditoria.
 */
@Component
public class ReviewOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(ReviewOrchestrator.class);

    private final List<AbstractReviewAgent> reviewers;
    private final VerdictAgent verdictAgent;
    private final ExecutorService executor;
    private final AuditTrail audit;

    public ReviewOrchestrator(List<AbstractReviewAgent> reviewers,
                              VerdictAgent verdictAgent,
                              ExecutorService reviewExecutor,
                              AuditTrail audit) {
        this.reviewers = reviewers;
        this.verdictAgent = verdictAgent;
        this.executor = reviewExecutor;
        this.audit = audit;
    }

    public ReviewOutcome review(String runId, String instruction) {
        long start = System.currentTimeMillis();
        audit.record(runId, "REVIEW", "orquestrador",
                "Disparando " + reviewers.size() + " reviewers em paralelo: "
                        + reviewers.stream().map(AbstractReviewAgent::displayName).toList());

        // fan-out: cada reviewer roda numa virtual thread, em paralelo
        List<CompletableFuture<ReviewResult>> futures = reviewers.stream()
                .map(agent -> CompletableFuture.supplyAsync(() -> {
                    ReviewResult result = agent.review(instruction);
                    audit.record(runId, "REVIEW", agent.displayName(),
                            "Relatorio produzido (" + result.report().length() + " chars)");
                    return result;
                }, executor))
                .toList();

        // fan-in: espera todos
        List<ReviewResult> results = futures.stream()
                .map(CompletableFuture::join)
                .toList();

        log.info("Reviewers concluidos em {} ms. Consolidando veredito...",
                System.currentTimeMillis() - start);

        String verdict = verdictAgent.decide(results);
        boolean passed = isPass(verdict);
        audit.record(runId, "VEREDITO", "Veredito", passed ? "PASS" : "BLOCK");

        return new ReviewOutcome(results, verdict, passed);
    }

    /** Le a primeira linha nao vazia do veredito e verifica se e PASS. */
    private static boolean isPass(String verdict) {
        if (verdict == null) {
            return false;
        }
        for (String line : verdict.split("\n")) {
            String trimmed = line.strip();
            if (!trimmed.isEmpty()) {
                return trimmed.toUpperCase(Locale.ROOT).contains("PASS");
            }
        }
        return false;
    }
}
