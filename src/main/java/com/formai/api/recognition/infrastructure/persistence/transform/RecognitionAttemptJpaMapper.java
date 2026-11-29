package com.formai.api.recognition.infrastructure.persistence.transform;

import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.entities.RecognitionFeedback;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceScore;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.model.valueobjects.Prediction;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionAttemptId;
import com.formai.api.recognition.infrastructure.persistence.entities.PredictionEmbeddable;
import com.formai.api.recognition.infrastructure.persistence.entities.RecognitionAttemptJpaEntity;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Mapper(
        componentModel = "spring",
        imports = {RecognitionFeedback.class, Optional.class},
        unmappedTargetPolicy = ReportingPolicy.ERROR)
/**
 * RecognitionAttemptJpaMapper for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognitionAttemptJpaMapper {
    @Mapping(target = "photoReference", source = "photo.mediaReference")
    @Mapping(target = "photoReuseAuthorized", source = "photo.reuseAuthorized")
    @Mapping(
            target = "feedbackCorrect",
            expression =
                    "java(domain.getFeedback() == null ? null : domain.getFeedback().wasCorrect())")
    @Mapping(
            target = "correctedMachineId",
            expression =
                    "java(domain.getFeedback() == null ? null :"
                        + " domain.getFeedback().correctedMachineId().map(MachineId::value).orElse(null))")
    @Mapping(
            target = "feedbackAt",
            expression =
                    "java(domain.getFeedback() == null ? null : domain.getFeedback().givenAt())")
    RecognitionAttemptJpaEntity toEntity(RecognitionAttempt domain);

    @Mapping(
            target = "photo",
            expression =
                    "java(entity.getPhotoReference() == null ? null : new"
                            + " MachinePhoto(entity.getPhotoReference(),"
                            + " entity.getPhotoReuseAuthorized()))")
    @Mapping(
            target = "feedback",
            expression =
                    "java(entity.getFeedbackCorrect() == null ? null : new"
                        + " RecognitionFeedback(entity.getFeedbackCorrect(),"
                        + " Optional.ofNullable(entity.getCorrectedMachineId()).map(MachineId::new),"
                        + " entity.getFeedbackAt()))")
    RecognitionAttempt toDomain(RecognitionAttemptJpaEntity entity);

    default UUID map(RecognitionAttemptId value) {
        return value == null ? null : value.value();
    }

    default RecognitionAttemptId mapRecognitionAttemptId(UUID value) {
        return value == null ? null : new RecognitionAttemptId(value);
    }

    default UUID map(MachineId value) {
        return value == null ? null : value.value();
    }

    default MachineId mapMachineId(UUID value) {
        return value == null ? null : new MachineId(value);
    }

    default UUID map(ClientId value) {
        return value == null ? null : value.value();
    }

    default ClientId mapClientId(UUID value) {
        return value == null ? null : new ClientId(value);
    }

    default BigDecimal map(ConfidenceScore value) {
        return value == null ? null : value.value();
    }

    default ConfidenceScore mapConfidenceScore(BigDecimal value) {
        return value == null ? null : new ConfidenceScore(value);
    }

    PredictionEmbeddable map(Prediction prediction);

    Prediction map(PredictionEmbeddable prediction);
}
