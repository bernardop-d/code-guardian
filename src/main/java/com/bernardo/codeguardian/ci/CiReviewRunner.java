package com.bernardo.codeguardian.ci;

import com.bernardo.codeguardian.orchestration.ReviewOutcome;
import com.bernardo.codeguardian.webhook.WebhookReviewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * Entrypoint do modo CI (GitHub Action): revisa um PR uma unica vez, comenta o veredito
 * e encerra o processo com codigo de saida -- 0 se PASSOU, 1 se BLOQUEOU -- para o job
 * virar um status check no PR. Reusa o mesmo caminho do webhook (WebhookReviewService).
 *
 * So ativa quando codeguardian.ci.pr > 0; fora disso nao faz nada e o app segue como
 * servidor/demo normal. No modo CI convem subir com --spring.main.web-application-type=none
 * para nao levantar o Tomcat atoa.
 */
@Component
public class CiReviewRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CiReviewRunner.class);

    private final WebhookReviewService reviewService;
    private final ConfigurableApplicationContext context;
    private final String owner;
    private final String repo;
    private final int pr;

    public CiReviewRunner(WebhookReviewService reviewService,
                          ConfigurableApplicationContext context,
                          @Value("${codeguardian.ci.owner:}") String owner,
                          @Value("${codeguardian.ci.repo:}") String repo,
                          @Value("${codeguardian.ci.pr:-1}") int pr) {
        this.reviewService = reviewService;
        this.context = context;
        this.owner = owner == null ? "" : owner.trim();
        this.repo = repo == null ? "" : repo.trim();
        this.pr = pr;
    }

    @Override
    public void run(String... args) {
        if (pr <= 0) {
            return; // nao e modo CI
        }
        if (owner.isBlank() || repo.isBlank()) {
            log.error("Modo CI exige codeguardian.ci.owner e codeguardian.ci.repo.");
            exit(2);
            return;
        }

        log.info("Modo CI: revisando {}/{} PR #{}", owner, repo, pr);
        ReviewOutcome outcome = reviewService.reviewPullRequest(owner, repo, pr);

        int code;
        if (outcome == null) {
            log.warn("Revisao nao rodou (sem token, PR sem arquivos ou erro); nao vou reprovar o PR por isso.");
            code = 0;
        } else if (outcome.passed()) {
            log.info("Quality gate: PASS");
            code = 0;
        } else {
            log.info("Quality gate: BLOCK");
            code = 1;
        }
        exit(code);
    }

    private void exit(int code) {
        System.exit(SpringApplication.exit(context, () -> code));
    }
}
