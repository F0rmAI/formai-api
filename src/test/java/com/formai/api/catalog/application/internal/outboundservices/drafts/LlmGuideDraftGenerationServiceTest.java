package com.formai.api.catalog.application.internal.outboundservices.drafts;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.formai.api.catalog.domain.exceptions.GuideDraftGenerationUnavailableException;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.*;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

class LlmGuideDraftGenerationServiceTest {
    RestClient.Builder builder;
    MockRestServiceServer server;

    @BeforeEach
    void setup() {
        builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
    }

    LlmGuideDraftGenerationService service(String key) {
        return new LlmGuideDraftGenerationService(
                builder, new ObjectMapper(), key, "claude-haiku-5-5");
    }

    String response(String draft) throws Exception {
        return new ObjectMapper()
                .writeValueAsString(
                        Map.of(
                                "stop_reason",
                                "end_turn",
                                "content",
                                List.of(Map.of("type", "text", "text", draft))));
    }

    @Test
    void missingKeyNeverMakesAnHttpRequest() {
        assertThatThrownBy(() -> service(" ").draft("Prensa", "Piernas"))
                .isInstanceOf(GuideDraftGenerationUnavailableException.class);
        server.verify();
    }

    @Test
    void sendsMessagesHeadersAndParsesAnUnpublishedDraft() throws Exception {
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-api-key", "fake-test-key"))
                .andExpect(header("anthropic-version", "2023-06-01"))
                .andExpect(jsonPath("$.model").value("claude-haiku-5-5"))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andRespond(
                        withSuccess(
                                response(
                                        "{\"suggestedSteps\":[\"Ajusta el"
                                            + " asiento\"],\"suggestedMistakes\":[\"Bloquear las"
                                            + " rodillas\"]}"),
                                MediaType.APPLICATION_JSON));
        var draft = service("fake-test-key").draft("Prensa", "Piernas");
        assertThat(draft.suggestedSteps()).containsExactly("Ajusta el asiento");
        assertThat(draft.generatedAt()).isNotNull();
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "not-json",
                "{}",
                "{\"suggestedSteps\":[1],\"suggestedMistakes\":[\"error\"]}",
                "{\"suggestedSteps\":[],\"suggestedMistakes\":[]}"
            })
    void malformedProviderContentReturnsGenericUnavailable(String content) throws Exception {
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andRespond(withSuccess(response(content), MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> service("fake-test-key").draft("Prensa", "Piernas"))
                .isInstanceOf(GuideDraftGenerationUnavailableException.class)
                .hasMessageNotContaining(content);
        server.verify();
    }

    @Test
    void providerFailureDoesNotExposeResponse() {
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andRespond(
                        withStatus(HttpStatus.TOO_MANY_REQUESTS).body("private provider details"));
        assertThatThrownBy(() -> service("fake-test-key").draft("Prensa", "Piernas"))
                .isInstanceOf(GuideDraftGenerationUnavailableException.class)
                .hasMessageNotContaining("private");
        server.verify();
    }

    @Test
    void truncatedMessageIsNotStored() {
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andRespond(
                        withSuccess(
                                "{\"stop_reason\":\"max_tokens\",\"content\":[]}",
                                MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> service("fake-test-key").draft("Prensa", "Piernas"))
                .isInstanceOf(GuideDraftGenerationUnavailableException.class);
        server.verify();
    }
}
