package com.formai.api.catalog.interfaces.rest;

import com.formai.api.catalog.application.internal.outboundservices.media.MediaStorageService;
import com.formai.api.catalog.domain.exceptions.MachineNotFoundException;
import com.formai.api.catalog.domain.model.commands.PublishMachineCommand;
import com.formai.api.catalog.domain.model.commands.RetireMachineCommand;
import com.formai.api.catalog.domain.model.queries.GetMachineByIdQuery;
import com.formai.api.catalog.domain.model.queries.GetMachinesQuery;
import com.formai.api.catalog.domain.model.queries.GetPublishedUsageGuideQuery;
import com.formai.api.catalog.domain.model.valueobjects.GuideAnimation;
import com.formai.api.catalog.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;
import com.formai.api.catalog.domain.model.valueobjects.ReferencePhoto;
import com.formai.api.catalog.domain.services.MachineCommandService;
import com.formai.api.catalog.domain.services.MachineQueryService;
import com.formai.api.catalog.interfaces.rest.resources.MachineResource;
import com.formai.api.catalog.interfaces.rest.resources.RegisterMachineResource;
import com.formai.api.catalog.interfaces.rest.resources.UpdateUsageGuideResource;
import com.formai.api.catalog.interfaces.rest.resources.UsageGuideResource;
import com.formai.api.catalog.interfaces.rest.transform.MachineAssembler;
import com.formai.api.shared.interfaces.rest.ApiTags;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * MachinesController for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@RestController
@RequestMapping("/api/v1/machines")
@Tag(name = ApiTags.MACHINE_CATALOG, description = ApiTags.MACHINE_CATALOG_DESCRIPTION)
public class MachinesController {
    private final MachineCommandService commands;
    private final MachineQueryService queries;
    private final MachineAssembler assembler;
    private final MediaStorageService media;
    private final com.formai.api.catalog.domain.services.GuideViewCommandService views;
    private final com.formai.api.catalog.interfaces.rest.transform.GuideViewAssembler viewAssembler;

    public MachinesController(
            MachineCommandService commands,
            MachineQueryService queries,
            MachineAssembler assembler,
            MediaStorageService media,
            com.formai.api.catalog.domain.services.GuideViewCommandService views,
            com.formai.api.catalog.interfaces.rest.transform.GuideViewAssembler viewAssembler) {
        this.commands = commands;
        this.queries = queries;
        this.assembler = assembler;
        this.media = media;
        this.views = views;
        this.viewAssembler = viewAssembler;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MachineResource> register(
            @Valid @RequestPart("machine") RegisterMachineResource resource,
            @RequestPart(value = "referencePhotos", required = false)
                    List<MultipartFile> referencePhotos,
            @RequestPart(value = "referencePhotos[]", required = false)
                    List<MultipartFile> bracketedPhotos,
            @RequestPart("animation") MultipartFile animation)
            throws IOException {
        var allPhotos = new ArrayList<MultipartFile>();
        if (referencePhotos != null) allPhotos.addAll(referencePhotos);
        if (bracketedPhotos != null) allPhotos.addAll(bracketedPhotos);
        referencePhotos = allPhotos;
        if (referencePhotos.isEmpty() || referencePhotos.size() > 50)
            throw new IllegalArgumentException("Between 1 and 50 reference photos are required");
        if (!"video/mp4".equals(animation.getContentType())
                || referencePhotos.stream().anyMatch(p -> !"image/jpeg".equals(p.getContentType())))
            throw new IllegalArgumentException(
                    "Reference photos must be JPEG and the animation MP4");
        var stored = new ArrayList<String>();
        try {
            var photos = new ArrayList<ReferencePhoto>();
            for (var photo : referencePhotos) {
                var reference = media.store(photo.getBytes(), photo.getContentType());
                stored.add(reference);
                photos.add(new ReferencePhoto(reference));
            }
            var reference = media.store(animation.getBytes(), animation.getContentType());
            stored.add(reference);
            var machine =
                    commands.handle(
                                    assembler.toCommand(
                                            resource,
                                            photos,
                                            new GuideAnimation(
                                                    reference, resource.animationSeconds())))
                            .orElseThrow(MachineNotFoundException::new);
            return ResponseEntity.status(HttpStatus.CREATED).body(assembler.toResource(machine));
        } catch (RuntimeException | IOException ex) {
            for (var reference : stored)
                try {
                    media.delete(reference);
                } catch (RuntimeException cleanupFailure) {
                    ex.addSuppressed(cleanupFailure);
                }
            throw ex;
        }
    }

    @PostMapping("/{id}/guide-drafts")
    public ResponseEntity<com.formai.api.catalog.interfaces.rest.resources.GuideDraftResource>
            generateDraft(@PathVariable UUID id) {
        var machine =
                commands.handle(
                                new com.formai.api.catalog.domain.model.commands
                                        .GenerateGuideDraftCommand(new MachineId(id)))
                        .orElseThrow(MachineNotFoundException::new);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assembler.toResource(machine.getDraft()));
    }

