package com.formai.api.recognition.application.internal.outboundservices.acl;

import com.formai.api.catalog.interfaces.acl.CatalogContextFacade;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.shared.contracts.catalog.PublishedMachine;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * ExternalCatalogService for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Service("recognitionExternalCatalogService")
public class ExternalCatalogService {
    private final CatalogContextFacade facade;

    public ExternalCatalogService(CatalogContextFacade facade) {
        this.facade = facade;
    }

    public List<com.formai.api.recognition.domain.model.readmodels.GuideViewTally>
            fetchGuideViewCounts(
                    List<MachineId> machines,
                    List<com.formai.api.recognition.domain.model.valueobjects.ClientId> clients,
                    com.formai.api.recognition.domain.model.valueobjects.ReportPeriod period) {
        return facade
                .fetchGuideViewCounts(
                        new com.formai.api.shared.contracts.catalog.GuideViewCountRequest(
                                machines.stream().map(MachineId::value).toList(),
                                clients.stream()
                                        .map(
                                                com.formai.api.recognition.domain.model.valueobjects
                                                                .ClientId
                                                        ::value)
                                        .toList(),
                                period.from(),
                                period.to()))
                .stream()
                .map(
                        v ->
                                new com.formai.api.recognition.domain.model.readmodels
                                        .GuideViewTally(new MachineId(v.machineId()), v.views()))
                .toList();
    }

    public boolean isMachinePublished(MachineId machineId) {
        return facade.isMachinePublished(machineId.value());
    }

    public List<PublishedMachine> fetchPublishedMachines() {
        return facade.fetchPublishedMachines();
    }
}
