package com.lsc.corp.wsplugin.growth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class NaturalEnemyRewardPolicyTest {
    @Test
    void earlyWildEnemyBudgetsMatchEventData() {
        assertEquals(List.of(16, 20, 20, 28, 53, 44, 40, 0, 12, 40),
                IntStream.rangeClosed(1, 10).map(day -> NaturalEnemyRewardPolicy.budget(day, 999))
                        .boxed().toList());
        assertEquals(List.of(2, 2, 2, 2, 3, 3, 3, 0, 1, 3),
                IntStream.rangeClosed(1, 10).map(NaturalEnemyRewardPolicy::lootRollBudget)
                        .boxed().toList());
    }

    @Test
    void repeatAttenuationAndDayCapDoNotPermitFarming() {
        assertEquals(8, NaturalEnemyRewardPolicy.grant(8, 0, 0, 16));
        assertEquals(4, NaturalEnemyRewardPolicy.grant(8, 10, 0, 16));
        assertEquals(0, NaturalEnemyRewardPolicy.grant(8, 20, 0, 16));
        assertEquals(2, NaturalEnemyRewardPolicy.grant(8, 0, 14, 16));
        assertEquals(0, NaturalEnemyRewardPolicy.grant(8, 0, 16, 16));
        assertEquals(0, NaturalEnemyRewardPolicy.grant(8, 0, 0, 0));
    }
}
