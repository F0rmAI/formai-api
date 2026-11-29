package com.formai.api.catalog;

import com.formai.api.catalog.domain.model.aggregates.Machine;
import com.formai.api.catalog.domain.model.commands.PublishMachineCommand;
import com.formai.api.catalog.domain.model.commands.RegisterMachineCommand;
import com.formai.api.catalog.domain.model.valueobjects.CommonMistake;
import com.formai.api.catalog.domain.model.valueobjects.GuideAnimation;
import com.formai.api.catalog.domain.model.valueobjects.KeyStep;
import com.formai.api.catalog.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.domain.model.valueobjects.MachineName;
import com.formai.api.catalog.domain.model.valueobjects.MuscleGroup;
import com.formai.api.catalog.domain.model.valueobjects.ReferencePhoto;

import java.util.List;
import java.util.UUID;

/**
 * CatalogTestData verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
public final class CatalogTestData {
    public static final String ADMIN_ID = "11111111-1111-1111-1111-111111111111";
    public static final MachineId MACHINE_ID =
            new MachineId(UUID.fromString("22222222-2222-2222-2222-222222222222"));

    public static RegisterMachineCommand registerCommand() {
        return new RegisterMachineCommand(
                new MachineName("Prensa de pierna 45°"),
                new MuscleGroup("Cuádriceps"),
                java.util.stream.IntStream.range(0, 8)
                        .mapToObj(i -> new ReferencePhoto("photo" + i + ".jpg"))
                        .toList(),
                new GuideAnimation("animation.mp4", 30),
                List.of(new KeyStep("Ajusta el asiento", true)),
                List.of(new CommonMistake("Bloquear las rodillas")));
    }

    public static Machine machine() {
        var machine = Machine.register(registerCommand());
        machine.setId(MACHINE_ID);
        return machine;
    }

    public static Machine published() {
        var machine = machine();
        machine.publish(new PublishMachineCommand(MACHINE_ID, ADMIN_ID));
        return machine;
    }
}
