package com.formai.api.planning.application.internal.outboundservices.acl;

import com.formai.api.planning.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.interfaces.acl.CatalogContextFacade;
import org.springframework.stereotype.Service;
@Service("planningExternalCatalogService")
/**
 * ExternalCatalogService for the planning context.
 *
 * @author Gonzalo Quedena
 */
public class ExternalCatalogService {
    private final CatalogContextFacade facade;
    public ExternalCatalogService(CatalogContextFacade facade) { this.facade = facade; }
    public boolean isMachinePublished(MachineId machineId) { return facade.isMachinePublished(machineId.value()); }
}
