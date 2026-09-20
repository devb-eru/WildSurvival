package com.lsc.corp.wsplugin.growth;

/** Day 1~10 wild-enemy activity EXP source budget from EVENT-DATA-001 §6. */
public final class NaturalEnemyRewardPolicy {
    private static final int[] EARLY_WILD_EXP = {0, 16, 20, 20, 28, 53, 44, 40, 0, 12, 40};
    private static final int[] EARLY_WILD_LOOT_ROLLS = {0, 2, 2, 2, 2, 3, 3, 3, 0, 1, 3};

    private NaturalEnemyRewardPolicy() { }

    public static int budget(int day, int laterDayActivityBudget) {
        return day >= 1 && day < EARLY_WILD_EXP.length
                ? EARLY_WILD_EXP[day] : Math.max(0, laterDayActivityBudget);
    }

    public static int grant(int baseExp, int priorSameTemplateKills,
                            int alreadyGrantedThisDay, int dayBudget) {
        if (baseExp <= 0 || dayBudget <= alreadyGrantedThisDay) return 0;
        double repeatMultiplier = priorSameTemplateKills < 10 ? 1.0
                : priorSameTemplateKills < 20 ? 0.5 : 0.1;
        int attenuated = (int) Math.floor(baseExp * repeatMultiplier);
        return Math.max(0, Math.min(attenuated, dayBudget - alreadyGrantedThisDay));
    }

    public static int lootRollBudget(int day) {
        return day >= 1 && day < EARLY_WILD_LOOT_ROLLS.length
                ? EARLY_WILD_LOOT_ROLLS[day] : Integer.MAX_VALUE;
    }
}
