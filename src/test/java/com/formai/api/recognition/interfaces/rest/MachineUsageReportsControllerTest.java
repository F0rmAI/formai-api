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

@WebMvcTest(MachineUsageReportsController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RecognitionAttemptAssembler.class})
@TestPropertySource(properties = "formai.jwt.secret=test-secret-only-for-wiring-not-a-real-value")
class MachineUsageReportsControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean RecognitionAttemptQueryService queries;
    @MockitoBean RecognizableMachineQueryService machines;
    String trainer = UUID.randomUUID().toString();

    @Test
    void usageCapturesTrainerIdentityAndNeverExposesHitRate() throws Exception {
        var period = new ReportPeriod(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        when(queries.handle(new GetMachineUsageReportQuery(trainer, period)))
                .thenReturn(
                        List.of(
                                new MachineUsageReport(
                                        MACHINE_ID,
                                        "Prensa",
                                        "Piernas",
                                        10,
                                        3,
                                        RecognitionStability.UNSTABLE)));
        mvc.perform(
                        get("/api/v1/machine-usage-reports")
                                .param("from", "2026-10-01")
                                .param("to", "2026-10-31")
                                .with(user(trainer).roles("TRAINER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].recognitions").value(10))
                .andExpect(jsonPath("$[0].muscleGroup").value("Piernas"))
                .andExpect(jsonPath("$[0].hitRate").doesNotExist())
                .andExpect(jsonPath("$[0].corrections").doesNotExist());
        verify(queries).handle(new GetMachineUsageReportQuery(trainer, period));
    }

    @Test
    void rejectsOtherRoles() throws Exception {
        for (var role : List.of("CLIENT", "ADMINISTRATOR"))
            mvc.perform(
                            get("/api/v1/machine-usage-reports")
                                    .param("from", "2026-10-01")
                                    .param("to", "2026-10-31")
                                    .with(user(trainer).roles(role)))
                    .andExpect(status().isForbidden());
        verifyNoInteractions(queries);
    }

    @Test
    void rejectsInvalidAndIncompleteDates() throws Exception {
        mvc.perform(
                        get("/api/v1/machine-usage-reports")
                                .param("from", "2026-10-31")
                                .param("to", "2026-10-01")
                                .with(user(trainer).roles("TRAINER")))
                .andExpect(status().isBadRequest());
        mvc.perform(
                        get("/api/v1/machine-usage-reports")
                                .param("from", "2026-10-01")
                                .with(user(trainer).roles("TRAINER")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(queries);
    }
}
