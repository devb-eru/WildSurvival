package com.lsc.corp.wsplugin.run;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SeasonRunRulesTest {
    private static final String RULES = """
            {"minimumPlayers": 1, "maximumPlayers": 4, "partyWipeGraceMillis": 1500}
            """;

    @Test
    void shippedRulesValidateFreshSoloAndOneTeamOfUpToFour() {
        SeasonRunRules rules = SeasonRunRules.load(getClass().getClassLoader().getResourceAsStream(
                SeasonRunRules.RESOURCE_PATH));
        assertEquals(1500, rules.partyWipeGraceMillis());
        List<UUID> players = IntStream.range(0, 5).mapToObj(value -> new UUID(0, value)).toList();
        for (int size = 1; size <= 4; size++) {
            List<UUID> roster = players.subList(0, size);
            assertDoesNotThrow(() -> rules.validateRoster(roster));
        }
        assertThrows(IllegalArgumentException.class, () -> rules.validateRoster(List.of()));
        assertThrows(IllegalArgumentException.class, () -> rules.validateRoster(players));
        assertThrows(IllegalArgumentException.class, () -> rules.validateRoster(List.of(players.getFirst(), players.getFirst())));
    }

    @Test
    void failsStartupOnMissingOrInvalidSeasonRules() {
        assertThrows(IllegalStateException.class, () -> SeasonRunRules.load(null));
        assertThrows(IllegalStateException.class, () -> load(RULES.replace("1500", "1500.9")));
        assertThrows(IllegalStateException.class, () -> load(RULES.replace("1500", "2000")));
        assertThrows(IllegalStateException.class, () -> load(RULES.replace("\"minimumPlayers\": 1", "\"minimumPlayers\": 2")));
    }

    private static SeasonRunRules load(String value) {
        return SeasonRunRules.load(new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8)));
    }
}
