package com.formai.api.catalog.interfaces.acl;

import com.formai.api.shared.contracts.catalog.PublishedMachine;

import java.util.List;
import java.util.UUID;

/**
 * CatalogContextFacade for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public interface CatalogContextFacade {
    List<com.formai.api.shared.contracts.catalog.GuideViewCountSummary> fetchGuideViewCounts(
            com.formai.api.shared.contracts.catalog.GuideViewCountRequest request);

    boolean isMachinePublished(UUID machineId);

    List<PublishedMachine> fetchPublishedMachines();
}
