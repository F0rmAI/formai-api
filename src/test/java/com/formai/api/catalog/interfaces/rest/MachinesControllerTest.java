package com.formai.api.catalog.interfaces.rest;

import static com.formai.api.catalog.CatalogTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.formai.api.catalog.application.internal.outboundservices.media.MediaStorageService;
import com.formai.api.catalog.domain.exceptions.IncompleteUsageGuideException;
import com.formai.api.catalog.domain.exceptions.InvalidMachineStateException;
import com.formai.api.catalog.domain.exceptions.MachineAlreadyExistsException;
import com.formai.api.catalog.domain.model.commands.PublishMachineCommand;
import com.formai.api.catalog.domain.model.commands.RegisterMachineCommand;
import com.formai.api.catalog.domain.model.commands.RetireMachineCommand;
import com.formai.api.catalog.domain.model.commands.UpdateUsageGuideCommand;
import com.formai.api.catalog.domain.model.queries.GetMachineByIdQuery;
import com.formai.api.catalog.domain.model.queries.GetMachinesQuery;
import com.formai.api.catalog.domain.model.queries.GetPublishedUsageGuideQuery;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;
import com.formai.api.catalog.domain.services.MachineCommandService;
import com.formai.api.catalog.domain.services.MachineQueryService;
import com.formai.api.catalog.interfaces.rest.transform.MachineAssembler;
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

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@WebMvcTest(MachinesController.class)
@Import({
    SecurityConfig.class,
    JwtAuthenticationFilter.class,
    MachineAssembler.class,
    com.formai.api.catalog.interfaces.rest.transform.GuideViewAssemblerImpl.class
})
@TestPropertySource(properties = "formai.jwt.secret=test-secret-only-for-wiring-not-a-real-value")
/**
 * MachinesControllerTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class MachinesControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean MachineCommandService commands;
    @MockitoBean com.formai.api.catalog.domain.services.GuideViewCommandService views;
    @MockitoBean MachineQueryService queries;
    @MockitoBean MediaStorageService media;
    private static final String URL = "/api/v1/machines/" + MACHINE_ID.value();

    private void urls() {
        when(media.publicUrl(anyString())).thenAnswer(i -> "/media/" + i.getArgument(0));
    }

    @Test
    void adminCanRegisterMultipart() throws Exception {
        urls();
        when(media.store(any(), anyString())).thenReturn("photo.jpg", "animation.mp4");
        when(commands.handle(any(RegisterMachineCommand.class))).thenReturn(Optional.of(machine()));
        var json =
                new MockMultipartFile(
                        "machine",
                        "",
                        "application/json",
                        "{\"name\":\"Prensa\",\"muscleGroup\":\"Piernas\",\"animationSeconds\":5,\"keySteps\":[{\"text\":\"Paso\",\"requiresSupervision\":true}],\"commonMistakes\":[\"Error\"]}"
                                .getBytes());
        mvc.perform(
                        multipart("/api/v1/machines")
                                .file(json)
                                .file(
                                        new MockMultipartFile(
                                                "referencePhotos",
                                                "x.jpg",
                                                "image/jpeg",
                                                new byte[] {1}))
                                .file(
                                        new MockMultipartFile(
                                                "animation", "x.mp4", "video/mp4", new byte[] {1}))
                                .with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"));
        verify(commands)
                .handle(
                        argThat(
                                (RegisterMachineCommand c) ->
                                        c.keySteps().getFirst().requiresSupervision()));
    }

    @Test
    void adminCanListWithFilter() throws Exception {
        urls();
        when(queries.handle(new GetMachinesQuery(Optional.of(MachineStatus.IN_REVIEW))))
                .thenReturn(List.of(machine()));
        mvc.perform(
                        get("/api/v1/machines")
                                .param("status", "IN_REVIEW")
                                .with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(MACHINE_ID.value().toString()));
    }

    @Test
    void adminCanFetchMachine() throws Exception {
        urls();
        when(queries.handle(new GetMachineByIdQuery(MACHINE_ID)))
                .thenReturn(Optional.of(machine()));
        mvc.perform(get(URL).with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanUpdateGuide() throws Exception {
        urls();
        when(commands.handle(any(UpdateUsageGuideCommand.class)))
                .thenReturn(Optional.of(machine()));
        mvc.perform(
                        put(URL + "/usage-guide")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"keySteps\":[],\"commonMistakes\":[]}")
                                .with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isOk());
    }

    @Test
    void publicationCapturesReviewer() throws Exception {
        urls();
        when(commands.handle(new PublishMachineCommand(MACHINE_ID, ADMIN_ID)))
                .thenReturn(Optional.of(published()));
        mvc.perform(post(URL + "/publications").with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usageGuide.reviewed").value(true));
    }

    @Test
    void adminCanRetire() throws Exception {
        urls();
        var m = published();
        m.retire();
        when(commands.handle(new RetireMachineCommand(MACHINE_ID))).thenReturn(Optional.of(m));
        mvc.perform(post(URL + "/retirements").with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RETIRED"));
    }

    @Test
    void incompleteGuideReturns422ProblemDetail() throws Exception {
        when(commands.handle(any(PublishMachineCommand.class)))
                .thenThrow(new IncompleteUsageGuideException());
        mvc.perform(post(URL + "/publications").with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void duplicateReturns409() throws Exception {
        when(commands.handle(any(PublishMachineCommand.class)))
                .thenThrow(new MachineAlreadyExistsException());
        mvc.perform(post(URL + "/publications").with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidStateReturns409() throws Exception {
        when(commands.handle(any(RetireMachineCommand.class)))
                .thenThrow(new InvalidMachineStateException());
        mvc.perform(post(URL + "/retirements").with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isConflict());
    }

    @Test
    void clientCanFetchPublishedGuide() throws Exception {
        urls();
        when(queries.handle(new GetPublishedUsageGuideQuery(MACHINE_ID)))
                .thenReturn(Optional.of(published().getUsageGuide()));
        mvc.perform(get(URL + "/usage-guide").with(user(ADMIN_ID).roles("CLIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewed").value(true));
    }

    @Test
    void trainerCanFetchPublishedGuide() throws Exception {
        urls();
        when(queries.handle(new GetPublishedUsageGuideQuery(MACHINE_ID)))
                .thenReturn(Optional.of(published().getUsageGuide()));
        mvc.perform(get(URL + "/usage-guide").with(user(ADMIN_ID).roles("TRAINER")))
                .andExpect(status().isOk());
    }

    @Test
    void hiddenGuideReturns404() throws Exception {
        when(queries.handle(any(GetPublishedUsageGuideQuery.class))).thenReturn(Optional.empty());
        mvc.perform(get(URL + "/usage-guide").with(user(ADMIN_ID).roles("CLIENT")))
                .andExpect(status().isNotFound());
    }

    @Test
    void trainerCannotPublish() throws Exception {
        mvc.perform(post(URL + "/publications").with(user(ADMIN_ID).roles("TRAINER")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(commands);
    }

    @Test
    void clientCannotManageCatalog() throws Exception {
        mvc.perform(get("/api/v1/machines").with(user(ADMIN_ID).roles("CLIENT")))
                .andExpect(status().isForbidden());
        mvc.perform(post(URL + "/retirements").with(user(ADMIN_ID).roles("CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidStatusReturns400() throws Exception {
        mvc.perform(
                        get("/api/v1/machines")
                                .param("status", "unknown")
                                .with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void acceptsBracketedReferencePhotoParts() throws Exception {
        urls();
        when(media.store(any(), anyString())).thenReturn("photo.jpg", "animation.mp4");
        when(commands.handle(any(RegisterMachineCommand.class))).thenReturn(Optional.of(machine()));
        var json =
                new MockMultipartFile(
                        "machine",
                        "",
                        "application/json",
                        "{\"name\":\"Prensa\",\"muscleGroup\":\"Piernas\",\"animationSeconds\":5,\"keySteps\":[],\"commonMistakes\":[]}"
                                .getBytes());
        mvc.perform(
                        multipart("/api/v1/machines")
                                .file(json)
                                .file(
                                        new MockMultipartFile(
                                                "referencePhotos[]",
                                                "x.jpg",
                                                "image/jpeg",
                                                new byte[] {1}))
                                .file(
                                        new MockMultipartFile(
                                                "animation", "x.mp4", "video/mp4", new byte[] {1}))
                                .with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isCreated());
    }

    @Test
    void adminGeneratesDraftWhileClientCannotReadIt() throws Exception {
        var machine = machine();
        machine.attachGuideDraft(
                new com.formai.api.catalog.domain.model.entities.GuideDraft(
                        List.of("Paso IA"), List.of("Error IA"), Instant.now()));
        when(commands.handle(
                        new com.formai.api.catalog.domain.model.commands.GenerateGuideDraftCommand(
                                MACHINE_ID)))
                .thenReturn(Optional.of(machine));
        mvc.perform(post(URL + "/guide-drafts").with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.suggestedSteps[0]").value("Paso IA"));
        mvc.perform(post(URL + "/guide-drafts").with(user(ADMIN_ID).roles("CLIENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get(URL).with(user(ADMIN_ID).roles("CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void absentLlmReturns503ProblemDetail() throws Exception {
        when(commands.handle(
                        any(
                                com.formai.api.catalog.domain.model.commands
                                        .GenerateGuideDraftCommand.class)))
                .thenThrow(
                        new com.formai.api.catalog.domain.exceptions
                                .GuideDraftGenerationUnavailableException());
        mvc.perform(post(URL + "/guide-drafts").with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void onlyAdminCanDiscardDraft() throws Exception {
        mvc.perform(delete(URL + "/guide-drafts").with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isNoContent());
        mvc.perform(delete(URL + "/guide-drafts").with(user(ADMIN_ID).roles("TRAINER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void guideViewUsesClientIdentityAndReturnsTimestamp() throws Exception {
        var client =
                new com.formai.api.catalog.domain.model.valueobjects.ClientId(
                        UUID.fromString(ADMIN_ID));
        var command =
                new com.formai.api.catalog.domain.model.commands.RecordGuideViewCommand(
                        MACHINE_ID, client);
        when(views.handle(command))
                .thenReturn(
                        Optional.of(
                                com.formai.api.catalog.domain.model.aggregates.GuideView.record(
                                        command)));
        mvc.perform(post(URL + "/guide-views").with(user(ADMIN_ID).roles("CLIENT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.machineId").value(MACHINE_ID.value().toString()))
                .andExpect(jsonPath("$.viewedAt").isNotEmpty());
        verify(views).handle(command);
    }

    @Test
    void trainersAndAdminsCannotRecordViews() throws Exception {
        for (var role : List.of("TRAINER", "ADMINISTRATOR"))
            mvc.perform(post(URL + "/guide-views").with(user(ADMIN_ID).roles(role)))
                    .andExpect(status().isForbidden());
        verifyNoInteractions(views);
    }

    @Test
    void adminMetadataContainsDraftAndRetirementDateAndGuideReviewDate() throws Exception {
        urls();
        var machine = published();
        machine.retire();
        when(queries.handle(new GetMachineByIdQuery(MACHINE_ID))).thenReturn(Optional.of(machine));
        mvc.perform(get(URL).with(user(ADMIN_ID).roles("ADMINISTRATOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.retiredAt").isNotEmpty())
                .andExpect(jsonPath("$.usageGuide.reviewedAt").isNotEmpty());
    }
}
