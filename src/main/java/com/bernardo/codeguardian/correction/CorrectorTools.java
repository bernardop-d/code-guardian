package com.bernardo.codeguardian.correction;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ferramentas do agente corretor. Repare: ele le o codigo com bug e ESCREVE a
 * correcao, mas so na pasta proposed-fix/ -- isso e uma proposta (um "PR"), nao uma
 * alteracao no codigo de producao. Quem decide aplicar de verdade e o gate humano,
 * depois que a correcao passar pelo quality gate.
 */
@Component
public class CorrectorTools {

    private final Path projectRoot = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
    private final Path proposedDir = projectRoot.resolve("proposed-fix");

    @Tool(description = "Le o codigo-fonte que contem o bug, dado o caminho relativo "
            + "(ex: 'samples-incident/OrderService.java').")
    public String readSource(String relativePath) {
        try {
            Path target = projectRoot.resolve(relativePath).normalize();
            if (!target.startsWith(projectRoot) || !Files.isRegularFile(target)) {
                return "ERRO: arquivo nao encontrado: " + relativePath;
            }
            return Files.readString(target);
        } catch (Exception e) {
            return "ERRO ao ler " + relativePath + ": " + e.getMessage();
        }
    }

    @Tool(description = "Salva a versao corrigida de um arquivo na pasta proposed-fix/. "
            + "Isso e apenas uma PROPOSTA, nao aplica no codigo de producao. Passe o nome do "
            + "arquivo (ex: 'OrderService.java') e o conteudo completo ja corrigido.")
    public String writeProposedFix(String fileName, String content) {
        try {
            Files.createDirectories(proposedDir);
            Path target = proposedDir.resolve(fileName).normalize();
            if (!target.startsWith(proposedDir)) {
                return "ERRO: nome de arquivo invalido: " + fileName;
            }
            Files.writeString(target, content);
            return "Proposta de correcao salva em proposed-fix/" + fileName;
        } catch (Exception e) {
            return "ERRO ao salvar a proposta: " + e.getMessage();
        }
    }
}
