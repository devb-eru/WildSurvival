package com.lsc.corp.wsplugin.finale;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

record FinalConfirmationRules(int confirmationSeconds, int disconnectGraceSeconds, int checkpointSeconds,
                              int interactionSeconds) {
    static final FinalConfirmationRules S1 = load();
    static final int TICKS_PER_SECOND = 20;

    FinalConfirmationRules {
        if (confirmationSeconds <= 0 || disconnectGraceSeconds <= 0 || checkpointSeconds <= 0
                || interactionSeconds <= 0 || interactionSeconds > confirmationSeconds) {
            throw new IllegalArgumentException("Invalid Season 1 Final confirmation rules");
        }
    }

    int confirmationTicks() {
        return confirmationSeconds * TICKS_PER_SECOND;
    }

    int disconnectGraceTicks() {
        return disconnectGraceSeconds * TICKS_PER_SECOND;
    }

    int checkpointTicks() {
        return checkpointSeconds * TICKS_PER_SECOND;
    }

    int interactionTicks() {
        return interactionSeconds * TICKS_PER_SECOND;
    }

    private static FinalConfirmationRules load() {
        var source = Objects.requireNonNull(FinalConfirmationRules.class.getResourceAsStream(
                "/season/final-confirmation.json"), "Season 1 Final confirmation data");
        try (var reader = new InputStreamReader(source, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, FinalConfirmationRules.class);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
