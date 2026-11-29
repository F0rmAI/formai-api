package com.formai.api.recognition.domain.model.commands;

import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.MachinePhoto;

/**
 * RecognizeMachineCommand for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record RecognizeMachineCommand(ClientId clientId, MachinePhoto photo) {}
