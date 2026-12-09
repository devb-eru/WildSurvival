package com.lsc.corp.wsplugin.finale;

import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.Set;

public final class FinalCompletionPolicy {
    public static final String RUN_COMMIT = "F50-TX-05";
    public static final String PRESENTATION = "F50-TX-06";
    public static final Set<String> STORY_SCENES = Set.of("ST5-FINAL-COMPLETE", "ST5-EPILOGUE-FIRST-EMBER");

    private FinalCompletionPolicy() { }

    public static boolean candidate(RunSnapshot run) {
        return hasPurifiedCore(run) && "RUNNING".equals(run.state)
                && FinalConfirmationPolicy.hasResolvedRequirements(run);
    }

    private static boolean hasPurifiedCore(RunSnapshot run) {
        return run.day >= FinalProgressionRules.S1.finalDay()
                && run.finalObjective.coreSubdued
                && run.finalObjective.purificationTicks >= FinalConfirmationPolicy.PURIFICATION_TARGET_TICKS;
    }

    public static boolean committed(RunSnapshot run) {
        return "COMPLETED".equals(run.state) && "COMPLETED".equals(run.finalObjective.state)
                && run.finalObjective.result != null
                && run.finalObjective.completedTransactionSteps.contains(RUN_COMMIT);
    }

    public static boolean oldCompletionNeedsRepair(RunSnapshot run) {
        return ("RUNNING".equals(run.state) || "ENDED".equals(run.state))
                && "COMPLETED".equals(run.finalObjective.state)
                && run.finalObjective.completionCommitted
                && run.finalObjective.result == null && run.finalObjective.confirmationRound == 0
                && hasPurifiedCore(run) && !run.finalObjective.confirmationUuids.isEmpty();
    }

    /** Applies TX-05 to a detached run candidate. No world, UI or Story effects occur here. */
    public static void commit(RunSnapshot run, String reason, long now) {
        if ((!candidate(run) && !oldCompletionNeedsRepair(run)) || !run.discoveryIds.contains("C30")
                || !run.committedKeys.contains("world:FIRST_SIGNAL_SENT")) {
            throw new IllegalStateException("Final completion preconditions changed");
        }
        RunSnapshot.FinalResultState result = new RunSnapshot.FinalResultState();
        result.completionId = "final-completion:" + run.runId;
        result.completedDay = run.day;
        run.players.forEach((id, member) -> result.memberLifeStates.put(id, member.lifeState));
        result.defeatedBossIds.addAll(run.defeatedBossIds);
        result.reconstructionPartIds.addAll(run.reconstructionPartIds);
        result.partyAugmentIds.addAll(run.partyAugmentIds);
        result.responseHeaders.addAll(FinalProgressionRules.S1.responseHeaders());
        run.finalObjective.result = result;
        run.finalObjective.completedTransactionSteps.add(RUN_COMMIT);
        run.finalObjective.completedTransactionSteps.remove(PRESENTATION);
        if (run.finalObjective.resolvedAtEpochMs == 0L) run.finalObjective.resolvedAtEpochMs = now;
        run.finalObjective.completionCommitted = true;
        run.finalObjective.state = "COMPLETED";
        run.endReason = reason;
        run.state = "COMPLETED";
    }
}
