package com.lsc.corp.wsplugin.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class NaturalMobCombatPolicyTest {
    @Test void slotZeroAndManagedInventoryWeaponsCannotUseNativeMelee() {
        assertFalse(NaturalMobCombatPolicy.allowNativePlayerHit(true, true, true, false));
        assertFalse(NaturalMobCombatPolicy.allowNativePlayerHit(true, false, true, false));
        assertFalse(NaturalMobCombatPolicy.allowNativePlayerHit(false, false, false, false));
        assertTrue(NaturalMobCombatPolicy.allowNativePlayerHit(true, false, false, false));
        assertTrue(NaturalMobCombatPolicy.allowNativePlayerHit(true, true, true, true));
    }

    @Test void skillDamageHasFiniteVanillaHealthConversion() {
        assertEquals(20.0, NaturalMobCombatPolicy.vanillaDamage(100.0));
        assertEquals(0.0, NaturalMobCombatPolicy.vanillaDamage(Double.NaN));
        assertEquals(0.0, NaturalMobCombatPolicy.vanillaDamage(-5.0));
    }
}
