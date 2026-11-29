package com.formai.api.planning.interfaces.rest;

import com.formai.api.planning.domain.exceptions.ExerciseAlreadyExistsException;
import com.formai.api.planning.domain.exceptions.ExerciseInUseException;
import com.formai.api.planning.domain.exceptions.ExerciseNotFoundException;
import com.formai.api.planning.domain.exceptions.InvalidMuscleGroupException;
import com.formai.api.planning.domain.exceptions.MachineNotPublishedException;
import com.formai.api.planning.domain.model.commands.ArchiveExerciseCommand;
import com.formai.api.planning.domain.model.commands.CreateExerciseCommand;
import com.formai.api.planning.domain.model.commands.DeleteExerciseCommand;
import com.formai.api.planning.domain.model.commands.LinkExerciseToMachineCommand;
import com.formai.api.planning.domain.model.commands.RestoreExerciseCommand;
import com.formai.api.planning.domain.model.queries.GetExerciseByIdQuery;
import com.formai.api.planning.domain.model.queries.GetExercisesQuery;
import com.formai.api.planning.domain.model.aggregates.Exercise;
import com.formai.api.planning.domain.model.valueobjects.ExerciseOrigin;
import com.formai.api.planning.domain.model.valueobjects.ExerciseSummary;
import com.formai.api.planning.domain.model.valueobjects.ExerciseSummaryPage;
import com.formai.api.planning.domain.model.valueobjects.MuscleGroup;
import com.formai.api.planning.domain.model.valueobjects.ExerciseStatus;
import com.formai.api.planning.domain.model.valueobjects.MachineId;
import com.formai.api.planning.domain.services.ExerciseCommandService;
import com.formai.api.planning.domain.services.ExerciseQueryService;
import com.formai.api.planning.interfaces.rest.transform.ExerciseAssemblerImpl;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.formai.api.planning.PlanningTestData.SQUAT_ID;
import static com.formai.api.planning.PlanningTestData.TRAINER_HOLDER_ID;
import static com.formai.api.planning.PlanningTestData.squat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExercisesController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, ExerciseAssemblerImpl.class})
@TestPropertySource(properties = "formai.jwt.secret=test-secret-only-for-wiring-not-a-real-value")
class ExercisesControllerTest {

    private static final RequestPostProcessor TRAINER = user(TRAINER_HOLDER_ID).roles("TRAINER");

    private static final String SQUAT_BODY = "{\"name\":\"Squat\",\"muscleGroup\":\"Piernas\",\"equipment\":\"Barbell\"}";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ExerciseCommandService exerciseCommandService;

    @MockitoBean
    ExerciseQueryService exerciseQueryService;

