package com.formai.api.recognition.application.internal.outboundservices.inference;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.formai.api.recognition.domain.exceptions.RecognitionServiceUnavailableException;
import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand;
import com.formai.api.recognition.domain.model.events.ModelVersionActivated;
import com.formai.api.recognition.domain.model.queries.GetRecognitionModelQuery;
import com.formai.api.recognition.domain.model.queries.GetRecognizableMachinesQuery;
import com.formai.api.recognition.domain.model.valueobjects.AccuracyMetrics;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.services.RecognitionModelQueryService;
import com.formai.api.recognition.domain.services.RecognizableMachineQueryService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.imageio.ImageIO;

@ExtendWith(MockitoExtension.class)
/**
 * OnnxMachineRecognitionServiceTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class OnnxMachineRecognitionServiceTest {
    @Mock RecognitionModelQueryService models;
    @Mock RecognizableMachineQueryService machines;
    @TempDir Path temp;

    private OnnxMachineRecognitionService service() {
        return new OnnxMachineRecognitionService(
                Path.of("src/test/resources/recognition").toAbsolutePath().toString(),
                new ObjectMapper(),
                models,
                machines);
    }

    private void available() {
        var green =
                RecognizableMachine.syncFrom(
                        new SyncRecognizableMachineCommand(
                                OTHER_MACHINE_ID, "PRESS DE PECHO", "Pecho", true));
        var blue =
                RecognizableMachine.syncFrom(
                        new SyncRecognizableMachineCommand(
                                new MachineId(UUID.randomUUID()),
                                "JALON_POLEA_ALTA",
                                "Espalda",
                                true));
        when(machines.handle(new GetRecognizableMachinesQuery(true)))
                .thenReturn(List.of(machine(), green, blue));
    }

    private byte[] photo(Color color) throws Exception {
        var image = new BufferedImage(30, 30, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, 30, 30);
        g.dispose();
        var out = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", out);
        return out.toByteArray();
    }

    @Test
    void noLoadedModelIsUnavailable() {
        try (var service = service()) {
            assertThatThrownBy(() -> service.classify(new byte[] {1}))
                    .isInstanceOf(RecognitionServiceUnavailableException.class);
        }
    }

    @Test
    void mapsRedRgbInputToExpectedLabel() throws Exception {
        available();
        try (var service = service()) {
            service.load(1);
            var result = service.classify(photo(Color.RED));
            assertThat(result).hasSize(3);
            assertThat(result.getFirst().machineId()).isEqualTo(MACHINE_ID);
            assertThat(result.getFirst().confidence().value())
                    .isBetween(new BigDecimal("0.93"), new BigDecimal("0.96"));
            assertThat(service.activeModelVersion()).isEqualTo(1);
        }
    }

    @Test
    void preservesGreenChannelOrderAndNormalizesNames() throws Exception {
        available();
        try (var service = service()) {
            service.load(1);
            assertThat(service.classify(photo(Color.GREEN)).getFirst().machineId())
                    .isEqualTo(OTHER_MACHINE_ID);
        }
    }

    @Test
    void corruptImageReturnsNoPredictions() {
        try (var service = service()) {
            service.load(1);
            assertThat(service.classify(new byte[] {1, 2, 3})).isEmpty();
            assertThat(service.isReadable(new byte[] {1, 2, 3})).isFalse();
        }
    }

    @Test
    void dropsUnavailableLabelsWithoutRenormalizing() throws Exception {
        when(machines.handle(new GetRecognizableMachinesQuery(true)))
                .thenReturn(
                        List.of(
                                RecognizableMachine.syncFrom(
                                        new SyncRecognizableMachineCommand(
                                                OTHER_MACHINE_ID,
                                                "Press de pecho",
                                                "Pecho",
                                                true))));
        try (var service = service()) {
            service.load(1);
            var result = service.classify(photo(Color.RED));
            assertThat(result).hasSize(1);
            assertThat(result.getFirst().confidence().value()).isLessThan(new BigDecimal("0.02"));
        }
    }

    @Test
    void validImageWithUnknownLabelsIsReadable() throws Exception {
        when(machines.handle(new GetRecognizableMachinesQuery(true))).thenReturn(List.of());
        try (var service = service()) {
            service.load(1);
            var photo = photo(Color.RED);
            assertThat(service.classify(photo)).isEmpty();
            assertThat(service.isReadable(photo)).isTrue();
        }
    }

    @Test
    void swapsVersionAndLabelsTogether() throws Exception {
        available();
        for (var version : List.of("v1", "v2")) {
            Files.createDirectory(temp.resolve(version));
            Files.copy(
                    Path.of("src/test/resources/recognition/v1/model.onnx"),
                    temp.resolve(version + "/model.onnx"));
            Files.copy(
                    Path.of("src/test/resources/recognition/v1/labels.json"),
                    temp.resolve(version + "/labels.json"));
        }
        try (var service =
                new OnnxMachineRecognitionService(
                        temp.toString(), new ObjectMapper(), models, machines)) {
            service.load(1);
            service.on(new ModelVersionActivated(2));
            assertThat(service.activeModelVersion()).isEqualTo(2);
            assertThat(service.classify(photo(Color.RED)).getFirst().machineId())
                    .isEqualTo(MACHINE_ID);
        }
    }

    @Test
    void failedSwapNeverServesStaleVersion() {
        try (var service = service()) {
            service.load(1);
            service.on(new ModelVersionActivated(999));
            assertThat(service.activeModelVersion()).isZero();
            assertThatThrownBy(() -> service.classify(new byte[] {1}))
                    .isInstanceOf(RecognitionServiceUnavailableException.class);
        }
    }

    @Test
    void startupLoadsActiveVersion() {
        var model = model();
        model.registerVersion(
                new RegisterModelVersionCommand(
                        1,
                        new AccuracyMetrics(new BigDecimal("90"), new BigDecimal("98")),
                        Instant.now()));
        model.activateVersion(new ActivateModelVersionCommand(1));
        when(models.handle(new GetRecognitionModelQuery(RecognitionModel.DEFAULT_ID)))
                .thenReturn(Optional.of(model));
        try (var service = service()) {
            service.loadActiveVersion();
            assertThat(service.activeModelVersion()).isEqualTo(1);
        }
    }

    @Test
    void startupWithoutArtifactDoesNotAbortApplication() {
        when(models.handle(any())).thenThrow(new IllegalStateException("missing"));
        try (var service = service()) {
            assertThatCode(service::loadActiveVersion).doesNotThrowAnyException();
            assertThat(service.activeModelVersion()).isZero();
        }
    }

    @Test
    void rejectsLabelsWithWrongShape() throws Exception {
        Files.createDirectory(temp.resolve("v1"));
        Files.copy(
                Path.of("src/test/resources/recognition/v1/model.onnx"),
                temp.resolve("v1/model.onnx"));
        Files.writeString(temp.resolve("v1/labels.json"), "[\"Only one label\"]");
        try (var service =
                new OnnxMachineRecognitionService(
                        temp.toString(), new ObjectMapper(), models, machines)) {
            assertThatThrownBy(() -> service.load(1))
                    .isInstanceOf(RecognitionServiceUnavailableException.class);
        }
    }
}
