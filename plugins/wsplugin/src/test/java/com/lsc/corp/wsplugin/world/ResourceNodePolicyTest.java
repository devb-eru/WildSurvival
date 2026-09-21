package com.lsc.corp.wsplugin.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ResourceNodePolicyTest {
    @Test
    void parsesCapacityWithoutConfusingCrystalNames() {
        assertEquals(Map.of("WSR-COPPER", 4, "WSR-REDSTONE", 2),
                ResourceNodePolicy.capacity("구리 4, 회로 2"));
        assertEquals(Map.of("WSR-AMETHYST", 1, "WSR-MAGIC_CRYSTAL", 1, "WSR-REDSTONE", 1),
                ResourceNodePolicy.capacity("자수정 1, 결정 1, 회로 1"));
    }

    @Test
    void parsesInteractionAndExpirationCounts() {
        assertEquals(5, ResourceNodePolicy.interactions("5개 채집점, 마지막 2점은 소음"));
        assertEquals(8 * 60_000L, ResourceNodePolicy.expirationMillis("8분"));
    }
}
