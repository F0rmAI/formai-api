package com.formai.api.recognition.application.internal.outboundservices.acl;

import com.formai.api.clients.interfaces.acl.ClientsContextFacade;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;

import org.springframework.stereotype.Service;

import java.util.List;

@Service("recognitionExternalClientsService")
public class ExternalClientsService {
    private final ClientsContextFacade facade;

    public ExternalClientsService(ClientsContextFacade facade) {
        this.facade = facade;
    }

    public List<ClientId> fetchClientIdsOfTrainer(String holderId) {
        return facade.fetchClientIdsOfTrainer(holderId).stream().map(ClientId::new).toList();
    }
}
