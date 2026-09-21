package com.lsc.corp.wsplugin.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BossRewardPolicyTest {
    @Test
    void dayTenExperienceIsSplitWithoutChangingTheAuthoritativeTotal() {
        BossRewardPolicy.Split split = BossRewardPolicy.experience(10);
        assertEquals(300, split.defeatExperience());
        assertEquals(84, split.dayCompletionExperience());
        assertEquals(384, split.total());
    }
}
