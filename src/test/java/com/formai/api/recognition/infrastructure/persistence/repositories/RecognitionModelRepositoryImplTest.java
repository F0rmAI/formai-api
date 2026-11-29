package com.formai.api.recognition.infrastructure.persistence.repositories;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.infrastructure.persistence.entities.RecognitionModelJpaEntity;
import com.formai.api.recognition.infrastructure.persistence.transform.RecognitionModelJpaMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * RecognitionModelRepositoryImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionModelRepositoryImplTest {
    @Mock RecognitionModelJpaRepository jpaRepository;
    @Mock RecognitionModelJpaMapper mapper;
    @InjectMocks RecognitionModelRepositoryImpl repository;

    @Test
    void mapsSaveThroughJpa() {
        var domain = model();
        var entity = new RecognitionModelJpaEntity();
        var saved = new RecognitionModelJpaEntity();
        when(mapper.toEntity(domain)).thenReturn(entity);
        when(jpaRepository.save(entity)).thenReturn(saved);
        when(mapper.toDomain(saved)).thenReturn(domain);
        assertThat(repository.save(domain)).isSameAs(domain);
    }

    @Test
    void mapsExisting() {
        var domain = model();
        var entity = new RecognitionModelJpaEntity();
        when(jpaRepository.findById(domain.getId().value())).thenReturn(Optional.of(entity));
        when(mapper.toDomain(entity)).thenReturn(domain);
        assertThat(repository.findById(domain.getId())).containsSame(domain);
    }

    @Test
    void missingRemainsEmpty() {
        var domain = model();
        assertThat(repository.findById(domain.getId())).isEmpty();
        verifyNoInteractions(mapper);
    }

    @Test
    void mapsLockedModelForAdministration() {
        var domain = model();
        var entity = new RecognitionModelJpaEntity();
        when(jpaRepository.findForUpdate(domain.getId().value())).thenReturn(Optional.of(entity));
        when(mapper.toDomain(entity)).thenReturn(domain);
        assertThat(repository.findForUpdate(domain.getId())).containsSame(domain);
    }
}
