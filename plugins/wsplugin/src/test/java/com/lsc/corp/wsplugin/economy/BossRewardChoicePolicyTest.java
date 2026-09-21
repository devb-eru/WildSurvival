package com.lsc.corp.wsplugin.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BossRewardChoicePolicyTest {
    @Test
    void drawIsStableAndUnique() {
        List<String> first = BossRewardChoicePolicy.draw(List.of("D", "A", "C", "B", "A"), 17L, 3);
        List<String> second = BossRewardChoicePolicy.draw(List.of("B", "C", "D", "A"), 17L, 3);
        assertEquals(first, second);
        assertEquals(3, first.stream().distinct().count());
    }

    @Test
    void lowerChoiceIndexBreaksVoteTie() {
        assertEquals(0, BossRewardChoicePolicy.winner(Map.of("p1", 1, "p2", 0), 3));
        assertEquals(2, BossRewardChoicePolicy.winner(Map.of("p1", 2, "p2", 2, "bad", 9), 3));
    }
}
