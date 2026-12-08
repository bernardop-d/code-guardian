package com.bernardo.codeguardian.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Ferramentas (acoes) que o Agente de Seguranca pode PEDIR para executar.
 *
 * Lembre da mecanica do tool-calling: o Claude NAO executa nada. Ele devolve um
 * pedido de tool call; o Spring AI chama estes metodos aqui (o "seu codigo"), e
 * o retorno volta para o modelo continuar o raciocinio. Cada metodo anotado com
 * {@link Tool} vira uma ferramenta disponivel para o agente.
 */
@Component
public class SecurityReviewTools {

    /** Raiz do projeto: tudo e lido relativo a este diretorio. */
    private final Path projectRoot = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();

    @Tool(description = "Lista os arquivos de codigo disponiveis para revisao na pasta 'samples'. "
            + "Use primeiro para descobrir o que revisar.")
    public String listChangedFiles() {
        Path dir = projectRoot.resolve("samples");
        if (!Files.isDirectory(dir)) {
            return "A pasta samples/ nao existe.";
        }
        try (Stream<Path> stream = Files.list(dir)) {
            var files = stream.filter(Files::isRegularFile)
                    .map(p -> projectRoot.relativize(p).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
            return files.isEmpty() ? "Nenhum arquivo em samples/." : String.join("\n", files);
        } catch (Exception e) {
            return "ERRO ao listar arquivos: " + e.getMessage();
        }
    }

    @Tool(description = "Le e retorna o conteudo de um arquivo do projeto, dado o caminho relativo "
            + "(ex: 'samples/VulnerableService.java'). O conteudo vem com numeros de linha para "
            + "voce poder citar a linha exata de cada problema.")
    public String readFile(String relativePath) {
        try {
            Path target = projectRoot.resolve(relativePath).normalize();
            // Guard contra path traversal: nao deixa sair da raiz do projeto.
            if (!target.startsWith(projectRoot)) {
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
