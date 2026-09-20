package com.lsc.corp.wsplugin.combat;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import java.util.List;
import java.util.Map;

/** Admission of vanilla natural hostile spawns into the registered WS enemy catalog. */
public final class NaturalEnemySpawnPolicy {
    public static final int MAX_NEARBY_NATURAL_ENEMIES = 6;

    private NaturalEnemySpawnPolicy() { }

    public enum Action { IGNORE, CANCEL, CONVERT }
    public record Decision(Action action, String templateId) { }

    public static Decision decide(boolean seasonRunning, boolean nearActiveMember,
                                  boolean naturalReason, boolean hostile, boolean activityPhase,
                                  int day, int spawnSequence, int nearbyConverted,
                                  Map<String, ProductionContentCatalog.EnemyEntry> enemies) {
        if (!seasonRunning || !nearActiveMember || !naturalReason || !hostile) {
            return new Decision(Action.IGNORE, null);
        }
        if (!activityPhase || nearbyConverted >= MAX_NEARBY_NATURAL_ENEMIES) {
            return new Decision(Action.CANCEL, null);
        }
        List<String> profile = profile(day);
        if (profile.isEmpty()) return new Decision(Action.CANCEL, null);
        String id = profile.get(Math.floorMod(spawnSequence, profile.size()));
        ProductionContentCatalog.EnemyEntry enemy = enemies.get(id);
        if (enemy == null || enemy.firstDay() > day || enemy.elite() || !enemy.rewardsPlayers()) {
            throw new IllegalArgumentException("Invalid natural enemy profile Day " + day + ": " + id);
        }
        return new Decision(Action.CONVERT, id);
    }

    /** EVENT-DATA-001 §6 wild-enemy target profiles; elite rows are separate objectives. */
    static List<String> profile(int day) {
        String c = "EN-D1-01", r = "EN-D2-01", b = "EN-D4-01", t = "EN-D5-01";
        String d = "EN-D6-01", g = "EN-D7-01";
        return switch (day) {
            case 1 -> List.of(c, c);
            case 2, 3 -> List.of(c, r);
            case 4 -> List.of(c, b);
            case 5 -> List.of(c, t, b);
            case 6 -> List.of(r, r, d);
            case 7 -> List.of(c, r, g);
            case 8 -> List.of();
            case 9 -> List.of(r);
            case 10 -> List.of(c, r, b);
            default -> List.of();
        };
    }
}
