package com.bernardo.codeguardian.incident;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ferramentas do fluxo de incidente: leem os dados coletados durante o incidente
 * (log da aplicacao, metricas e deploys recentes) da pasta samples-incident/.
 * Sao dados de exemplo, nao reais.
 */
@Component
public class IncidentTools {

    private final Path incidentDir =
            Path.of(System.getProperty("user.dir")).resolve("samples-incident").toAbsolutePath().normalize();

    @Tool(description = "Le o log da aplicacao durante o incidente (app.log).")
    public String readLog() {
        return read("app.log");
    }

    @Tool(description = "Le as metricas coletadas durante o incidente (metrics.json): "
            + "taxa de erro 5xx, latencia p95, throughput, cpu e memoria.")
    public String readMetrics() {
        return read("metrics.json");
    }

    @Tool(description = "Lista os deploys e mudancas recentes antes do incidente (deploys.txt).")
    public String readRecentChanges() {
        return read("deploys.txt");
    }

    private String read(String fileName) {
        try {
            Path target = incidentDir.resolve(fileName).normalize();
            if (!target.startsWith(incidentDir) || !Files.isRegularFile(target)) {
                return "ERRO: arquivo nao encontrado: " + fileName;
            }
            return Files.readString(target);
        } catch (Exception e) {
            return "ERRO ao ler " + fileName + ": " + e.getMessage();
        }
    }
}
