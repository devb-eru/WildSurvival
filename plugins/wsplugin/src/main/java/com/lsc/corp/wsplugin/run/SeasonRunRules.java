package com.lsc.corp.wsplugin.run;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

record SeasonRunRules(int minimumPlayers, int maximumPlayers, int partyWipeGraceMillis) {
    static final String RESOURCE_PATH = "season/standard-run-rules.json";
    private static final Set<String> REQUIRED_KEYS = Set.of(
            "minimumPlayers", "maximumPlayers", "partyWipeGraceMillis");

    SeasonRunRules {
        if (minimumPlayers != 1 || maximumPlayers != 4 || partyWipeGraceMillis != 1500) {
            throw new IllegalArgumentException("Season 1 requires 1–4 players and a 1500 ms party wipe grace period");
        }
    }

    static SeasonRunRules load(InputStream source) {
        if (source == null) throw new IllegalStateException("Missing " + RESOURCE_PATH);
        try (var reader = new InputStreamReader(source, StandardCharsets.UTF_8)) {
            JsonObject rules = JsonParser.parseReader(reader).getAsJsonObject();
            if (!rules.keySet().equals(REQUIRED_KEYS)) {
                throw new IllegalArgumentException("Unexpected Season 1 rules fields");
            }
            return new SeasonRunRules(readInteger(rules, "minimumPlayers"),
                    readInteger(rules, "maximumPlayers"), readInteger(rules, "partyWipeGraceMillis"));
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Cannot load " + RESOURCE_PATH, exception);
        }
    }

    private static int readInteger(JsonObject rules, String key) {
        var value = rules.getAsJsonPrimitive(key);
        if (!value.isNumber()) throw new IllegalArgumentException("Expected integer: " + key);
        return value.getAsBigDecimal().intValueExact();
    }

    void validateRoster(List<UUID> members) {
        if (members.size() < minimumPlayers || members.size() > maximumPlayers) {
            throw new IllegalArgumentException("Season 1 run requires " + minimumPlayers + " to "
                    + maximumPlayers + " players");
        }
        if (new HashSet<>(members).size() != members.size()) {
            throw new IllegalArgumentException("Season 1 run requires distinct registered players");
        }
    }
}
