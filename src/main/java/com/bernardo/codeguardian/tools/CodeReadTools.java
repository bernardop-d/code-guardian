package com.bernardo.codeguardian.tools;

import com.bernardo.codeguardian.orchestration.ReviewWorkspace;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Ferramentas de leitura de codigo, compartilhadas por todos os reviewers.
 *
 * O modelo nao executa nada: ele pede uma tool call, o Spring AI chama estes metodos
 * e o retorno volta pro modelo. O bean e stateless e thread-safe, entao os tres
 * reviewers podem usar em paralelo. A pasta revisada vem do ReviewWorkspace.
 */
@Component
public class CodeReadTools {

    private final ReviewWorkspace workspace;

    public CodeReadTools(ReviewWorkspace workspace) {
        this.workspace = workspace;
    }

    @Tool(description = "Lista os arquivos de codigo disponiveis para revisao. "
            + "Use primeiro para descobrir o que revisar.")
    public String listChangedFiles() {
        Path dir = workspace.reviewDir();
        if (!Files.isDirectory(dir)) {
            return "A pasta de revisao (" + dir + ") nao existe.";
        }
        try (Stream<Path> stream = Files.list(dir)) {
            var files = stream.filter(Files::isRegularFile)
                    .map(p -> workspace.projectRoot().relativize(p).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
            return files.isEmpty() ? "Nenhum arquivo para revisar." : String.join("\n", files);
        } catch (Exception e) {
            return "ERRO ao listar arquivos: " + e.getMessage();
        }
    }

    @Tool(description = "Le e retorna o conteudo de um arquivo, dado o caminho relativo "
            + "(ex: 'samples/VulnerableService.java'). Vem com numeros de linha para voce "
            + "poder citar a linha exata de cada ponto.")
    public String readFile(String relativePath) {
        try {
            Path root = workspace.projectRoot();
            Path target = root.resolve(relativePath).normalize();
            if (!target.startsWith(root)) {
                return "ERRO: caminho fora do projeto nao e permitido: " + relativePath;
            }
            if (!Files.isRegularFile(target)) {
                return "ERRO: arquivo nao encontrado: " + relativePath;
            }
            String content = Files.readString(target);
            String[] lines = content.split("\n", -1);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.length; i++) {
                sb.append(i + 1).append(": ").append(lines[i]).append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return "ERRO ao ler arquivo: " + e.getMessage();
        }
    }
}
