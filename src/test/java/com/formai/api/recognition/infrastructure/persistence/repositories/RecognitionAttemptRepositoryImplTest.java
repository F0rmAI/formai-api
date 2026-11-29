package com.formai.api.recognition.infrastructure.persistence.repositories;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.infrastructure.persistence.entities.RecognitionAttemptJpaEntity;
import com.formai.api.recognition.infrastructure.persistence.transform.RecognitionAttemptJpaMapper;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * RecognitionAttemptRepositoryImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionAttemptRepositoryImplTest {
    @Mock RecognitionAttemptJpaRepository jpaRepository;
    @Mock RecognitionAttemptJpaMapper mapper;
    @InjectMocks RecognitionAttemptRepositoryImpl repository;

    @Test
    void mapsSaveThroughJpa() {
        var domain = attempt();
        var entity = new RecognitionAttemptJpaEntity();
        var saved = new RecognitionAttemptJpaEntity();
        when(mapper.toEntity(domain)).thenReturn(entity);
        when(jpaRepository.save(entity)).thenReturn(saved);
        when(mapper.toDomain(saved)).thenReturn(domain);
        assertThat(repository.save(domain)).isSameAs(domain);
    }

    @Test
    void mapsExisting() {
        var domain = attempt();
        var entity = new RecognitionAttemptJpaEntity();
        when(jpaRepository.findByIdAndClientId(domain.getId().value(), CLIENT_ID.value()))
                .thenReturn(Optional.of(entity));
        when(mapper.toDomain(entity)).thenReturn(domain);
        assertThat(repository.findByIdAndClientId(domain.getId(), CLIENT_ID)).containsSame(domain);
    }

    @Test
    void missingRemainsEmpty() {
        var domain = attempt();
        assertThat(repository.findByIdAndClientId(domain.getId(), CLIENT_ID)).isEmpty();
        verifyNoInteractions(mapper);
    }

    @Test
    void talliesPassInclusiveUtcPeriodAndClientScope() {
        var period =
                new com.formai.api.recognition.domain.model.valueobjects.ReportPeriod(
                        LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        repository.tallyByMachine(
                List.of(com.formai.api.recognition.RecognitionTestData.CLIENT_ID), period);
        verify(jpaRepository)
                .tallyForClients(
                        List.of(com.formai.api.recognition.RecognitionTestData.CLIENT_ID.value()),
                        Instant.parse("2026-10-01T00:00:00Z"),
                        Instant.parse("2026-11-01T00:00:00Z"));
    }

    @Test
    void emptyClientListDoesNotQueryAllAttempts() {
        var period =
                new com.formai.api.recognition.domain.model.valueobjects.ReportPeriod(
                        LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        Assertions.assertThat(repository.tallyByMachine(List.of(), period)).isEmpty();
        verifyNoInteractions(jpaRepository);
    }
}
