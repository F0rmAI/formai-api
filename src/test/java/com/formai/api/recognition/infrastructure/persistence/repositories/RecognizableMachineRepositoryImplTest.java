package com.formai.api.recognition.infrastructure.persistence.repositories;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.infrastructure.persistence.entities.RecognizableMachineJpaEntity;
import com.formai.api.recognition.infrastructure.persistence.transform.RecognizableMachineJpaMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * RecognizableMachineRepositoryImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognizableMachineRepositoryImplTest {
    @Mock RecognizableMachineJpaRepository jpaRepository;
    @Mock RecognizableMachineJpaMapper mapper;
    @InjectMocks RecognizableMachineRepositoryImpl repository;

    @Test
    void mapsSaveThroughJpa() {
        var domain = machine();
        var entity = new RecognizableMachineJpaEntity();
        var saved = new RecognizableMachineJpaEntity();
        when(mapper.toEntity(domain)).thenReturn(entity);
        when(jpaRepository.save(entity)).thenReturn(saved);
        when(mapper.toDomain(saved)).thenReturn(domain);
        assertThat(repository.save(domain)).isSameAs(domain);
    }

    @Test
    void mapsExisting() {
        var domain = machine();
        var entity = new RecognizableMachineJpaEntity();
        when(jpaRepository.findById(domain.getId().value())).thenReturn(Optional.of(entity));
        when(mapper.toDomain(entity)).thenReturn(domain);
        assertThat(repository.findById(domain.getId())).containsSame(domain);
    }

    @Test
    void missingRemainsEmpty() {
        var domain = machine();
        assertThat(repository.findById(domain.getId())).isEmpty();
        verifyNoInteractions(mapper);
    }

    @Test
    void listsAvailable() {
        var entity = new RecognizableMachineJpaEntity();
        when(jpaRepository.findAllByAvailableTrueOrderByNameAsc()).thenReturn(List.of(entity));
        when(mapper.toDomain(entity)).thenReturn(machine());
        assertThat(repository.findAllAvailable()).hasSize(1);
    }

    @Test
    void findsHistoricalIds() {
        var entity = new RecognizableMachineJpaEntity();
        when(jpaRepository.findAllById(List.of(MACHINE_ID.value()))).thenReturn(List.of(entity));
        when(mapper.toDomain(entity)).thenReturn(machine());
        assertThat(repository.findAllByIds(List.of(MACHINE_ID))).hasSize(1);
    }
}