    @Test
    void shouldReturn201WhenAnExerciseIsCreated() throws Exception {
        when(exerciseCommandService.handle(argThat((CreateExerciseCommand command) ->
                command.holderId().equals(TRAINER_HOLDER_ID) && command.name().value().equals("Squat"))))
                .thenReturn(Optional.of(squat()));
        returnsSummaryOf(squat(), 0);

        mockMvc.perform(post("/api/v1/exercises").contentType(MediaType.APPLICATION_JSON).content(SQUAT_BODY).with(TRAINER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.origin").value("OWN"))
                .andExpect(jsonPath("$.routineCount").value(0))
                .andExpect(jsonPath("$.id").value(SQUAT_ID.value().toString()))
                .andExpect(jsonPath("$.muscleGroup").value("Piernas"))
                .andExpect(jsonPath("$.equipment").value("Barbell"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldReturn400WhenTheNameIsMissing() throws Exception {
        mockMvc.perform(post("/api/v1/exercises").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"muscleGroup\":\"Piernas\"}").with(TRAINER))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(exerciseCommandService);
    }

    @Test
    void shouldReturn409ForADuplicateName() throws Exception {
        when(exerciseCommandService.handle(any(CreateExerciseCommand.class)))
                .thenThrow(new ExerciseAlreadyExistsException("Squat"));

        mockMvc.perform(post("/api/v1/exercises").contentType(MediaType.APPLICATION_JSON).content(SQUAT_BODY).with(TRAINER))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturn422ForAMuscleGroupThatIsNotStandard() throws Exception {
        when(exerciseCommandService.handle(any(CreateExerciseCommand.class)))
                .thenThrow(new InvalidMuscleGroupException("Legs"));

        mockMvc.perform(post("/api/v1/exercises").contentType(MediaType.APPLICATION_JSON).content(SQUAT_BODY).with(TRAINER))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shouldListTheCatalogFilteredBySearchMuscleGroupOriginAndStatus() throws Exception {
        when(exerciseQueryService.handle(argThat((GetExercisesQuery query) ->
                query.search().equals(Optional.of("squ")) && query.status().equals(Optional.of(ExerciseStatus.ACTIVE))
                        && query.muscleGroup().equals(Optional.of(new MuscleGroup("Piernas")))
                        && query.origin().equals(Optional.of(ExerciseOrigin.GLOBAL)))))
                .thenReturn(new ExerciseSummaryPage(List.of(new ExerciseSummary(globalSquat(), 3)), 0, 20, 1, 1));

        mockMvc.perform(get("/api/v1/exercises").param("search", "squ").param("status", "active")
                        .param("muscleGroup", "Piernas").param("origin", "global").with(TRAINER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Squat"))
                .andExpect(jsonPath("$.content[0].origin").value("GLOBAL"))
                .andExpect(jsonPath("$.content[0].routineCount").value(3))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void shouldReturn400ForAnUnknownStatus() throws Exception {
        mockMvc.perform(get("/api/v1/exercises").param("status", "DELETED").with(TRAINER))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn400ForAnUnknownOrigin() throws Exception {
        mockMvc.perform(get("/api/v1/exercises").param("origin", "SHARED").with(TRAINER))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn404ForAnExerciseOfAnotherTrainer() throws Exception {
        when(exerciseQueryService.handle(any(GetExerciseByIdQuery.class))).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/exercises/" + SQUAT_ID.value()).with(TRAINER))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn204WhenAnUnusedExerciseIsDeleted() throws Exception {
        mockMvc.perform(delete("/api/v1/exercises/" + SQUAT_ID.value()).with(TRAINER))
                .andExpect(status().isNoContent());

        verify(exerciseCommandService).handle(new DeleteExerciseCommand(SQUAT_ID, TRAINER_HOLDER_ID));
    }

    @Test
    void shouldReturn409WhenDeletingAnExerciseInUse() throws Exception {
        doThrow(new ExerciseInUseException()).when(exerciseCommandService).handle(any(DeleteExerciseCommand.class));

        mockMvc.perform(delete("/api/v1/exercises/" + SQUAT_ID.value()).with(TRAINER))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldArchiveAndRestore() throws Exception {
        var archived = squat();
        archived.archive();
        when(exerciseCommandService.handle(any(ArchiveExerciseCommand.class))).thenReturn(Optional.of(archived));
        when(exerciseCommandService.handle(any(RestoreExerciseCommand.class))).thenReturn(Optional.of(squat()));
        when(exerciseQueryService.handle(any(GetExerciseByIdQuery.class)))
                .thenReturn(Optional.of(new ExerciseSummary(archived, 0)))
                .thenReturn(Optional.of(new ExerciseSummary(squat(), 0)));

        mockMvc.perform(post("/api/v1/exercises/" + SQUAT_ID.value() + "/archivals").with(TRAINER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ARCHIVED"));
        mockMvc.perform(post("/api/v1/exercises/" + SQUAT_ID.value() + "/restorations").with(TRAINER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldRejectARequestWithoutJwt() throws Exception {
        mockMvc.perform(get("/api/v1/exercises"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturn403ForAClientToken() throws Exception {
        mockMvc.perform(get("/api/v1/exercises").with(user(TRAINER_HOLDER_ID).roles("CLIENT")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(exerciseQueryService);
    }

    @Test
    void shouldReturn200WhenTheExerciseIsLinkedToAPublishedMachine() throws Exception {
        var machineId = UUID.randomUUID();
        var linked = squat();
        linked.linkToMachine(new LinkExerciseToMachineCommand(SQUAT_ID, TRAINER_HOLDER_ID,
                new MachineId(machineId)));
        when(exerciseCommandService.handle(any(LinkExerciseToMachineCommand.class))).thenReturn(Optional.of(linked));
        returnsSummaryOf(linked, 1);

        mockMvc.perform(put("/api/v1/exercises/{id}/machine-link", SQUAT_ID.value())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"machineId\":\"" + machineId + "\"}").with(TRAINER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.machineId").value(machineId.toString()));
    }

    @Test
    void shouldReturn422WhenTheMachineIsNotPublished() throws Exception {
        when(exerciseCommandService.handle(any(LinkExerciseToMachineCommand.class)))
                .thenThrow(new MachineNotPublishedException());

        mockMvc.perform(put("/api/v1/exercises/{id}/machine-link", SQUAT_ID.value())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"machineId\":\"" + UUID.randomUUID() + "\"}").with(TRAINER))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void shouldReturn400WhenTheMachineIdIsMissing() throws Exception {
        mockMvc.perform(put("/api/v1/exercises/{id}/machine-link", SQUAT_ID.value())
                        .contentType(MediaType.APPLICATION_JSON).content("{}").with(TRAINER))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(exerciseCommandService);
    }

    @Test
    void shouldReturn404WhenLinkingAnotherTrainersExercise() throws Exception {
        when(exerciseCommandService.handle(any(LinkExerciseToMachineCommand.class)))
                .thenThrow(new ExerciseNotFoundException());

        mockMvc.perform(put("/api/v1/exercises/{id}/machine-link", SQUAT_ID.value())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"machineId\":\"" + UUID.randomUUID() + "\"}").with(TRAINER))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn403WhenAClientLinksAMachine() throws Exception {
        mockMvc.perform(put("/api/v1/exercises/{id}/machine-link", SQUAT_ID.value())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"machineId\":\"" + UUID.randomUUID() + "\"}")
                        .with(user(TRAINER_HOLDER_ID).roles("CLIENT")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(exerciseCommandService);
    }

    private void returnsSummaryOf(Exercise exercise, long routineCount) {
        when(exerciseQueryService.handle(any(GetExerciseByIdQuery.class)))
                .thenReturn(Optional.of(new ExerciseSummary(exercise, routineCount)));
    }

    private static Exercise globalSquat() {
        var exercise = squat();
        exercise.setHolderId(null);
        return exercise;
    }

    private static final RequestPostProcessor ADMIN = user("99999999-9999-9999-9999-999999999999").roles("ADMINISTRATOR");

    @Test
    void shouldAllowAdministratorsToListGlobalExercisesWithMachineIds() throws Exception {
        var exercise = globalSquat();
        var machineId = UUID.randomUUID();
        exercise.setMachineId(new MachineId(machineId));
        when(exerciseQueryService.handle(argThat((GetExercisesQuery query) ->
                query.origin().equals(Optional.of(ExerciseOrigin.GLOBAL)))))
                .thenReturn(new ExerciseSummaryPage(List.of(new ExerciseSummary(exercise, 0)), 0, 20, 1, 1));
        mockMvc.perform(get("/api/v1/exercises").param("origin", "GLOBAL").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].origin").value("GLOBAL"))
                .andExpect(jsonPath("$.content[0].machineId").value(machineId.toString()));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"", "OWN"})
    void shouldDenyAdministratorsListingOutsideTheGlobalCatalog(String origin) throws Exception {
        mockMvc.perform(get("/api/v1/exercises").param("origin", origin).with(ADMIN))
                .andExpect(status().isForbidden());
        verifyNoInteractions(exerciseQueryService);
    }

    @Test
    void shouldPassOnlyGlobalScopeWhenAnAdministratorLinksAnExercise() throws Exception {
        var linked = globalSquat();
        var machineId = UUID.randomUUID();
        linked.setMachineId(new MachineId(machineId));
        when(exerciseCommandService.handle(new LinkExerciseToMachineCommand(SQUAT_ID, null, new MachineId(machineId))))
                .thenReturn(Optional.of(linked));
        returnsSummaryOf(linked, 0);
        mockMvc.perform(put("/api/v1/exercises/{id}/machine-link", SQUAT_ID.value()).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"machineId\":\"" + machineId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origin").value("GLOBAL"))
                .andExpect(jsonPath("$.machineId").value(machineId.toString()));
        verify(exerciseCommandService).handle(new LinkExerciseToMachineCommand(SQUAT_ID, null, new MachineId(machineId)));
    }

    @Test
    void shouldReturn404ForANonGlobalExerciseWhenAnAdministratorLinks() throws Exception {
        when(exerciseCommandService.handle(any(LinkExerciseToMachineCommand.class)))
                .thenThrow(new ExerciseNotFoundException());
        mockMvc.perform(put("/api/v1/exercises/{id}/machine-link", SQUAT_ID.value()).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"machineId\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn422ForAnUnpublishedMachineWhenAnAdministratorLinks() throws Exception {
        when(exerciseCommandService.handle(any(LinkExerciseToMachineCommand.class)))
                .thenThrow(new MachineNotPublishedException());
        mockMvc.perform(put("/api/v1/exercises/{id}/machine-link", SQUAT_ID.value()).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"machineId\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shouldKeepOtherExerciseRoutesTrainerOnly() throws Exception {
        mockMvc.perform(post("/api/v1/exercises").with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(SQUAT_BODY)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/exercises/{id}", SQUAT_ID.value()).with(ADMIN)).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/exercises/{id}", SQUAT_ID.value()).with(ADMIN)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/exercises/{id}/archivals", SQUAT_ID.value()).with(ADMIN)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/exercises/{id}/restorations", SQUAT_ID.value()).with(ADMIN)).andExpect(status().isForbidden());
        verifyNoInteractions(exerciseCommandService, exerciseQueryService);
    }

}
