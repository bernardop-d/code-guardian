package com.bernardo.codeguardian;

import com.bernardo.codeguardian.webhook.WebhookController;
import com.bernardo.codeguardian.webhook.WebhookReviewService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa so a camada web do webhook (sem GitHub e sem modelo). Verifica que um evento
 * de PR e aceito e despachado, e que eventos que nao sao PR sao ignorados.
 */
@WebMvcTest(WebhookController.class)
class WebhookControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private WebhookReviewService reviewService;

    @Test
    void aceitaPullRequestEResponde202() throws Exception {
        String payload = "{\"action\":\"opened\",\"number\":42,"
                + "\"repository\":{\"full_name\":\"bernardo/code-guardian\"}}";

        mvc.perform(post("/webhook/github")
                        .header("X-GitHub-Event", "pull_request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isAccepted())
                .andExpect(content().string(containsString("PR #42")));

        Mockito.verify(reviewService, Mockito.timeout(2000))
                .reviewPullRequest("bernardo", "code-guardian", 42);
    }

    @Test
    void ignoraEventoQueNaoEhPullRequest() throws Exception {
        mvc.perform(post("/webhook/github")
                        .header("X-GitHub-Event", "push")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
    }
}
