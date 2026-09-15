package com.lsc.corp.wsplugin.combat;

/** Keeps vanilla mobs attackable without turning them into registered Season 1 enemies. */
public final class NaturalMobCombatPolicy {
    public static final double CUSTOM_HP_PER_VANILLA_HP = 5.0;

    private NaturalMobCombatPolicy() { }

    public static boolean allowNativePlayerHit(boolean naturalMob, boolean combatStance,
                                               boolean managedWeapon, boolean skillPermit) {
        return naturalMob && (skillPermit || !combatStance && !managedWeapon);
    }

    public static double vanillaDamage(double customDamage) {
        if (!Double.isFinite(customDamage) || customDamage <= 0.0) return 0.0;
        return customDamage / CUSTOM_HP_PER_VANILLA_HP;
    }
}
