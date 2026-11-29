package com.formai.api.recognition.infrastructure.persistence.transform;

import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.entities.ModelVersion;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionModelId;
import com.formai.api.recognition.infrastructure.persistence.entities.ModelVersionEmbeddable;
import com.formai.api.recognition.infrastructure.persistence.entities.RecognitionModelJpaEntity;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * RecognitionModelJpaMapper for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RecognitionModelJpaMapper {

    RecognitionModelJpaEntity toEntity(RecognitionModel domain);

    RecognitionModel toDomain(RecognitionModelJpaEntity entity);

    default UUID map(RecognitionModelId value) {
        return value == null ? null : value.value();
    }

    default RecognitionModelId mapRecognitionModelId(UUID value) {
        return value == null ? null : new RecognitionModelId(value);
    }

    default BigDecimal map(ConfidenceThreshold value) {
        return value == null ? null : value.value();
    }

    default ConfidenceThreshold mapConfidenceThreshold(BigDecimal value) {
        return value == null ? null : new ConfidenceThreshold(value);
    }

    @Mapping(target = "topOneAccuracy", source = "metrics.topOneAccuracy")
    @Mapping(target = "topThreeAccuracy", source = "metrics.topThreeAccuracy")
    ModelVersionEmbeddable map(ModelVersion version);

    @Mapping(
            target = "metrics",
            expression =
                    "java(new AccuracyMetrics(version.getTopOneAccuracy(),"
                            + " version.getTopThreeAccuracy()))")
    ModelVersion map(ModelVersionEmbeddable version);
}
