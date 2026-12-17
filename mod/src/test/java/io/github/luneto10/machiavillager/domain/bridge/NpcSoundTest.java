package io.github.luneto10.machiavillager.domain.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.luneto10.machiavillager.domain.time.Cooldown;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class NpcSoundTest {

    @Test
    void wireNames_roundTrip_andUnknownIsRefused() {
        for (NpcSound sound : NpcSound.values()) {
            assertEquals(Optional.of(sound), NpcSound.fromWire(sound.wire()));
        }
        assertEquals("villager_celebrate", NpcSound.VILLAGER_CELEBRATE.wire());
        assertEquals("bell", NpcSound.BELL.wire());
        assertTrue(NpcSound.fromWire("explosion").isEmpty());
        assertTrue(NpcSound.fromWire(null).isEmpty());
    }

    @Test
    void oneSoundEveryTenSeconds_blocksTheWaitAndAllowsTheNextOne() {
        Cooldown cooldown = new Cooldown(NpcSound.COOLDOWN_TICKS);

        assertTrue(cooldown.tryUse(1_000));
        assertFalse(cooldown.tryUse(1_000 + NpcSound.COOLDOWN_TICKS - 1));
        assertTrue(cooldown.tryUse(1_000 + NpcSound.COOLDOWN_TICKS));
    }
}
