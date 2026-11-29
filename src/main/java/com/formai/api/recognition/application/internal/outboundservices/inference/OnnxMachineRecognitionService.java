package com.formai.api.recognition.application.internal.outboundservices.inference;

import ai.onnxruntime.OnnxJavaType;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ai.onnxruntime.TensorInfo;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.formai.api.recognition.domain.exceptions.RecognitionServiceUnavailableException;
import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.events.ModelVersionActivated;
import com.formai.api.recognition.domain.model.queries.GetRecognitionModelQuery;
import com.formai.api.recognition.domain.model.queries.GetRecognizableMachinesQuery;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceScore;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.model.valueobjects.Prediction;
import com.formai.api.recognition.domain.services.RecognitionModelQueryService;
import com.formai.api.recognition.domain.services.RecognizableMachineQueryService;

import jakarta.annotation.PreDestroy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;

/**
 * Runs the exported RGB 0..255 graph with normalization and softmax embedded. A synchronized swap
 * keeps the session, labels and version together and closes old native resources.
 * Startup/activation failure leaves inference unavailable; manual selection remains usable.
 *
 * @author Gonzalo Quedena
 */
@Service
public class OnnxMachineRecognitionService implements MachineRecognitionService, AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(OnnxMachineRecognitionService.class);
    private static final int SIZE = 224;
    private final Path modelsDir;
    private final ObjectMapper json;
    private final RecognitionModelQueryService models;
    private final RecognizableMachineQueryService machines;
    private final OrtEnvironment environment = OrtEnvironment.getEnvironment();
    private OrtSession session;
    private List<String> labels = List.of();
    private int version;

    public OnnxMachineRecognitionService(
            @Value("${formai.recognition.models-dir:var/models}") String modelsDir,
            ObjectMapper json,
            RecognitionModelQueryService models,
            RecognizableMachineQueryService machines) {
        this.modelsDir = Path.of(modelsDir).toAbsolutePath().normalize();
        this.json = json;
        this.models = models;
        this.machines = machines;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void loadActiveVersion() {
        try {
            models.handle(new GetRecognitionModelQuery(RecognitionModel.DEFAULT_ID))
                    .flatMap(RecognitionModel::activeVersion)
                    .ifPresent(v -> load(v.getNumber()));
        } catch (RuntimeException ex) {
            log.warn("Recognition model could not be loaded; manual selection is available");
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ModelVersionActivated event) {
        try {
            load(event.number());
        } catch (RuntimeException ex) {
            log.warn("Activated recognition model could not be loaded; inference is unavailable");
        }
    }

    public synchronized void load(int number) {
        OrtSession candidate = null;
        try {
            if (number < 1) throw new IllegalArgumentException("Invalid model version");
            var folder = modelsDir.resolve("v" + number);
            var modelFile = folder.resolve("model.onnx");
            if (!modelFile.toRealPath().startsWith(modelsDir.toRealPath())
                    || Files.size(modelFile) > 20 * 1024 * 1024)
                throw new IOException("Invalid model file");
            var labelsFile = folder.resolve("labels.json");
            if (!labelsFile.toRealPath().startsWith(modelsDir.toRealPath())
                    || Files.size(labelsFile) > 1024 * 1024)
                throw new IOException("Invalid labels file");
            List<String> newLabels =
                    json.readValue(labelsFile.toFile(), new TypeReference<List<String>>() {});
            if (newLabels == null
                    || newLabels.isEmpty()
                    || newLabels.stream().anyMatch(l -> l == null || l.isBlank())
                    || newLabels.stream()
                                    .map(OnnxMachineRecognitionService::normalize)
                                    .distinct()
                                    .count()
                            != newLabels.size()) throw new IOException("Invalid labels");
            try (var options = new OrtSession.SessionOptions()) {
                candidate = environment.createSession(modelFile.toString(), options);
            }
            var input = (TensorInfo) candidate.getInputInfo().get("image").getInfo();
            var output = (TensorInfo) candidate.getOutputInfo().get("probabilities").getInfo();
            if (input.type != OnnxJavaType.FLOAT
                    || !Arrays.equals(input.getShape(), new long[] {1, 3, SIZE, SIZE})
                    || output.type != OnnxJavaType.FLOAT
                    || !Arrays.equals(output.getShape(), new long[] {1, newLabels.size()}))
                throw new IOException("Unexpected model signature");
            closeSession();
            session = candidate;
            candidate = null;
            labels = List.copyOf(newLabels);
            version = number;
        } catch (Exception ex) {
            if (candidate != null)
                try {
                    candidate.close();
                } catch (OrtException ignored) {
                }
            closeSession();
            labels = List.of();
            version = 0;
            throw new RecognitionServiceUnavailableException();
        }
    }

    public synchronized List<Prediction> classify(byte[] photo) {
        if (session == null) throw new RecognitionServiceUnavailableException();
        if (photo == null || photo.length > 10 * 1024 * 1024)
            throw new IllegalArgumentException("Photo must be at most 10 MB");
        BufferedImage source = decode(photo);
        if (source == null) return List.of();
        var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        graphics.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(source, 0, 0, SIZE, SIZE, null);
        graphics.dispose();
        int plane = SIZE * SIZE;
        float[] pixels = new float[3 * plane];
        for (int y = 0; y < SIZE; y++)
            for (int x = 0; x < SIZE; x++) {
                int rgb = image.getRGB(x, y), i = y * SIZE + x;
                pixels[i] = (rgb >> 16) & 255;
                pixels[plane + i] = (rgb >> 8) & 255;
                pixels[2 * plane + i] = rgb & 255;
            }
        // This query reconciles missed catalog events before matching names.
        var available = machines.handle(new GetRecognizableMachinesQuery(true));
        var names = new HashMap<String, MachineId>();
        available.forEach(m -> names.put(normalize(m.getName()), m.getId()));
        try (var input =
                        OnnxTensor.createTensor(
                                environment,
                                FloatBuffer.wrap(pixels),
                                new long[] {1, 3, SIZE, SIZE});
                var output = session.run(Map.of("image", input))) {
            var probabilities =
                    ((float[][]) output.get("probabilities").orElseThrow().getValue())[0];
            var predictions = new ArrayList<Prediction>();
            for (int i = 0; i < probabilities.length; i++) {
                var id = names.get(normalize(labels.get(i)));
                float score = probabilities[i];
                if (id != null && Float.isFinite(score) && score >= 0 && score <= 1)
                    predictions.add(
                            new Prediction(id, new ConfidenceScore(BigDecimal.valueOf(score))));
            }
            return predictions.stream()
                    .sorted(
                            Comparator.comparing((Prediction p) -> p.confidence().value())
                                    .reversed())
                    .limit(3)
                    .toList();
        } catch (OrtException ex) {
            throw new RecognitionServiceUnavailableException();
        }
    }

    private BufferedImage decode(byte[] photo) {
        try (var stream = ImageIO.createImageInputStream(new ByteArrayInputStream(photo))) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) return null;
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > 40_000_000)
                    throw new IllegalArgumentException("Image dimensions are too large");
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            return null;
        }
    }

    @Override
    public boolean isReadable(byte[] photo) {
        return photo != null && decode(photo) != null;
    }

    public synchronized int activeModelVersion() {
        return version;
    }

    public static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private void closeSession() {
        if (session != null)
            try {
                session.close();
            } catch (OrtException ignored) {
            } finally {
                session = null;
            }
    }

    @PreDestroy
    public synchronized void close() {
        closeSession();
    }
}
