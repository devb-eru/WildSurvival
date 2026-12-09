package com.lsc.corp.wsplugin.run;

import java.util.List;
import java.util.Set;

public final class PartyWipePolicy {
    private static final Set<String> DOWNED = Set.of("DOWNED_GRACE", "DOWNED", "BEING_REVIVED");

    private PartyWipePolicy() { }

    static boolean applies(RunSnapshot run) {
        return "SEASON_1".equals(run.runType) && "RUNNING".equals(run.state);
    }

    public static boolean hasRegisteredAlive(RunSnapshot run) {
        return registeredMembers(run).stream().anyMatch(member -> "ACTIVE".equals(member.lifeState));
    }

    public static boolean isDowned(String lifeState) {
        return lifeState != null && DOWNED.contains(lifeState);
    }

    static long deadline(RunSnapshot run, long now, int graceMillis) {
        if (!applies(run) || hasRegisteredAlive(run) || registeredMembers(run).stream()
                .noneMatch(member -> isDowned(member.lifeState))) return 0;
        return run.partyWipeDeadlineEpochMs > 0L ? run.partyWipeDeadlineEpochMs : now + graceMillis;
    }

    public static boolean shouldSettleDowned(RunSnapshot run, long now) {
        return applies(run) && run.partyWipeDeadlineEpochMs > 0L && now >= run.partyWipeDeadlineEpochMs
                && !hasRegisteredAlive(run);
    }

    static boolean shouldFail(RunSnapshot run) {
        List<RunSnapshot.PlayerState> members = registeredMembers(run);
        return applies(run) && !run.registeredPlayers.isEmpty() && members.size() == run.registeredPlayers.size()
                && members.stream().allMatch(member -> "DEAD".equals(member.lifeState));
    }

    static boolean suspend(RunSnapshot run, long now) {
        if (!applies(run) || run.partyWipeDeadlineEpochMs <= 0L) return false;
        run.partyWipePausedRemainingMillis = Math.max(0L, run.partyWipeDeadlineEpochMs - now);
        run.partyWipeDeadlineEpochMs = 0;
        return true;
    }

    static boolean resume(RunSnapshot run, long now) {
        if (run.partyWipePausedRemainingMillis == null) return false;
        if (applies(run) && !hasRegisteredAlive(run)) {
            run.partyWipeDeadlineEpochMs = now + run.partyWipePausedRemainingMillis;
        }
        run.partyWipePausedRemainingMillis = null;
        return true;
    }

    private static List<RunSnapshot.PlayerState> registeredMembers(RunSnapshot run) {
        return run.registeredPlayers.stream().map(run.players::get).filter(java.util.Objects::nonNull).toList();
    }
}
