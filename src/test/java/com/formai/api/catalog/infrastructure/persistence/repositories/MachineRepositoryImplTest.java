package com.formai.api.catalog.infrastructure.persistence.repositories;

import static com.formai.api.catalog.CatalogTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.domain.model.valueobjects.MachineName;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;
import com.formai.api.catalog.infrastructure.persistence.entities.MachineJpaEntity;
import com.formai.api.catalog.infrastructure.persistence.transform.MachineJpaMapper;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * MachineRepositoryImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class MachineRepositoryImplTest {
    @Mock MachineJpaRepository jpaRepository;
    @Mock MachineJpaMapper mapper;
    @InjectMocks MachineRepositoryImpl repository;

    @Test
    void mapsSaveThroughJpa() {
        var domain = machine();
        var entity = new MachineJpaEntity();
        var saved = new MachineJpaEntity();
        when(mapper.toEntity(domain)).thenReturn(entity);
        when(jpaRepository.save(entity)).thenReturn(saved);
        when(mapper.toDomain(saved)).thenReturn(domain);
        assertThat(repository.save(domain)).isSameAs(domain);
    }

    @Test
    void mapsExisting() {
        var domain = machine();
        var entity = new MachineJpaEntity();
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
    void filtersStatus() {
        var entity = new MachineJpaEntity();
        var domain = machine();
        when(jpaRepository.findAllByStatusOrderByNameAsc("PUBLISHED")).thenReturn(List.of(entity));
        when(mapper.toDomain(entity)).thenReturn(domain);
        assertThat(repository.findAllByStatus(Optional.of(MachineStatus.PUBLISHED)))
                .containsExactly(domain);
    }

    @Test
    void checksNameIgnoringCase() {
        when(jpaRepository.existsByNameIgnoreCase("Prensa")).thenReturn(true);
        assertThat(repository.existsByName(new MachineName("Prensa"))).isTrue();
    }

    @Test
    void mapperKeepsDraftAndRetirementMetadata() {
        var mapper =
                Mappers.getMapper(
                        com.formai.api.catalog.infrastructure.persistence.transform.MachineJpaMapper
                                .class);
        var machine = com.formai.api.catalog.CatalogTestData.machine();
        machine.attachGuideDraft(
                new com.formai.api.catalog.domain.model.entities.GuideDraft(
                        List.of("Paso"), List.of("Error"), Instant.now()));
        var entity = mapper.toEntity(machine);
        Assertions.assertThat(mapper.toDomain(entity))
                .usingRecursiveComparison()
                .isEqualTo(machine);
        machine.discardDraft();
        Assertions.assertThat(mapper.toEntity(machine).getDraftSteps()).isEmpty();
        machine.publish(
                new com.formai.api.catalog.domain.model.commands.PublishMachineCommand(
                        machine.getId(), "admin"));
        machine.retire();
        Assertions.assertThat(mapper.toDomain(mapper.toEntity(machine)))
                .usingRecursiveComparison()
                .isEqualTo(machine);
    }
}
