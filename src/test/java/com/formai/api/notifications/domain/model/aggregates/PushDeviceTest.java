package com.formai.api.notifications.domain.model.aggregates;

import com.formai.api.notifications.domain.exceptions.InvalidPushTokenException;
import com.formai.api.notifications.domain.model.commands.RegisterPushDeviceCommand;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static com.formai.api.notifications.NotificationsTestData.HOLDER_ID;
import static com.formai.api.notifications.NotificationsTestData.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PushDeviceTest {

    @ParameterizedTest
    @ValueSource(strings = {"ExponentPushToken[abc123XYZ]", "ExpoPushToken[xyz-789_A]"})
    void shouldRegisterAnExpoPushToken(String token) {
        var device = PushDevice.register(new RegisterPushDeviceCommand(HOLDER_ID, token), NOW);

        assertThat(device.getId()).isNotNull();
        assertThat(device.getToken()).isEqualTo(token);
        assertThat(device.belongsTo(HOLDER_ID)).isTrue();
        assertThat(device.getRegisteredAt()).isEqualTo(NOW);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "abc", "ExponentPushToken[]", "ExponentPushToken[a b]", "fcm:token"})
    void shouldRejectATokenThatIsNotAnExpoPushToken(String token) {
        assertThatThrownBy(() -> PushDevice.register(new RegisterPushDeviceCommand(HOLDER_ID, token), NOW))
                .isInstanceOf(InvalidPushTokenException.class);
    }

    @Test
    void shouldMoveToAnotherAccount() {
        var device = PushDevice.register(new RegisterPushDeviceCommand(HOLDER_ID, "ExponentPushToken[abc123XYZ]"), NOW);

        device.moveTo("other", NOW.plusSeconds(60));

        assertThat(device.belongsTo("other")).isTrue();
        assertThat(device.getRegisteredAt()).isEqualTo(NOW.plusSeconds(60));
    }
}
