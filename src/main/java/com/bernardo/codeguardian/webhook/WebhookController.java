package com.bernardo.codeguardian.webhook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Recebe os eventos de Pull Request do GitHub. Valida a assinatura (se tiver segredo
 * configurado), confirma que e um evento de PR que vale revisar e dispara a revisao
 * em background, respondendo rapido -- o GitHub espera um 2xx em poucos segundos, e a
 * revisao com os modelos demora mais que isso.
 */
@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final WebhookReviewService reviewService;
    private final String secret;
    private final ObjectMapper mapper = new ObjectMapper();
    private final ExecutorService worker = Executors.newVirtualThreadPerTaskExecutor();

    public WebhookController(WebhookReviewService reviewService,
                             @Value("${codeguardian.github.webhook-secret:}") String secret) {
        this.reviewService = reviewService;
        this.secret = secret == null ? "" : secret.trim();
    }

    @PostMapping("/github")
    public ResponseEntity<String> onGitHubEvent(
            @RequestHeader(value = "X-GitHub-Event", required = false) String event,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody String payload) {

        if (!secret.isBlank() && !signatureValid(payload, signature)) {
            log.warn("Assinatura do webhook invalida; ignorando.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("assinatura invalida");
        }

        if (!"pull_request".equals(event)) {
            return ResponseEntity.ok("evento ignorado: " + event);
        }

        try {
            JsonNode root = mapper.readTree(payload);
            String action = root.path("action").asText("");
            if (!action.equals("opened") && !action.equals("reopened") && !action.equals("synchronize")) {
                return ResponseEntity.ok("action ignorada: " + action);
            }

            int number = root.path("number").asInt();
            String fullName = root.path("repository").path("full_name").asText("");
            String[] parts = fullName.split("/", 2);
            if (parts.length != 2 || number == 0) {
                return ResponseEntity.badRequest().body("payload sem repository.full_name ou number");
            }

            String owner = parts[0];
            String repo = parts[1];
            worker.submit(() -> reviewService.reviewPullRequest(owner, repo, number));

            return ResponseEntity.accepted()
                    .body("recebido PR #" + number + " de " + fullName + " (action=" + action
                            + "); revisao em andamento.");
        } catch (Exception e) {
            log.error("Erro processando o webhook", e);
            return ResponseEntity.badRequest().body("payload invalido");
        }
    }

    private boolean signatureValid(String payload, String signatureHeader) {
        if (signatureHeader == null || !signatureHeader.startsWith("sha256=")) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String expected = "sha256=" + HexFormat.of().formatHex(digest);
            return constantTimeEquals(expected, signatureHeader);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
}
