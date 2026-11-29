package com.formai.api.recognition.interfaces.rest;

import static com.formai.api.recognition.RecognitionTestData.*;
import static com.formai.api.recognition.RecognitionTestData.model;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.formai.api.recognition.domain.exceptions.InsufficientModelAccuracyException;
import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.UpdateConfidenceThresholdCommand;
import com.formai.api.recognition.domain.model.entities.ModelVersion;
import com.formai.api.recognition.domain.model.queries.GetRecognitionModelQuery;
import com.formai.api.recognition.domain.model.valueobjects.AccuracyMetrics;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;
import com.formai.api.recognition.domain.services.RecognitionModelCommandService;
import com.formai.api.recognition.domain.services.RecognitionModelQueryService;
import com.formai.api.recognition.interfaces.rest.transform.RecognitionModelAssembler;
import com.formai.api.shared.config.JwtAuthenticationFilter;
import com.formai.api.shared.config.SecurityConfig;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@WebMvcTest(RecognitionModelsController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RecognitionModelAssembler.class})
@TestPropertySource(properties = "formai.jwt.secret=test-secret-only-for-wiring-not-a-real-value")
/**
 * RecognitionModelsControllerTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionModelsControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean RecognitionModelCommandService commands;
    @MockitoBean RecognitionModelQueryService queries;
    private static final String BASE =
            "/api/v1/recognition-models/" + RecognitionModel.DEFAULT_ID.value();

    @Test
    void adminSeesModel() throws Exception {
        when(queries.handle(new GetRecognitionModelQuery(RecognitionModel.DEFAULT_ID)))
                .thenReturn(Optional.of(model()));
        mvc.perform(get(BASE).with(user(CLIENT_ID.value().toString()).roles("ADMINISTRATOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confidenceThreshold").value(0.7));
    }

    @Test
    void adminUpdatesThreshold() throws Exception {
        var model = model();
        model.updateThreshold(
                new UpdateConfidenceThresholdCommand(
                        new ConfidenceThreshold(new BigDecimal("0.99"))));
        when(commands.handle(any(UpdateConfidenceThresholdCommand.class)))
                .thenReturn(Optional.of(model));
        mvc.perform(
                        put(BASE + "/confidence-threshold")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value\":0.99}")
                                .with(user(CLIENT_ID.value().toString()).roles("ADMINISTRATOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confidenceThreshold").value(0.99));
    }

    @Test
    void invalidThresholdIs422() throws Exception {
        mvc.perform(
                        put(BASE + "/confidence-threshold")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value\":0}")
                                .with(user(CLIENT_ID.value().toString()).roles("ADMINISTRATOR")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void adminRegistersVersion() throws Exception {
        var version =
                new ModelVersion(
                        1,
                        new AccuracyMetrics(new BigDecimal("90"), new BigDecimal("98")),
                        Instant.parse("2026-11-01T00:00:00Z"));
        when(commands.handle(any(RegisterModelVersionCommand.class)))
                .thenReturn(Optional.of(version));
        mvc.perform(
                        post(BASE + "/versions")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"number\":1,\"topOneAccuracy\":90,\"topThreeAccuracy\":98,\"trainedAt\":\"2026-11-01T00:00:00Z\"}")
                                .with(user(CLIENT_ID.value().toString()).roles("ADMINISTRATOR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CANDIDATE"));
    }

    @Test
    void adminActivatesVersion() throws Exception {
        when(commands.handle(any(ActivateModelVersionCommand.class)))
                .thenReturn(Optional.of(model()));
        mvc.perform(
                        post(BASE + "/activations")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"versionNumber\":1}")
                                .with(user(CLIENT_ID.value().toString()).roles("ADMINISTRATOR")))
                .andExpect(status().isCreated());
    }

    @Test
    void lowAccuracyIs422() throws Exception {
        when(commands.handle(any(ActivateModelVersionCommand.class)))
                .thenThrow(new InsufficientModelAccuracyException());
        mvc.perform(
                        post(BASE + "/activations")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"versionNumber\":2}")
                                .with(user(CLIENT_ID.value().toString()).roles("ADMINISTRATOR")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void unknownModelCannotMutateDefault() throws Exception {
        mvc.perform(
                        put("/api/v1/recognition-models/"
                                        + UUID.randomUUID()
                                        + "/confidence-threshold")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value\":0.5}")
                                .with(user(CLIENT_ID.value().toString()).roles("ADMINISTRATOR")))
                .andExpect(status().isNotFound());
        verifyNoInteractions(commands);
    }

    @Test
    void trainerAndClientCannotAdministerModel() throws Exception {
        for (var role : List.of("CLIENT", "TRAINER"))
            mvc.perform(get(BASE).with(user(CLIENT_ID.value().toString()).roles(role)))
                    .andExpect(status().isForbidden());
    }
}
