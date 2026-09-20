package com.lsc.corp.wsplugin.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class EnemyVariantPolicyTest {
    @Test
    void selectionsAreStableAndDayNineAlternatesDayEight() {
        String first = EnemyVariantPolicy.resolve("SILVER_LOCKED_L3", 42L, "day5", 3, "");
        assertEquals(first, EnemyVariantPolicy.resolve("SILVER_LOCKED_L3", 42L, "day5", 3, ""));
        String day8 = EnemyVariantPolicy.resolve("MUTATION_POOL_D8", 42L, "day8", 4, "");
        String day9 = EnemyVariantPolicy.resolve("MUTATION_ALTERNATE_D9", 42L, "day9", 2, day8);
        assertNotEquals(day8, day9);
    }

    @Test
    void silverAdaptersRespectDocumentedCaps() {
        assertEquals(6, EnemyVariantPolicy.telegraphTicks(6, "EAUG-S-02"));
        assertEquals(10, EnemyVariantPolicy.telegraphTicks(11, "EAUG-S-02"));
        assertEquals(112.0, EnemyVariantPolicy.guardImpact(100.0, "EAUG-S-04"), 0.0001);
    }

    @Test
    void carapaceStartsAfterThirdSameAxisAndBreaksOnOtherAxis() {
        long now = 1_000L;
        EnemyVariantPolicy.CarapaceState state = null;
        var one = EnemyVariantPolicy.carapace(state, "PHYSICAL", now);
        var two = EnemyVariantPolicy.carapace(one.next(), "PHYSICAL", now + 1);
        var three = EnemyVariantPolicy.carapace(two.next(), "PHYSICAL", now + 2);
        assertEquals(1.0, three.damageMultiplier());
        var four = EnemyVariantPolicy.carapace(three.next(), "PHYSICAL", now + 3);
        assertEquals(0.8, four.damageMultiplier());
        var changed = EnemyVariantPolicy.carapace(four.next(), "ARCANE", now + 4);
        assertEquals(1.0, changed.damageMultiplier());
        assertEquals("", changed.next().resistedAxis());
    }
}
