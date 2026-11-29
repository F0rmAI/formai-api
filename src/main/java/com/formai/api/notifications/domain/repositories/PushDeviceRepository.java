package com.formai.api.notifications.domain.repositories;

import com.formai.api.notifications.domain.model.aggregates.PushDevice;

import java.util.List;
import java.util.Optional;

public interface PushDeviceRepository {

    PushDevice save(PushDevice device);

    Optional<PushDevice> findByToken(String token);

    List<PushDevice> findAllByHolderId(String holderId);

    void delete(PushDevice device);
}
