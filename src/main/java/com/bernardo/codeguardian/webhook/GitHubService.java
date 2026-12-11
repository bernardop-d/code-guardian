package com.bernardo.codeguardian.webhook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Conversa com a API do GitHub: lista os arquivos de um PR, baixa o conteudo deles e
 * posta um comentario com o veredito. Usa um token (GITHUB_TOKEN). Sem token, fica
 * "nao configurado" e quem chama decide o que fazer.
 */
@Service
public class GitHubService {

    private static final Logger log = LoggerFactory.getLogger(GitHubService.class);

    private final String token;
    private final String apiBase;
    private final RestClient http = RestClient.builder().build();
    private final ObjectMapper mapper = new ObjectMapper();

    public GitHubService(@Value("${codeguardian.github.token:}") String token,
                         @Value("${codeguardian.github.api-base:https://api.github.com}") String apiBase) {
        this.token = token == null ? "" : token.trim();
        this.apiBase = apiBase;
    }

    public boolean isConfigured() {
        return !token.isBlank();
    }

    public record PrFile(String filename, String content) {
    }

    public List<PrFile> listPullRequestFiles(String owner, String repo, int number) {
        String url = apiBase + "/repos/" + owner + "/" + repo + "/pulls/" + number + "/files?per_page=100";
        List<PrFile> files = new ArrayList<>();
        try {
            JsonNode arr = mapper.readTree(get(url));
            for (JsonNode f : arr) {
                if ("removed".equals(f.path("status").asText(""))) {
                    continue;
                }
                String filename = f.path("filename").asText();
                String content = fetchContent(f.path("contents_url").asText());
                if (content != null) {
                    files.add(new PrFile(filename, content));
                }
            }
        } catch (Exception e) {
            log.error("Erro ao listar arquivos do PR #{}", number, e);
        }
        return files;
    }

    private String fetchContent(String contentsUrl) {
        try {
            JsonNode node = mapper.readTree(get(contentsUrl));
            String content = node.path("content").asText("");
            if ("base64".equals(node.path("encoding").asText(""))) {
                return new String(Base64.getMimeDecoder().decode(content));
            }
            return content;
        } catch (Exception e) {
            log.warn("Nao consegui buscar o conteudo em {}: {}", contentsUrl, e.getMessage());
            return null;
        }
    }

    public void postComment(String owner, String repo, int number, String body) {
        String url = apiBase + "/repos/" + owner + "/" + repo + "/issues/" + number + "/comments";
        try {
            String payload = mapper.writeValueAsString(Map.of("body", body));
            http.post().uri(URI.create(url))
                    .headers(this::auth)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Comentario postado no PR #{}", number);
        } catch (Exception e) {
            log.error("Erro ao postar comentario no PR #{}", number, e);
        }
    }

    private String get(String url) {
        // URI.create usa a URL como veio da API do GitHub, sem tratar como template:
        // assim a barra do caminho (ex: samples/Arquivo.java) nao vira %2F e some o 404.
        return http.get().uri(URI.create(url)).headers(this::auth).retrieve().body(String.class);
    }

    private void auth(HttpHeaders h) {
        h.set("Accept", "application/vnd.github+json");
        h.set("X-GitHub-Api-Version", "2022-11-28");
        if (!token.isBlank()) {
            h.setBearerAuth(token);
        }
    }
}
