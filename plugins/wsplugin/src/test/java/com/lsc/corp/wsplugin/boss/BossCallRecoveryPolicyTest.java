package com.lsc.corp.wsplugin.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BossCallRecoveryPolicyTest {
    @Test
    void mapsEveryDurableCheckpointToOneRecoveryAction() {
        assertEquals(BossCallRecoveryPolicy.Action.COMPLETE,
                BossCallRecoveryPolicy.action("COMMITTED"));
        assertEquals(BossCallRecoveryPolicy.Action.COMPLETE,
                BossCallRecoveryPolicy.action("ROLLED_BACK"));
        assertEquals(BossCallRecoveryPolicy.Action.WAIT_FOR_PLAYER_RETRY,
                BossCallRecoveryPolicy.action("MANIFESTED"));
        assertEquals(BossCallRecoveryPolicy.Action.RESUME_SPAWN,
                BossCallRecoveryPolicy.action("RESERVED"));
        assertEquals(BossCallRecoveryPolicy.Action.RESUME_SPAWN,
                BossCallRecoveryPolicy.action("SPAWNED"));
        assertEquals(BossCallRecoveryPolicy.Action.ADMIN_RECOVERY_REQUIRED,
                BossCallRecoveryPolicy.action("VALIDATED"));
        assertEquals(BossCallRecoveryPolicy.Action.ADMIN_RECOVERY_REQUIRED,
                BossCallRecoveryPolicy.action(null));
    }
}
