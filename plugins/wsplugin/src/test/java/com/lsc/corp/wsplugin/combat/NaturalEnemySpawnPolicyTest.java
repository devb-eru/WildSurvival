package com.lsc.corp.wsplugin.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.lsc.corp.wsplugin.content.ProductionBundleValidator;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class NaturalEnemySpawnPolicyTest {
    private static ProductionContentCatalog content;

    @BeforeAll
    static void loadContent() throws Exception {
        content = new ProductionBundleValidator().validateDirectory(
                Path.of("src/main/resources/content/ws-content-r2")).catalog();
    }

    private NaturalEnemySpawnPolicy.Decision decide(int day, int sequence, boolean activity, int count) {
        return NaturalEnemySpawnPolicy.decide(true, true, true, true,
                activity, day, sequence, count, content.enemiesById());
    }

    @Test
    void eligibleHostileUsesRegisteredDayTemplate() {
        assertEquals("EN-D1-01", decide(1, 0, true, 0).templateId());
        assertEquals("EN-D1-01", decide(1, 1, true, 0).templateId());
        assertEquals("EN-D1-01", decide(2, 0, true, 0).templateId());
        assertEquals("EN-D2-01", decide(2, 1, true, 0).templateId());
        assertEquals(NaturalEnemySpawnPolicy.Action.CANCEL,
                decide(8, 0, true, 0).action());
    }

    @Test
    void earlyProfilesMatchEventDataWildEnemyRowsWithoutEliteLeakage() {
        assertEquals(List.of("EN-D1-01", "EN-D1-01"), NaturalEnemySpawnPolicy.profile(1));
        assertEquals(List.of("EN-D1-01", "EN-D2-01"), NaturalEnemySpawnPolicy.profile(3));
        assertEquals(List.of("EN-D1-01", "EN-D5-01", "EN-D4-01"),
                NaturalEnemySpawnPolicy.profile(5));
        assertEquals(List.of("EN-D2-01", "EN-D2-01", "EN-D6-01"),
                NaturalEnemySpawnPolicy.profile(6));
        assertEquals(List.of(), NaturalEnemySpawnPolicy.profile(8));
        assertEquals(List.of("EN-D2-01"), NaturalEnemySpawnPolicy.profile(9));
        assertEquals(List.of("EN-D1-01", "EN-D2-01", "EN-D4-01"),
                NaturalEnemySpawnPolicy.profile(10));
    }

    @Test
    void pressureCapAndUnmappedTypeCannotSlipIntoActivity() {
        assertEquals(NaturalEnemySpawnPolicy.Action.CANCEL,
                decide(1, 0, false, 0).action());
        assertEquals(NaturalEnemySpawnPolicy.Action.CANCEL,
                decide(1, 0, true, NaturalEnemySpawnPolicy.MAX_NEARBY_NATURAL_ENEMIES).action());
    }

    @Test
    void nonNaturalPassiveAndUnrelatedWorldAreUntouched() {
        assertEquals(NaturalEnemySpawnPolicy.Action.IGNORE,
                NaturalEnemySpawnPolicy.decide(true, true, true, false,
                        true, 1, 0, 0, content.enemiesById()).action());
        assertEquals(NaturalEnemySpawnPolicy.Action.IGNORE,
                NaturalEnemySpawnPolicy.decide(true, false, true, true,
                        true, 1, 0, 0, content.enemiesById()).action());
        assertEquals(NaturalEnemySpawnPolicy.Action.IGNORE,
                NaturalEnemySpawnPolicy.decide(true, true, false, true,
                        true, 1, 0, 0, content.enemiesById()).action());
    }
}
