package net.ofatech.sciencecore.infrastructure.platforms.hytale.player;

import static org.assertj.core.api.Assertions.assertThat;

import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class RadiationDamageTest {

    @Test
    void hytaleReadsOurDamageAsOneThatSparesArmourAndIsNotStoppedByIt() throws Exception {
        DamageCause cause;
        try (var file = getClass().getResourceAsStream("/Server/Entity/Damage/" + HytaleBodies.DAMAGE + ".json")) {
            assertThat(file).isNotNull();
            var data = new AssetExtraInfo.Data(DamageCause.class, HytaleBodies.DAMAGE, null);
            cause = DamageCause.CODEC.decodeJsonAsset(
                    RawJsonReader.fromJsonString(new String(file.readAllBytes(), StandardCharsets.UTF_8)),
                    new AssetExtraInfo<>(data));
        }

        assertThat(cause.isDurabilityLoss()).isFalse();
        assertThat(cause.isStaminaLoss()).isFalse();
        assertThat(cause.doesBypassResistances()).isTrue();
        assertThat(cause.getDeathMessageKey()).isEqualTo(HytaleBodies.DEATH);
    }
}
