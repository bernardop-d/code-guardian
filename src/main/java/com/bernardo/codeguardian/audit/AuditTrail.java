package com.bernardo.codeguardian.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

/**
 * Trilha de auditoria append-only. Cada passo relevante (cada reviewer, o veredito,
 * o gate humano, a acao final) vira uma linha JSON num arquivo .jsonl.
 *
 * Por que isso importa: num sistema de agentes, quando algo da errado voce precisa
 * saber QUAL agente decidiu O QUE e QUANDO. Sem trilha, debugar multi-agente e um
 * pesadelo. E tambem registra que toda escrita passou (ou nao) por um humano.
 *
 * O metodo record e synchronized porque os reviewers auditam em paralelo (varias
 * virtual threads escrevendo no mesmo arquivo).
 */
@Component
public class AuditTrail {

    private static final Logger log = LoggerFactory.getLogger(AuditTrail.class);

    private final Path file;
    private final ObjectMapper mapper = new ObjectMapper();

    public AuditTrail(@Value("${codeguardian.audit.file:audit/audit-log.jsonl}") String path) throws IOException {
        this.file = Path.of(path).toAbsolutePath().normalize();
        if (this.file.getParent() != null) {
            Files.createDirectories(this.file.getParent());
        }
    }

    public synchronized void record(String runId, String stage, String actor, String summary) {
        AuditEntry entry = new AuditEntry(Instant.now().toString(), runId, stage, actor, summary);
        try {
            String line = mapper.writeValueAsString(entry);
            Files.writeString(file, line + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            log.info("[AUDIT] {} | {} | {} | {}", runId, stage, actor, summary);
        } catch (IOException e) {
            log.error("Falha ao gravar na trilha de auditoria", e);
        }
    }

    public Path file() {
        return file;
    }

    /** Uma entrada da trilha. timestamp como String (ISO-8601) para serializar sem modulos extras. */
    public record AuditEntry(String timestamp, String runId, String stage, String actor, String summary) {
    }
}
