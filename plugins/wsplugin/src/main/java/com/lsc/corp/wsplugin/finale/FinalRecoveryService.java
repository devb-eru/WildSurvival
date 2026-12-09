package com.lsc.corp.wsplugin.finale;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.facility.ReconstructionPolicy;
import com.lsc.corp.wsplugin.facility.FacilityStateAccess;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.run.RunSnapshot;
import java.util.Comparator;
import java.util.Map;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

/** One recovery objective shares the current Day's existing main event and specialist budget. */
public final class FinalRecoveryService {
    private static final String MATERIAL = "MATERIAL";
    private static final String EVIDENCE = "EVIDENCE";
    private static final int SPECIALIST_LANE = 4;
    private final RunService runs;
    private final ItemCodexService codex;
    private final Map<String, ProductionContentCatalog.RecipeEntry> recipes;
    private final FinalProgressionRules rules = FinalProgressionRules.S1;
    private final ReconstructionPolicy reconstruction = ReconstructionPolicy.standard();

    public FinalRecoveryService(RunService runs, ItemCodexService codex, ProductionContentCatalog production) {
        this.runs = runs;
        this.codex = codex;
        this.recipes = production.recipes().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
                ProductionContentCatalog.RecipeEntry::id, value -> value));
    }

    public void tick() {
        RunSnapshot run = runs.current().orElse(null);
        if (run == null || !"SEASON_1".equals(run.runType) || !"RUNNING".equals(run.state)
                || run.day < rules.keyDay() || FinalKeyService.active(run.finalObjective.state)) return;
        Choice choice = nextChoice(run);
        if (run.day < rules.finalDay() && (choice == null || !MATERIAL.equals(choice.kind()))) return;
        RunSnapshot.FinalRecoveryState held = run.finalObjective.recovery;
        if (held != null && (choice == null || !held.targetId.equals(choice.id()))) {
            release(run, held);
            run = runs.current().orElseThrow();
            held = null;
        }
        if (choice == null) return;
        if (held == null) {
            Choice pending = choice;
            runs.mutateAtomically(snapshot -> {
                RunSnapshot.FinalRecoveryState entry = new RunSnapshot.FinalRecoveryState();
                entry.targetId = pending.id();
                entry.targetKind = pending.kind();
                entry.eventId = pending.eventId();
                entry.registeredDay = snapshot.day;
                snapshot.finalObjective.recovery = entry;
            });
            run = runs.current().orElseThrow();
            held = run.finalObjective.recovery;
        }
        if (held.reservedDay == run.day) {
            if (MATERIAL.equals(held.targetKind)) settle(run, held);
            return;
        }
        if (!"PREPARING".equals(run.seasonDay.state)) return;
        if (run.seasonDay.lockedResourceBudgets.size() <= SPECIALIST_LANE
                || run.seasonDay.lockedResourceBudgets.get(SPECIALIST_LANE) < choice.value()) return;
        Choice currentChoice = choice;
        int day = run.day;
        if (runs.commitOnceAtomically("final-recovery-reserve:" + day, "FINAL_RECOVERY_RESERVED",
                "{\"target\":\"" + choice.id() + "\"}", snapshot -> {
                    RunSnapshot.FinalRecoveryState entry = snapshot.finalObjective.recovery;
                    if (entry.lastEligibleDay != day) {
                        entry.eligibleDays++;
                        entry.lastEligibleDay = day;
                    }
                    entry.reservedDay = day;
                    entry.reservedValue = currentChoice.value();
                    entry.priorEventId = snapshot.seasonDay.activeEventId;
                    var budgets = snapshot.seasonDay.lockedResourceBudgets;
                    budgets.set(SPECIALIST_LANE, budgets.get(SPECIALIST_LANE) - entry.reservedValue);
                    snapshot.seasonDay.eventQueue.remove(snapshot.seasonDay.activeEventId);
                    snapshot.seasonDay.eventQueue.remove(entry.eventId);
                    snapshot.seasonDay.eventQueue.addFirst(entry.eventId);
                    snapshot.seasonDay.activeEventId = entry.eventId;
                })) {
            runs.broadcast(ChatColor.AQUA + "[재건 준비] " + choice.id()
                    + (MATERIAL.equals(choice.kind()) ? " · 오늘 예약한 공세 목표를 완료하세요." : " · 기존 시설이나 연구 시험을 완료하세요."));
        }
    }

    private Choice nextChoice(RunSnapshot run) {
        if (!run.discoveryIds.contains("C27")) return null;
        for (var item : reconstruction.assembly().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            String type = item.getKey();
            ReconstructionPolicy.Assembly requirement = item.getValue();
            if (!ReconstructionPolicy.researchComplete(run, requirement.research())) {
                String event = "RS-D42-REBUILD-B".equals(requirement.research())
                        ? "EV50-D42-POWER-TEST" : "EV50-D48-FOUR-SYSTEMS";
                return new Choice(requirement.research(), EVIDENCE, event, 0);
            }
            if (countFacilities(run, type) == 0) {
                Choice missing = missingInputs(run, "WSRCP-" + type.substring(4), 1);
                if (missing != null) return missing;
            }
            if (ReconstructionPolicy.readyFacility(run, type) == null) {
                return new Choice(type, EVIDENCE, "EV50-D48-FOUR-SYSTEMS", 0);
            }
        }
        if (!run.discoveryIds.contains("C28")) {
            return new Choice("RS-D47-SYNTHESIS", EVIDENCE, "EV50-D47-RELAY-LINE", 0);
        }
        long missingStakes = Math.max(0L, reconstruction.stakes().count() - countFacilities(run, "FAC-R05"));
        if (missingStakes > 0L) {
            Choice missing = missingInputs(run, "WSRCP-R05", Math.toIntExact(missingStakes));
            if (missing != null) return missing;
        }
        if (!run.discoveryIds.contains("C29")) {
            return new Choice("C29", EVIDENCE, "EV50-D49-THREE-CALIBRATIONS", 0);
        }
        if (!ReconstructionPolicy.researchComplete(run, rules.keyResearchId())) {
            return new Choice(rules.keyResearchId(), EVIDENCE, "EV50-D49-THREE-CALIBRATIONS", 0);
        }
        if (!run.finalObjective.signalKeyAvailable) {
            return rules.keyInputs().entrySet().stream().sorted(Map.Entry.comparingByKey())
                    .filter(entry -> available(run, entry.getKey()) < entry.getValue())
                    .findFirst().map(entry -> new Choice(entry.getKey(), MATERIAL,
                            rules.keyRecoveryEventId(), rules.materials().get(entry.getKey()).value())).orElse(null);
        }
        if (run.finalObjective.activationAttempt == 0 && !hasRecoveryReserve(run)) {
            return new Choice("WSR-POWER_MATRIX", MATERIAL, rules.keyRecoveryEventId(),
                    rules.materials().get("WSR-POWER_MATRIX").value());
        }
        return null;
    }

    public boolean hasRecoveryReserve(RunSnapshot run) {
        long value = 0;
        for (var material : rules.materials().entrySet()) {
            value += available(run, material.getKey()) * material.getValue().value();
        }
        return value >= rules.recoveryReserve();
    }

    private Choice missingInputs(RunSnapshot run, String recipeId, int count) {
        var definition = recipes.get(recipeId);
        if (definition == null) return null;
        return definition.ingredients().stream().filter(input -> input.consume() && rules.materials().containsKey(input.key()))
                .sorted(Comparator.comparing(ProductionContentCatalog.IngredientEntry::key))
                .filter(input -> available(run, input.key()) < input.amount() * count)
                .findFirst().map(input -> {
                    var recovery = rules.materials().get(input.key());
                    return new Choice(input.key(), MATERIAL, recovery.eventId(), recovery.value());
                }).orElse(null);
    }

    private static long countFacilities(RunSnapshot run, String type) {
        return run.facilities.values().stream().filter(instance -> type.equals(instance.facilityType)
                && instance.hp > 0).count();
    }

    private long available(RunSnapshot run, String id) {
        long owned = run.sharedLedgerUnlocked && FacilityStateAccess.active(run, "FAC-S16")
                ? run.resources.getOrDefault(id, 0) : 0;
        return owned + runs.onlineMembers().stream().filter(player ->
                        "ACTIVE".equals(run.players.get(player.getUniqueId().toString()).lifeState))
                .mapToLong(player -> codex.countResource(player, id)).sum();
    }

    private void settle(RunSnapshot run, RunSnapshot.FinalRecoveryState reservation) {
        RunSnapshot.EncounterState encounter = run.encounters.get("DAY-" + run.day + "-ENCOUNTER");
        if (encounter == null || !reservation.eventId.equals(encounter.eventId)
                || !"RESOLVED".equals(encounter.state) || !encounter.rewardCommitted) return;
        Player recipient = runs.onlineMembers().stream().filter(player ->
                        "ACTIVE".equals(run.players.get(player.getUniqueId().toString()).lifeState))
                .min(Comparator.comparing(Player::getUniqueId)).orElse(null);
        if (recipient == null) return;
        String key = "final-recovery-payout:" + reservation.reservedDay + ":" + reservation.targetId;
        codex.grantResourceOnceAtomically(recipient, reservation.targetId, 1, key, snapshot -> {
            RunSnapshot.FinalRecoveryState entry = snapshot.finalObjective.recovery;
            if (entry == null || entry.reservedDay != reservation.reservedDay
                    || !entry.targetId.equals(reservation.targetId)) {
                throw new IllegalStateException("Final recovery reservation changed before payout");
            }
            snapshot.finalObjective.recovery = null;
        });
    }

    private void release(RunSnapshot run, RunSnapshot.FinalRecoveryState reservation) {
        runs.mutateAtomically(snapshot -> {
            String payout = "final-recovery-payout:" + reservation.reservedDay + ":" + reservation.targetId;
            if (reservation.reservedDay == run.day && !snapshot.committedKeys.contains(payout)
                    && snapshot.seasonDay.lockedResourceBudgets.size() > SPECIALIST_LANE) {
                var budgets = snapshot.seasonDay.lockedResourceBudgets;
                budgets.set(SPECIALIST_LANE, budgets.get(SPECIALIST_LANE) + reservation.reservedValue);
            }
            if (reservation.reservedDay == run.day && "PREPARING".equals(snapshot.seasonDay.state)
                    && reservation.eventId.equals(snapshot.seasonDay.activeEventId)) {
                snapshot.seasonDay.eventQueue.remove(reservation.eventId);
                if (reservation.priorEventId != null && !snapshot.seasonDay.eventQueue.contains(reservation.priorEventId)) {
                    snapshot.seasonDay.eventQueue.addFirst(reservation.priorEventId);
                }
                snapshot.seasonDay.activeEventId = reservation.priorEventId;
            }
            snapshot.finalObjective.recovery = null;
        });
    }

    private record Choice(String id, String kind, String eventId, int value) { }
}
