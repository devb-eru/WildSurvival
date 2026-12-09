package com.lsc.corp.wsplugin.finale;

import com.google.gson.Gson;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinalConfirmationPolicyTest {
    @Test
    void onlineMemberConfirmationCannotSkipAnOfflineRegisteredSlot() {
        RunSnapshot run = open("alive", "away");
        assertTrue(FinalConfirmationPolicy.recordSelf(run, "alive"));
        assertFalse(FinalConfirmationPolicy.recordSelf(run, "guest"));
        run.finalObjective.state = "RESOLVING";
        assertFalse(FinalCompletionPolicy.candidate(run));
        assertThrows(IllegalStateException.class, () -> FinalCompletionPolicy.commit(run, "success", 5L));
        run.finalObjective.state = "ACTIVE_STAGE_3";

        for (int i = 0; i < 1_799; i++) advance(run, "alive");
        assertEquals("PENDING", slot(run, "away").status);
        assertEquals(900, slot(run, "away").confirmationTicksRemaining);
        assertFalse(FinalCompletionPolicy.candidate(run));
        advance(run, "alive");
        assertEquals("DISCONNECT_EXCLUDED", slot(run, "away").status);
        assertTrue(FinalCompletionPolicy.candidate(run));
        FinalCompletionPolicy.commit(run, "success", 99L);
        assertTrue(FinalCompletionPolicy.committed(run));
    }

    @Test
    void pausesBothClocksWithoutOnlineSurvivorsAndRetainsRemainingTimeAcrossSave() {
        RunSnapshot run = open("online", "target");
        assertEquals(900, slot(run, "target").confirmationTicksRemaining);
        assertEquals(1_800, slot(run, "target").disconnectTicksRemaining);
        advance(run, "online", "target");
        advance(run, "online");
        advance(run);
        run.players.get("target").lifeState = "DOWNED";
        advance(run, "target");
        var gson = new Gson();
        run = gson.fromJson(gson.toJson(run), RunSnapshot.class);
        assertEquals(899, slot(run, "target").confirmationTicksRemaining);
        assertEquals(1_799, slot(run, "target").disconnectTicksRemaining);
        advance(run, "online", "target");
        advance(run, "online");
        assertEquals(898, slot(run, "target").confirmationTicksRemaining);
        assertEquals(1_798, slot(run, "target").disconnectTicksRemaining);
    }

    @Test
    void timeoutReturnsTo120SecondsAndPreservesConfirmedSlotsAndPastProgress() {
        RunSnapshot run = open("confirmed", "times-out");
        run.finalObjective.stage1WaveIndex = 3;
        assertTrue(FinalConfirmationPolicy.recordSelf(run, "confirmed"));
        for (int i = 0; i < 900; i++) advance(run, "confirmed", "times-out");
        assertEquals(0, slot(run, "times-out").confirmationTicksRemaining);
        assertFalse(FinalConfirmationPolicy.recordSelf(run, "times-out"));
        advance(run, "confirmed", "times-out");
        assertEquals(2_400.0, run.finalObjective.purificationTicks);
        assertEquals(120, run.finalObjective.purificationCheckpointSeconds);
        assertEquals("ACTIVE_STAGE_3", run.finalObjective.state);
        assertFalse(run.finalObjective.confirmationWindowOpen);
        assertTrue(run.finalObjective.coreSubdued);
        assertEquals(3, run.finalObjective.stage1WaveIndex);
        assertEquals(Set.of("confirmed"), run.finalObjective.confirmationUuids);

        run.finalObjective.purificationTicks = FinalConfirmationPolicy.PURIFICATION_TARGET_TICKS;
        assertTrue(FinalConfirmationPolicy.open(run, 2L));
        assertEquals(2, run.finalObjective.confirmationRound);
        assertEquals("SELF_CONFIRMED", slot(run, "confirmed").status);
        assertEquals(900, slot(run, "times-out").confirmationTicksRemaining);
        assertTrue(FinalConfirmationPolicy.recordSelf(run, "times-out"));
        advance(run, "confirmed", "times-out");
        assertTrue(FinalCompletionPolicy.candidate(run));
    }

    @Test
    void actualRescueOnTheDeadlineTickRecordsTheTargetAndTheRescuer() {
        RunSnapshot run = open("rescuer", "downed", "dead");
        run.players.get("downed").lifeState = "DOWNED";
        run.players.get("dead").lifeState = "DEAD";
        assertTrue(FinalConfirmationPolicy.recordSelf(run, "rescuer"));
        slot(run, "downed").confirmationTicksRemaining = 1;
        advance(run, "rescuer", "downed");
        assertEquals(0, slot(run, "downed").confirmationTicksRemaining);
        assertFalse(FinalConfirmationPolicy.recordRescue(run, "downed", List.of("guest", "dead")));
        assertTrue(FinalConfirmationPolicy.recordRescue(run, "downed", List.of("rescuer")));
        run.players.get("downed").lifeState = "ACTIVE";
        advance(run, "rescuer", "downed");
        assertTrue(FinalCompletionPolicy.candidate(run));
        assertEquals("RESCUE_CONFIRMED", slot(run, "downed").status);
        assertEquals("rescuer", slot(run, "downed").confirmedByUuid);
        assertEquals("DEAD_EXCLUDED", slot(run, "dead").status);
    }

    @Test
    void durableResolvedRosterCanNeitherOmitASeatNorReplayTheLegacyConfirmationSet() {
        RunSnapshot run = open("solo");
        run.finalObjective.confirmationUuids.add("solo");
        assertFalse(FinalCompletionPolicy.candidate(run));
        slot(run, "solo").confirmationTicksRemaining = 1;
        assertTrue(FinalConfirmationPolicy.recordSelf(run, "solo"));
        advance(run, "solo");
        assertTrue(FinalCompletionPolicy.candidate(run));
        run.finalObjective.confirmationSlots.remove("solo");
        assertFalse(FinalCompletionPolicy.candidate(run));

        RunSnapshot old = prepared("solo");
        old.finalObjective.confirmationUuids.add("solo");
        old.finalObjective.state = "RESOLVING";
        assertFalse(FinalCompletionPolicy.candidate(old));
        assertFalse(FinalCompletionPolicy.oldCompletionNeedsRepair(old));
        old.finalObjective.state = "COMPLETED";
        old.finalObjective.completionCommitted = true;
        old.finalObjective.resolvedAtEpochMs = 2L;
        assertTrue(FinalCompletionPolicy.oldCompletionNeedsRepair(old));
        FinalCompletionPolicy.commit(old, "legacy success", 5L);
        assertEquals(2L, old.finalObjective.resolvedAtEpochMs);
        assertTrue(FinalCompletionPolicy.committed(old));
    }

    private static RunSnapshot.FinalConfirmationSlot slot(RunSnapshot run, String id) {
        return run.finalObjective.confirmationSlots.get(id);
    }

    private static void advance(RunSnapshot run, String... ids) {
        FinalConfirmationPolicy.advance(run, Set.of(ids)).apply(run);
    }

    private static RunSnapshot open(String... ids) {
        RunSnapshot run = prepared(ids);
        assertTrue(FinalConfirmationPolicy.open(run, 1L));
        return run;
    }

    private static RunSnapshot prepared(String... ids) {
        RunSnapshot run = new RunSnapshot();
        run.runId = "run";
        run.state = "RUNNING";
        run.day = 50;
        run.discoveryIds.add("C30");
        run.committedKeys.add("world:FIRST_SIGNAL_SENT");
        run.finalObjective.state = "ACTIVE_STAGE_3";
        run.finalObjective.coreSubdued = true;
        run.finalObjective.purificationTicks = FinalConfirmationPolicy.PURIFICATION_TARGET_TICKS;
        for (String id : ids) {
            run.registeredPlayers.add(id);
            var member = new RunSnapshot.PlayerState();
            member.uuid = id;
            member.lifeState = "ACTIVE";
            run.players.put(id, member);
        }
        return run;
    }
}
