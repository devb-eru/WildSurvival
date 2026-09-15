package com.lsc.corp.wsplugin.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lsc.corp.wsplugin.run.RunRepository;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class RejoinProtectionPolicyTest {
    @TempDir Path tempDirectory;

    @Test
    void onlyActiveMembersGetFiveSecondsAndCannotRefreshByRelogging() {
        assertTrue(RejoinProtectionPolicy.canActivate("ACTIVE", 0L, 1_000_000L));
        assertTrue(RejoinProtectionPolicy.active(1_005_000L, 1_004_999L));
        assertFalse(RejoinProtectionPolicy.active(1_005_000L, 1_005_000L));
        assertFalse(RejoinProtectionPolicy.canActivate("ACTIVE", 1_000_000L, 1_010_000L));
        assertTrue(RejoinProtectionPolicy.canActivate("ACTIVE", 1_000_000L, 1_060_000L));
    }

    @Test
    void downedOrDeadPlayersCannotEscapeTheirLifeStateWithReconnectProtection() {
        assertFalse(RejoinProtectionPolicy.canActivate("DOWNED", 0L, 1_000_000L));
        assertFalse(RejoinProtectionPolicy.canActivate("DOWNED_GRACE", 0L, 1_000_000L));
        assertFalse(RejoinProtectionPolicy.canActivate("DEAD", 0L, 1_000_000L));
    }

    @Test
    void activationAndCooldownRemainDurableAcrossSeasonRestart() throws Exception {
        RunSnapshot run = new RunSnapshot();
        run.runId = "s1-rejoin-protection-test";
        run.contentRevision = "ws-content-r2";
        run.state = "RUNNING";
        RunSnapshot.PlayerState state = new RunSnapshot.PlayerState();
        state.uuid = "test-player";
        state.lifeState = "ACTIVE";
        state.lastRejoinProtectionAtEpochMs = 1_000_000L;
        state.rejoinProtectionUntilEpochMs = 1_005_000L;
        run.players.put(state.uuid, state);
        RunRepository.season1(tempDirectory).save(run);

        RunSnapshot.PlayerState restored = RunRepository.season1(tempDirectory).load().orElseThrow()
                .players.get("test-player");
        assertTrue(RejoinProtectionPolicy.active(restored.rejoinProtectionUntilEpochMs, 1_004_000L));
        assertFalse(RejoinProtectionPolicy.canActivate(restored.lifeState,
                restored.lastRejoinProtectionAtEpochMs, 1_010_000L));
    }
}
