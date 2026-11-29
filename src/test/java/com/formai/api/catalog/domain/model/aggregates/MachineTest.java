package com.formai.api.catalog.domain.model.aggregates;

import static com.formai.api.catalog.CatalogTestData.*;

import static org.assertj.core.api.Assertions.*;

import com.formai.api.catalog.domain.exceptions.IncompleteUsageGuideException;
import com.formai.api.catalog.domain.exceptions.InvalidMachineStateException;
import com.formai.api.catalog.domain.model.commands.PublishMachineCommand;
import com.formai.api.catalog.domain.model.commands.RegisterMachineCommand;
import com.formai.api.catalog.domain.model.commands.UpdateUsageGuideCommand;
import com.formai.api.catalog.domain.model.valueobjects.CommonMistake;
import com.formai.api.catalog.domain.model.valueobjects.GuideAnimation;
import com.formai.api.catalog.domain.model.valueobjects.KeyStep;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * MachineTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class MachineTest {
    @Test
    void registersInReview() {
        var machine = machine();
        assertThat(machine.getStatus()).isEqualTo(MachineStatus.IN_REVIEW);
        assertThat(machine.isPublished()).isFalse();
        assertThat(machine.getReferencePhotos()).hasSize(8);
    }

    @Test
    void publishesACompleteGuideWithReviewer() {
        var machine = published();
        assertThat(machine.isPublished()).isTrue();
        assertThat(machine.getUsageGuide().getReview().reviewerHolderId()).isEqualTo(ADMIN_ID);
        assertThat(machine.getUsageGuide().getReview().decidedAt()).isNotNull();
    }

    @Test
    void rejectsFewerThanEightPhotos() {
        var c = registerCommand();
        var machine =
                Machine.register(
                        new RegisterMachineCommand(
                                c.name(),
                                c.muscleGroup(),
                                c.referencePhotos().subList(0, 7),
                                c.animation(),
                                c.keySteps(),
                                c.commonMistakes()));
        assertThatThrownBy(
                        () -> machine.publish(new PublishMachineCommand(machine.getId(), ADMIN_ID)))
                .isInstanceOf(IncompleteUsageGuideException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 5})
    void rejectsInvalidStepCounts(int count) {
        var machine = machine();
        machine.updateGuide(
                new UpdateUsageGuideCommand(
                        MACHINE_ID,
                        Optional.empty(),
                        Collections.nCopies(count, new KeyStep("Paso", false)),
                        machine.getUsageGuide().getCommonMistakes()));
        assertThatThrownBy(() -> machine.publish(new PublishMachineCommand(MACHINE_ID, ADMIN_ID)))
                .isInstanceOf(IncompleteUsageGuideException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 3})
    void rejectsInvalidMistakeCounts(int count) {
        var machine = machine();
        machine.updateGuide(
                new UpdateUsageGuideCommand(
                        MACHINE_ID,
                        Optional.empty(),
                        machine.getUsageGuide().getKeySteps(),
                        Collections.nCopies(count, new CommonMistake("Error"))));
        assertThatThrownBy(() -> machine.publish(new PublishMachineCommand(MACHINE_ID, ADMIN_ID)))
                .isInstanceOf(IncompleteUsageGuideException.class);
    }

    @Test
    void rejectsLongAnimation() {
        var machine = machine();
        machine.updateGuide(
                new UpdateUsageGuideCommand(
                        MACHINE_ID,
                        Optional.of(new GuideAnimation("video.mp4", 31)),
                        machine.getUsageGuide().getKeySteps(),
                        machine.getUsageGuide().getCommonMistakes()));
        assertThatThrownBy(() -> machine.publish(new PublishMachineCommand(MACHINE_ID, ADMIN_ID)))
                .isInstanceOf(IncompleteUsageGuideException.class);
    }

    @Test
    void changingPublishedGuideRequiresReviewAgain() {
        var machine = published();
        machine.updateGuide(
                new UpdateUsageGuideCommand(
                        MACHINE_ID,
                        Optional.empty(),
                        List.of(new KeyStep("Nuevo paso", false)),
                        List.of(new CommonMistake("Error"))));
        assertThat(machine.isPublished()).isFalse();
        assertThat(machine.getUsageGuide().isReviewed()).isFalse();
    }

    @Test
    void retiresWithoutLosingGuide() {
        var machine = published();
        machine.retire();
        assertThat(machine.getStatus()).isEqualTo(MachineStatus.RETIRED);
        assertThat(machine.getUsageGuide()).isNotNull();
        assertThat(machine.isPublished()).isFalse();
    }

    @Test
    void cannotRetireUnpublished() {
        assertThatThrownBy(() -> machine().retire())
                .isInstanceOf(InvalidMachineStateException.class);
    }

    @Test
    void cannotPublishTwice() {
        var machine = published();
        assertThatThrownBy(() -> machine.publish(new PublishMachineCommand(MACHINE_ID, ADMIN_ID)))
                .isInstanceOf(InvalidMachineStateException.class);
    }

    @Test
    void cannotEditOrRepublishRetired() {
        var machine = published();
        machine.retire();
        assertThatThrownBy(
                        () ->
                                machine.updateGuide(
                                        new UpdateUsageGuideCommand(
                                                MACHINE_ID,
                                                Optional.empty(),
                                                List.of(),
                                                List.of())))
                .isInstanceOf(InvalidMachineStateException.class);
        assertThatThrownBy(() -> machine.publish(new PublishMachineCommand(MACHINE_ID, ADMIN_ID)))
                .isInstanceOf(InvalidMachineStateException.class);
    }

    @Test
    void draftsStaySeparateAndPublicationClearsThem() {
        var machine = com.formai.api.catalog.CatalogTestData.machine();
        var original = machine.getUsageGuide();
        machine.attachGuideDraft(
                new com.formai.api.catalog.domain.model.entities.GuideDraft(
                        List.of("Ajusta el asiento"),
                        List.of("Evita bloquear las rodillas"),
                        Instant.now()));
        Assertions.assertThat(machine.getUsageGuide()).isSameAs(original);
        Assertions.assertThat(machine.getDraft()).isNotNull();
        machine.publish(
                new com.formai.api.catalog.domain.model.commands.PublishMachineCommand(
                        machine.getId(), "admin"));
        Assertions.assertThat(machine.getDraft()).isNull();
        Assertions.assertThatThrownBy(
                        () ->
                                machine.attachGuideDraft(
                                        new com.formai.api.catalog.domain.model.entities.GuideDraft(
                                                List.of("Paso"), List.of("Error"), Instant.now())))
                .isInstanceOf(
                        com.formai.api.catalog.domain.exceptions.InvalidMachineStateException
                                .class);
    }

    @Test
    void retirementKeepsReviewAndRecordsTimestamp() {
        var machine = com.formai.api.catalog.CatalogTestData.published();
        var review = machine.getUsageGuide().getReview();
        var before = Instant.now();
        machine.retire();
        Assertions.assertThat(machine.getRetiredAt()).isBetween(before, Instant.now());
        Assertions.assertThat(machine.getUsageGuide().getReview()).isEqualTo(review);
    }
}
