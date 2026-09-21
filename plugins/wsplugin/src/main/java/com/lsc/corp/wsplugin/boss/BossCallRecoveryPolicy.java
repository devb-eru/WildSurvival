package com.lsc.corp.wsplugin.boss;

public final class BossCallRecoveryPolicy {
    private BossCallRecoveryPolicy() {
    }

    public static Action action(String state) {
        if (state == null || state.isBlank()) return Action.ADMIN_RECOVERY_REQUIRED;
        return switch (state) {
            case "COMMITTED", "ROLLED_BACK" -> Action.COMPLETE;
            case "MANIFESTED" -> Action.WAIT_FOR_PLAYER_RETRY;
            case "RESERVED", "SPAWNED" -> Action.RESUME_SPAWN;
            default -> Action.ADMIN_RECOVERY_REQUIRED;
        };
    }

    public enum Action {
        COMPLETE,
        WAIT_FOR_PLAYER_RETRY,
        RESUME_SPAWN,
        ADMIN_RECOVERY_REQUIRED
    }
}
