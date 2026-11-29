package com.formai.api.recognition.infrastructure.persistence.repositories;

import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionAttemptId;
import com.formai.api.recognition.domain.repositories.RecognitionAttemptRepository;
import com.formai.api.recognition.infrastructure.persistence.transform.RecognitionAttemptJpaMapper;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * RecognitionAttemptRepositoryImpl for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Repository
@Transactional(readOnly = true)
public class RecognitionAttemptRepositoryImpl implements RecognitionAttemptRepository {
    private final RecognitionAttemptJpaRepository jpaRepository;
    private final RecognitionAttemptJpaMapper mapper;

    public RecognitionAttemptRepositoryImpl(
            RecognitionAttemptJpaRepository jpaRepository, RecognitionAttemptJpaMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    public List<com.formai.api.recognition.domain.model.readmodels.RecognitionTally> tallyByMachine(
            List<ClientId> clients,
            com.formai.api.recognition.domain.model.valueobjects.ReportPeriod period) {
        if (clients.isEmpty()) return List.of();
        return tallies(
                jpaRepository.tallyForClients(
                        clients.stream().map(ClientId::value).toList(),
                        period.start(),
                        period.endExclusive()));
    }

    public List<com.formai.api.recognition.domain.model.readmodels.RecognitionTally>
            tallyAllByMachine(
                    com.formai.api.recognition.domain.model.valueobjects.ReportPeriod period) {
        return tallies(jpaRepository.tallyAll(period.start(), period.endExclusive()));
    }

    private List<com.formai.api.recognition.domain.model.readmodels.RecognitionTally> tallies(
            List<RecognitionTallyProjection> rows) {
        return rows.stream()
                .map(
                        r ->
                                new com.formai.api.recognition.domain.model.readmodels
                                        .RecognitionTally(
                                        new com.formai.api.recognition.domain.model.valueobjects
                                                .MachineId(r.getMachineId()),
                                        Math.toIntExact(r.getRecognitions()),
                                        Math.toIntExact(r.getConfirmedHits()),
                                        Math.toIntExact(r.getCorrections())))
                .toList();
    }

    @Transactional
    public RecognitionAttempt save(RecognitionAttempt aggregate) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(aggregate)));
    }

    public Optional<RecognitionAttempt> findByIdAndClientId(
            RecognitionAttemptId id, ClientId clientId) {
        return jpaRepository
                .findByIdAndClientId(id.value(), clientId.value())
                .map(mapper::toDomain);
    }
}
