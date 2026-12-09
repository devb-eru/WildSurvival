package com.lsc.corp.wsplugin.finale;

import com.lsc.corp.wsplugin.run.RunSnapshot;
import com.lsc.corp.wsplugin.run.RunSnapshot.FinalConfirmationSlot;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class FinalConfirmationPolicy {
    static final double PURIFICATION_TARGET_TICKS = 180.0 * FinalConfirmationRules.TICKS_PER_SECOND;

    private FinalConfirmationPolicy() { }

    static boolean open(RunSnapshot run, long now) {
        var state = run.finalObjective;
        if (!"ACTIVE_STAGE_3".equals(state.state) || state.confirmationWindowOpen
                || state.purificationTicks < PURIFICATION_TARGET_TICKS) {
            return false;
        }
        var next = new LinkedHashMap<String, FinalConfirmationSlot>();
        run.registeredPlayers.forEach(id -> {
            var previous = state.confirmationSlots.get(id);
            var slot = isConfirmed(run, id, previous) ? previous : freshSlot();
            if (!isConfirmed(run, id, slot) && "DEAD".equals(lifeState(run, id))) slot.status = "DEAD_EXCLUDED";
            next.put(id, slot);
        });
        state.confirmationSlots = next;
        state.confirmationUuids.clear();
        next.forEach((id, slot) -> {
            if (isConfirmed(run, id, slot)) state.confirmationUuids.add(id);
        });
        state.confirmationRound++;
        state.confirmationWindowOpen = true;
        state.confirmationOpenedAtEpochMs = now;
        return true;
    }

    static boolean canConfirm(RunSnapshot run, String id) {
        var slot = pendingSlot(run, id);
        return slot != null && slot.confirmationTicksRemaining > 0 && "ACTIVE".equals(lifeState(run, id));
    }

    static boolean recordSelf(RunSnapshot run, String id) {
        if (!canConfirm(run, id)) return false;
        confirm(run, id, id, "SELF_CONFIRMED");
        return true;
    }

    /** Called only when a valid, online combat rescue is committed. */
    public static boolean recordRescue(RunSnapshot run, String targetId, Collection<String> contributors) {
        if (pendingSlot(run, targetId) == null || !isDowned(lifeState(run, targetId))) return false;
        var rescuerId = contributors.stream()
                .filter(id -> !targetId.equals(id) && run.registeredPlayers.contains(id))
                .filter(id -> "ACTIVE".equals(lifeState(run, id))).findFirst().orElse(null);
        if (rescuerId == null) return false;
        confirm(run, targetId, rescuerId, "RESCUE_CONFIRMED");
        return true;
    }

    private static void confirm(RunSnapshot run, String id, String confirmedBy, String status) {
        var slot = run.finalObjective.confirmationSlots.get(id);
        slot.status = status;
        slot.confirmedByUuid = confirmedBy;
        run.finalObjective.confirmationUuids.add(id);
    }

    private static FinalConfirmationSlot pendingSlot(RunSnapshot run, String id) {
        var state = run.finalObjective;
        if (!"RUNNING".equals(run.state) || !"ACTIVE_STAGE_3".equals(state.state)
                || !state.confirmationWindowOpen || !run.registeredPlayers.contains(id)) return null;
        var slot = state.confirmationSlots.get(id);
        return slot != null && "PENDING".equals(slot.status) ? slot : null;
    }

    /** Call once per server tick, after observing self channels and successful rescues. */
    static Advance advance(RunSnapshot run, Set<String> online) {
        var state = run.finalObjective;
        if (!state.confirmationWindowOpen || online.stream().noneMatch(id ->
                run.registeredPlayers.contains(id) && "ACTIVE".equals(lifeState(run, id)))) {
            return new Advance(state.confirmationSlots, false, false, false);
        }

        var next = new LinkedHashMap<String, FinalConfirmationSlot>();
        boolean changedSlot = false;
        boolean expiredOnline = false;
        for (var entry : state.confirmationSlots.entrySet()) {
            String id = entry.getKey();
            var previous = entry.getValue();
            String life = lifeState(run, id);
            FinalConfirmationSlot slot = "DEAD_EXCLUDED".equals(previous.status)
                    && ("ACTIVE".equals(life) || isDowned(life)) ? freshSlot() : copy(previous);
            if ("PENDING".equals(slot.status)) {
                if ("DEAD".equals(life)) slot.status = "DEAD_EXCLUDED";
                else if (slot.confirmationTicksRemaining == 0) expiredOnline = true;
                else if (!online.contains(id)) {
                    if (--slot.disconnectTicksRemaining <= 0) {
                        slot.disconnectTicksRemaining = 0;
                        slot.status = "DISCONNECT_EXCLUDED";
                    }
                } else if ("ACTIVE".equals(life) || isDowned(life)) {
                    // Combat may commit a rescue later in this server tick. Resolve an expired clock next tick.
                    changedSlot |= --slot.confirmationTicksRemaining == 0;
                }
            }
            changedSlot |= !previous.status.equals(slot.status);
            next.put(id, slot);
        }
        boolean ready = allSlotsResolved(run, next);
        return new Advance(next, changedSlot, expiredOnline, ready);
    }

    record Advance(Map<String, FinalConfirmationSlot> slots, boolean changedSlot,
                   boolean expiredOnline, boolean ready) {
        boolean needsSave() {
            return changedSlot || expiredOnline || ready;
        }

        void apply(RunSnapshot run) {
            var state = run.finalObjective;
            state.confirmationSlots = slots;
            if (ready) {
                state.confirmationWindowOpen = false;
                state.state = "RESOLVING";
            } else if (expiredOnline) {
                state.confirmationWindowOpen = false;
                state.confirmationOpenedAtEpochMs = 0L;
                state.purificationTicks = FinalConfirmationRules.S1.checkpointTicks();
                state.purificationCheckpointSeconds = FinalConfirmationRules.S1.checkpointSeconds();
            }
        }
    }

    static boolean hasResolvedRequirements(RunSnapshot run) {
        var state = run.finalObjective;
        return "RESOLVING".equals(state.state) && !state.confirmationWindowOpen && state.confirmationRound > 0
                && allSlotsResolved(run, state.confirmationSlots);
    }

    private static boolean allSlotsResolved(RunSnapshot run, Map<String, FinalConfirmationSlot> slots) {
        if (!slots.keySet().equals(Set.copyOf(run.registeredPlayers))) return false;
        boolean confirmed = false;
        for (var entry : slots.entrySet()) {
            var slot = entry.getValue();
            if (isConfirmed(run, entry.getKey(), slot)) confirmed = true;
            else if ("DEAD_EXCLUDED".equals(slot.status)) continue;
            else if ("DISCONNECT_EXCLUDED".equals(slot.status) && slot.disconnectTicksRemaining <= 0) continue;
            else return false;
        }
        return confirmed;
    }

    private static boolean isConfirmed(RunSnapshot run, String id, FinalConfirmationSlot slot) {
        if (slot == null || slot.confirmedByUuid == null) return false;
        return switch (slot.status) {
            case "SELF_CONFIRMED" -> id.equals(slot.confirmedByUuid);
            case "RESCUE_CONFIRMED" -> !id.equals(slot.confirmedByUuid) && run.registeredPlayers.contains(slot.confirmedByUuid);
            default -> false;
        };
    }

    private static FinalConfirmationSlot freshSlot() {
        var slot = new FinalConfirmationSlot();
        slot.confirmationTicksRemaining = FinalConfirmationRules.S1.confirmationTicks();
        slot.disconnectTicksRemaining = FinalConfirmationRules.S1.disconnectGraceTicks();
        return slot;
    }

    private static FinalConfirmationSlot copy(FinalConfirmationSlot source) {
        var slot = new FinalConfirmationSlot();
        slot.status = source.status;
        slot.confirmationTicksRemaining = source.confirmationTicksRemaining;
        slot.disconnectTicksRemaining = source.disconnectTicksRemaining;
        slot.confirmedByUuid = source.confirmedByUuid;
        return slot;
    }

    private static String lifeState(RunSnapshot run, String id) {
        var member = run.players.get(id);
        return member == null ? "" : member.lifeState;
    }

    private static boolean isDowned(String life) {
        return "DOWNED".equals(life) || "DOWNED_GRACE".equals(life) || "BEING_REVIVED".equals(life);
    }
}
