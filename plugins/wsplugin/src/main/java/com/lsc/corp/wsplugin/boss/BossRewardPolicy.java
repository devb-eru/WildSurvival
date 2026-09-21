package com.lsc.corp.wsplugin.boss;

public final class BossRewardPolicy {
    private BossRewardPolicy() {
    }

    public static Split experience(int day) {
        return day == 10 ? new Split(300, 84) : new Split(0, 0);
    }

    public record Split(int defeatExperience, int dayCompletionExperience) {
        public int total() {
            return defeatExperience + dayCompletionExperience;
        }
    }
}
