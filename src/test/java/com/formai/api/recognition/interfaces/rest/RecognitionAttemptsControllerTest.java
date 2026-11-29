package com.formai.api.recognition.interfaces.rest;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.formai.api.recognition.domain.exceptions.RecognitionServiceUnavailableException;
import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.commands.ConfirmRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.CorrectRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.RecognizeMachineCommand;
import com.formai.api.recognition.domain.model.queries.GetRecognitionAttemptByIdQuery;
import com.formai.api.recognition.domain.services.RecognitionAttemptCommandService;
import com.formai.api.recognition.domain.services.RecognitionAttemptQueryService;
import com.formai.api.recognition.domain.services.RecognizableMachineQueryService;
import com.formai.api.recognition.interfaces.rest.transform.RecognitionAttemptAssembler;
import com.formai.api.shared.config.JwtAuthenticationFilter;
import com.formai.api.shared.config.SecurityConfig;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@WebMvcTest(RecognitionAttemptsController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RecognitionAttemptAssembler.class})
@TestPropertySource(properties = "formai.jwt.secret=test-secret-only-for-wiring-not-a-real-value")
/**
 * RecognitionAttemptsControllerTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionAttemptsControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean RecognitionAttemptCommandService commands;
    @MockitoBean RecognitionAttemptQueryService queries;
    @MockitoBean RecognizableMachineQueryService machines;

    @Test
    void recognizesWithExplicitConsent() throws Exception {
        var a = attempt();
        when(commands.handle(any(RecognizeMachineCommand.class), any(byte[].class)))
                .thenReturn(Optional.of(a));
        when(machines.findAllByIds(anyList())).thenReturn(List.of(machine()));
        mvc.perform(
                        multipart("/api/v1/recognition-attempts")
                                .file(
                                        new MockMultipartFile(
                                                "photo", "p.jpg", "image/jpeg", new byte[] {1}))
                                .param("reuseAuthorized", "true")
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.machineName").value("Prensa de pierna 45°"))
                .andExpect(jsonPath("$.confidence").value(0.9));
        verify(commands)
                .handle(
                        argThat(
                                (RecognizeMachineCommand c) ->
                                        c.clientId().equals(CLIENT_ID)
                                                && c.photo().reuseAuthorized()),
                        any(byte[].class));
    }

    @Test
    void missingConsentDefaultsToFalse() throws Exception {
        when(commands.handle(any(RecognizeMachineCommand.class), any(byte[].class)))
                .thenReturn(Optional.of(attempt()));
        mvc.perform(
                        multipart("/api/v1/recognition-attempts")
                                .file(
                                        new MockMultipartFile(
                                                "photo", "p.jpg", "image/jpeg", new byte[] {1}))
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isCreated());
        verify(commands)
                .handle(
                        argThat((RecognizeMachineCommand c) -> !c.photo().reuseAuthorized()),
                        any(byte[].class));
    }

    @Test
    void returnsFailedAttemptForCorruptImage() throws Exception {
        when(commands.handle(any(RecognizeMachineCommand.class), any(byte[].class)))
                .thenReturn(Optional.of(RecognitionAttempt.failed(command(false), 1)));
        mvc.perform(
                        multipart("/api/v1/recognition-attempts")
                                .file(
                                        new MockMultipartFile(
                                                "photo", "p.jpg", "image/jpeg", new byte[] {1}))
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.result").value("FAILED"));
    }

    @Test
    void unavailableModelReturns503ProblemDetail() throws Exception {
        when(commands.handle(any(RecognizeMachineCommand.class), any(byte[].class)))
                .thenThrow(new RecognitionServiceUnavailableException());
        mvc.perform(
                        multipart("/api/v1/recognition-attempts")
                                .file(
                                        new MockMultipartFile(
                                                "photo", "p.jpg", "image/jpeg", new byte[] {1}))
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void rejectsNonJpegUpload() throws Exception {
        mvc.perform(
                        multipart("/api/v1/recognition-attempts")
                                .file(
                                        new MockMultipartFile(
                                                "photo", "p.png", "image/png", new byte[] {1}))
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(commands);
    }

    @Test
    void fetchIsScopedToJwtClient() throws Exception {
        var a = attempt();
        when(queries.handle(new GetRecognitionAttemptByIdQuery(a.getId(), CLIENT_ID)))
                .thenReturn(Optional.of(a));
        mvc.perform(
                        get("/api/v1/recognition-attempts/" + a.getId().value())
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isOk());
        verify(queries).handle(new GetRecognitionAttemptByIdQuery(a.getId(), CLIENT_ID));
    }

    @Test
    void foreignAttemptIs404() throws Exception {
        var id = UUID.randomUUID();
        when(queries.handle(any(GetRecognitionAttemptByIdQuery.class)))
                .thenReturn(Optional.empty());
        mvc.perform(
                        get("/api/v1/recognition-attempts/" + id)
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isNotFound());
    }

    @Test
    void confirmsOwnAttempt() throws Exception {
        var a = attempt();
        when(commands.handle(new ConfirmRecognitionCommand(a.getId(), CLIENT_ID)))
                .thenReturn(Optional.of(a));
        mvc.perform(
                        post("/api/v1/recognition-attempts/" + a.getId().value() + "/confirmations")
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isCreated());
    }

    @Test
    void correctsOwnAttempt() throws Exception {
        var a = attempt();
        when(commands.handle(any(CorrectRecognitionCommand.class))).thenReturn(Optional.of(a));
        mvc.perform(
                        post("/api/v1/recognition-attempts/" + a.getId().value() + "/corrections")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"correctMachineId\":\""
                                                + OTHER_MACHINE_ID.value()
                                                + "\"}")
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isCreated());
        verify(commands)
                .handle(new CorrectRecognitionCommand(a.getId(), CLIENT_ID, OTHER_MACHINE_ID));
    }

    @Test
    void missingCorrectionIdIs400() throws Exception {
        mvc.perform(
                        post("/api/v1/recognition-attempts/" + UUID.randomUUID() + "/corrections")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminAndTrainerCannotReadClientAttempt() throws Exception {
        for (var role : List.of("ADMINISTRATOR", "TRAINER"))
            mvc.perform(
                            get("/api/v1/recognition-attempts/" + UUID.randomUUID())
                                    .with(user(CLIENT_ID.value().toString()).roles(role)))
                    .andExpect(status().isForbidden());
        verifyNoInteractions(queries);
    }
}
