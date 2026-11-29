package com.formai.api.recognition.interfaces.rest;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.formai.api.recognition.domain.model.queries.*;
import com.formai.api.recognition.domain.model.readmodels.*;
import com.formai.api.recognition.domain.model.valueobjects.*;
import com.formai.api.recognition.domain.services.*;
import com.formai.api.recognition.interfaces.rest.transform.RecognitionAttemptAssembler;
import com.formai.api.shared.config.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.*;
import java.util.*;

@WebMvcTest(MachineAccuracyReportsController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RecognitionAttemptAssembler.class})
@TestPropertySource(properties = "formai.jwt.secret=test-secret-only-for-wiring-not-a-real-value")
class MachineAccuracyReportsControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean RecognitionAttemptQueryService queries;
    @MockitoBean RecognizableMachineQueryService machines;
    String trainer = UUID.randomUUID().toString();

    @Test
    void accuracyOnlyAdminAndNoActiveVersionIsSupported() throws Exception {
        when(queries.handle(any(GetMachineAccuracyReportQuery.class)))
                .thenReturn(new AccuracyBoard(null, 0, List.of()));
        mvc.perform(
                        get("/api/v1/machine-accuracy-reports")
                                .param("from", "2026-10-01")
                                .param("to", "2026-10-31")
                                .with(user(trainer).roles("ADMINISTRATOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recognizableMachines").value(0))
                .andExpect(jsonPath("$.machines").isArray());
    }

    @Test
    void rejectsOtherRoles() throws Exception {
        for (var role : List.of("CLIENT", "TRAINER"))
            mvc.perform(
                            get("/api/v1/machine-accuracy-reports")
                                    .param("from", "2026-10-01")
                                    .param("to", "2026-10-31")
                                    .with(user(trainer).roles(role)))
                    .andExpect(status().isForbidden());
        verifyNoInteractions(queries);
    }

    @Test
    void rejectsInvalidAndIncompleteDates() throws Exception {
        mvc.perform(
                        get("/api/v1/machine-accuracy-reports")
                                .param("from", "2026-10-31")
                                .param("to", "2026-10-01")
                                .with(user(trainer).roles("ADMINISTRATOR")))
                .andExpect(status().isBadRequest());
        mvc.perform(
                        get("/api/v1/machine-accuracy-reports")
                                .param("from", "2026-10-01")
                                .with(user(trainer).roles("ADMINISTRATOR")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(queries);
    }

    @Test
    void returnsActiveVersionMetricsAndPerMachineAction() throws Exception {
        var model = com.formai.api.recognition.RecognitionTestData.model();
        model.registerVersion(
                new com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand(
                        2,
                        new AccuracyMetrics(
                                new java.math.BigDecimal("88"), new java.math.BigDecimal("96")),
                        java.time.Instant.now()));
        model.activateVersion(
                new com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand(
                        2));
        when(queries.handle(any(GetMachineAccuracyReportQuery.class)))
                .thenReturn(
                        new AccuracyBoard(
                                model,
                                12,
                                List.of(
                                        new MachineAccuracyReport(
                                                MACHINE_ID,
                                                "Prensa",
                                                "Piernas",
                                                10,
                                                new java.math.BigDecimal("70"),
                                                3,
                                                true,
                                                "Sumar fotos y reentrenar"))));
        mvc.perform(
                        get("/api/v1/machine-accuracy-reports")
                                .param("from", "2026-10-01")
                                .param("to", "2026-10-31")
                                .with(user(trainer).roles("ADMINISTRATOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeVersion").value(2))
                .andExpect(jsonPath("$.topOneAccuracy").value(88))
                .andExpect(jsonPath("$.topThreeAccuracy").value(96))
                .andExpect(jsonPath("$.recognizableMachines").value(12))
                .andExpect(jsonPath("$.machines[0].hitRate").value(70))
                .andExpect(jsonPath("$.machines[0].improvementCandidate").value(true))
                .andExpect(jsonPath("$.machines[0].suggestedAction").isNotEmpty());
    }
}
