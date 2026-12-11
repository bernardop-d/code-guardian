package com.bernardo.codeguardian.webhook;

import com.bernardo.codeguardian.audit.AuditTrail;
import com.bernardo.codeguardian.orchestration.ReviewOrchestrator;
import com.bernardo.codeguardian.orchestration.ReviewOutcome;
import com.bernardo.codeguardian.orchestration.ReviewWorkspace;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/**
 * Pega um PR, baixa os arquivos dele, roda o quality gate (os mesmos reviewers) e
 * comenta o veredito de volta no PR. Aqui o gate humano nao entra: o bot so comenta
 * PASS/BLOCK, quem faz o merge e a pessoa, no proprio GitHub.
 */
@Service
public class WebhookReviewService {

    private static final Logger log = LoggerFactory.getLogger(WebhookReviewService.class);

    private final GitHubService github;
    private final ReviewOrchestrator reviewOrchestrator;
    private final ReviewWorkspace workspace;
    private final AuditTrail audit;

    public WebhookReviewService(GitHubService github,
                                ReviewOrchestrator reviewOrchestrator,
                                ReviewWorkspace workspace,
                                AuditTrail audit) {
        this.github = github;
        this.reviewOrchestrator = reviewOrchestrator;
        this.workspace = workspace;
        this.audit = audit;
    }

    /**
     * Revisa o PR e comenta o veredito. Devolve o {@link ReviewOutcome} (pra quem precisa
     * saber PASS/BLOCK, como o modo CI), ou {@code null} se a revisao nao rodou (sem token,
     * PR sem arquivos ou erro). O controller do webhook ignora o retorno.
     */
    public ReviewOutcome reviewPullRequest(String owner, String repo, int number) {
        String runId = UUID.randomUUID().toString().substring(0, 8);
        audit.record(runId, "WEBHOOK", "sistema", "PR #" + number + " de " + owner + "/" + repo);

        if (!github.isConfigured()) {
            log.warn("GITHUB_TOKEN nao configurado: recebi o PR #{} de {}/{}, mas nao vou buscar os "
                    + "arquivos nem comentar.", number, owner, repo);
            audit.record(runId, "WEBHOOK", "sistema", "Sem GITHUB_TOKEN: revisao nao executada.");
            return null;
        }

        List<GitHubService.PrFile> files = github.listPullRequestFiles(owner, repo, number);
        if (files.isEmpty()) {
            log.info("PR #{} sem arquivos para revisar.", number);
            return null;
        }

        Path prDir = workspace.projectRoot().resolve(".pr-workspace").resolve(repo + "-" + number);
        Path anterior = workspace.reviewDir();
        try {
            writeFiles(prDir, files);
            workspace.setReviewDir(prDir);

            ReviewOutcome outcome = reviewOrchestrator.review(runId,
                    "Revise os arquivos alterados no PR #" + number + ".");

            github.postComment(owner, repo, number, formatComment(outcome));
            audit.record(runId, "WEBHOOK", "sistema",
                    "Veredito comentado no PR #" + number + ": " + (outcome.passed() ? "PASS" : "BLOCK"));
            return outcome;
        } catch (Exception e) {
            log.error("Erro revisando o PR #{}", number, e);
            return null;
        } finally {
            workspace.setReviewDir(anterior);
        }
    }

    private void writeFiles(Path prDir, List<GitHubService.PrFile> files) throws Exception {
        for (GitHubService.PrFile f : files) {
            Path target = prDir.resolve(f.filename()).normalize();
            if (!target.startsWith(prDir)) {
                continue; // guard contra caminho malicioso no nome do arquivo
            }
            Files.createDirectories(target.getParent());
            Files.writeString(target, f.content());
        }
    }

    private String formatComment(ReviewOutcome outcome) {
        String header = outcome.passed()
                ? "**Sentinela**: o quality gate PASSOU neste PR."
                : "**Sentinela**: o quality gate BLOQUEOU este PR.";
        // Os reviewers leem os arquivos de uma pasta temporaria (.pr-workspace/<repo>-<n>/);
        // tira esse prefixo pro comentario citar o caminho real do arquivo no PR.
        String corpo = outcome.verdictReport().replaceAll("\\.pr-workspace/[^/\\s]+/", "");
        return header + "\n\n" + corpo;
    }
}
