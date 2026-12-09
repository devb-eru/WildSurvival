package com.lsc.corp.wsplugin.world;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Set;

record MockRescueRules(String eventId, int firstDay, int lastDay, String prerequisite, String discovery,
                       int carryTicks, double interactionRadius, double extractionRadius, int carryDistance) {
    static final MockRescueRules S1 = load();

    MockRescueRules {
        if (eventId.isBlank() || prerequisite.isBlank() || discovery.isBlank() || firstDay < 1 || lastDay < firstDay
                || carryTicks <= 0 || interactionRadius <= 0 || extractionRadius <= 0 || carryDistance < 3) {
            throw new IllegalArgumentException("Invalid mock rescue discovery rules");
        }
    }

    int earliestDay(String id, int publishedDay) {
        return discovery.equals(id) ? firstDay : publishedDay;
    }

    boolean available(RunSnapshot run) {
        return "RUNNING".equals(run.state) && run.day >= firstDay && run.day <= lastDay
                && run.discoveryIds.contains(prerequisite) && !run.discoveryIds.contains(discovery)
                && !run.defeatedBossIds.contains("BOSS-D20") && (run.boss == null
                || !"BOSS-D20".equals(run.boss.bossId) || !Set.of("ACTIVE", "SPAWNING").contains(run.boss.state));
    }

    private static MockRescueRules load() {
        var source = Objects.requireNonNull(MockRescueRules.class.getResourceAsStream("/season/mock-rescue-discovery.json"));
        try (var reader = new InputStreamReader(source, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, MockRescueRules.class);
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot load mock rescue rules", failure);
        }
    }
}