    @DeleteMapping("/{id}/guide-drafts")
    public ResponseEntity<Void> discardDraft(@PathVariable UUID id) {
        commands.handle(
                new com.formai.api.catalog.domain.model.commands.DiscardGuideDraftCommand(
                        new MachineId(id)));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/guide-views")
    public ResponseEntity<com.formai.api.catalog.interfaces.rest.resources.GuideViewResource>
            recordView(@PathVariable UUID id, Authentication authentication) {
        var view =
                views.handle(
                                new com.formai.api.catalog.domain.model.commands
                                        .RecordGuideViewCommand(
                                        new MachineId(id),
                                        new com.formai.api.catalog.domain.model.valueobjects
                                                .ClientId(
                                                UUID.fromString(authentication.getName()))))
                        .orElseThrow(MachineNotFoundException::new);
        return ResponseEntity.status(HttpStatus.CREATED).body(viewAssembler.toResource(view));
    }

    @GetMapping
    public List<MachineResource> getAll(@RequestParam(required = false) String status) {
        Optional<MachineStatus> filter =
                status == null || status.isBlank()
                        ? Optional.empty()
                        : Optional.of(MachineStatus.valueOf(status.toUpperCase(Locale.ROOT)));
        return queries.handle(new GetMachinesQuery(filter)).stream()
                .map(assembler::toResource)
                .toList();
    }

    @GetMapping("/{id}")
    public MachineResource getById(@PathVariable UUID id) {
        return assembler.toResource(
                queries.handle(new GetMachineByIdQuery(new MachineId(id)))
                        .orElseThrow(MachineNotFoundException::new));
    }

    @PutMapping("/{id}/usage-guide")
    public MachineResource updateGuide(
            @PathVariable UUID id, @Valid @RequestBody UpdateUsageGuideResource resource) {
        return assembler.toResource(
                commands.handle(assembler.toCommand(id, resource))
                        .orElseThrow(MachineNotFoundException::new));
    }

    @GetMapping("/{id}/usage-guide")
    public UsageGuideResource getPublishedGuide(@PathVariable UUID id) {
        return assembler.toResource(
                id,
                queries.handle(new GetPublishedUsageGuideQuery(new MachineId(id)))
                        .orElseThrow(MachineNotFoundException::new));
    }

    @PostMapping("/{id}/publications")
    public ResponseEntity<MachineResource> publish(
            @PathVariable UUID id, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        assembler.toResource(
                                commands.handle(
                                                new PublishMachineCommand(
                                                        new MachineId(id),
                                                        authentication.getName()))
                                        .orElseThrow(MachineNotFoundException::new)));
    }

    @PostMapping("/{id}/retirements")
    public ResponseEntity<MachineResource> retire(@PathVariable UUID id) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        assembler.toResource(
                                commands.handle(new RetireMachineCommand(new MachineId(id)))
                                        .orElseThrow(MachineNotFoundException::new)));
    }
}
