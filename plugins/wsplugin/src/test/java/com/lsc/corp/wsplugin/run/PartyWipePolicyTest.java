package com.lsc.corp.wsplugin.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PartyWipePolicyTest {
    @Test
    void startsGraceOnlyOnceAndWaitsForAllDurableDeathRecords() {
        RunSnapshot run = season("DOWNED_GRACE", "DOWNED", "BEING_REVIVED");
        arm(run, 1000);
        arm(run, 2000);
        assertEquals(2500, run.partyWipeDeadlineEpochMs);
        assertFalse(PartyWipePolicy.shouldSettleDowned(run, 2499));
        assertTrue(PartyWipePolicy.shouldSettleDowned(run, 2500));

        run.players.get("member-0").lifeState = "DEAD_PENDING";
        run.players.get("member-1").lifeState = "DEAD";
        run.players.get("member-2").lifeState = "DEAD";
        assertFalse(PartyWipePolicy.shouldFail(run));
        run.players.get("member-0").lifeState = "DEAD";
        assertTrue(PartyWipePolicy.shouldFail(run));
        run.state = "FAILED";
        assertFalse(PartyWipePolicy.shouldFail(run));
    }

    @Test
    void registeredSurvivorWithoutAnOnlineHandleClearsGraceAndUnregisteredDoesNot() {
        RunSnapshot run = season("DOWNED_GRACE", "DOWNED");
        arm(run, 1000);
        RunSnapshot.PlayerState outsideRoster = new RunSnapshot.PlayerState();
        run.players.put("visitor", outsideRoster);
        assertFalse(PartyWipePolicy.hasRegisteredAlive(run));
        run.players.get("member-1").lifeState = "ACTIVE";
        assertTrue(PartyWipePolicy.hasRegisteredAlive(run));
        assertFalse(PartyWipePolicy.shouldSettleDowned(run, 2500));
        arm(run, 2300);
        assertEquals(0, run.partyWipeDeadlineEpochMs);
        run.players.get("member-1").lifeState = "DEAD_PENDING";
        arm(run, 4000);
        assertEquals(5500, run.partyWipeDeadlineEpochMs);
    }

    @Test
    void savedSuspensionResumesSoloWithRemainingTimeAndOfflineInventory(@TempDir Path directory) throws Exception {
        RunSnapshot run = season("DOWNED_GRACE");
        RunSnapshot.DownedInventoryState inventory = new RunSnapshot.DownedInventoryState();
        inventory.world = "world";
        inventory.itemPayloads.add("payload");
        run.players.get("member-0").downedInventory = inventory;
        run.pendingOfflineDeathInventories.add("previous-offline-owner");
        arm(run, 1000);
        assertTrue(PartyWipePolicy.suspend(run, 2200));
        assertEquals(300L, run.partyWipePausedRemainingMillis);
        RunRepository repository = RunRepository.season1(directory);
        repository.save(run);

        RunSnapshot restored = repository.load().orElseThrow();
        assertTrue(PartyWipePolicy.resume(restored, 9000));
        assertNull(restored.partyWipePausedRemainingMillis);
        assertEquals(9300, restored.partyWipeDeadlineEpochMs);
        assertFalse(PartyWipePolicy.shouldSettleDowned(restored, 9299));
        assertTrue(PartyWipePolicy.shouldSettleDowned(restored, 9300));
        assertEquals("payload", restored.players.get("member-0").downedInventory.itemPayloads.getFirst());
        assertTrue(restored.pendingOfflineDeathInventories.contains("previous-offline-owner"));
    }

    @Test
    void ignoresTestRunsAndCanFailWithoutGraceAfterTheLastCompleteDeath() {
        RunSnapshot run = season("DEAD");
        assertTrue(PartyWipePolicy.shouldFail(run));
        run.runType = "TEST";
        assertFalse(PartyWipePolicy.shouldFail(run));
        assertEquals(0, PartyWipePolicy.deadline(run, 1000, 1500));
    }

    private static void arm(RunSnapshot run, long now) {
        run.partyWipeDeadlineEpochMs = PartyWipePolicy.deadline(run, now, 1500);
    }

    private static RunSnapshot season(String... lifeStates) {
        RunSnapshot run = new RunSnapshot();
        run.runId = "s1-test";
        run.contentRevision = "ws-content-r2.1";
        run.state = "RUNNING";
        for (int index = 0; index < lifeStates.length; index++) {
            RunSnapshot.PlayerState member = new RunSnapshot.PlayerState();
            member.uuid = "member-" + index;
            member.lifeState = lifeStates[index];
            run.registeredPlayers.add(member.uuid);
            run.players.put(member.uuid, member);
        }
        return run;
    }
}
