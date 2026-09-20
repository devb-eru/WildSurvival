package com.lsc.corp.wsplugin.world;

import java.util.List;
import java.util.Set;

/** Day 1~9 압박의 모드 목표와 결과 우선순위를 계산한다. */
public final class PressureObjectivePolicy {
    public static final double PURSUIT_ESCAPE_DISTANCE = 48.0;
    public static final long PURSUIT_BLOCKED_SURVIVAL_SECONDS = 70L;
    public static final long PRESSURE_LIMIT_SECONDS = 90L;

    private PressureObjectivePolicy() { }

    public enum Outcome {
        ACTIVE,
        FULL_CLEAR,
        SURVIVED_RESIDUAL,
        FACILITY_BREACH,
        PARTY_WIPE
    }

    public record Input(String mode, int totalBudget, int handledBudget,
                        double pursuitTravelDistance, boolean pursuitRouteBlocked,
                        long elapsedSeconds, int activeCoreFacilities,
                        int riftCount, int stabilizedRifts, int survivors) { }

    public record Evaluation(Outcome outcome, int requiredHandledBudget,
                             boolean modeObjectiveComplete, boolean residualCoreRequired) { }

    public static Evaluation evaluate(Input input) {
        int total = Math.max(0, input.totalBudget());
        int handled = Math.max(0, Math.min(total, input.handledBudget()));
        int required = requiredHandledBudget(total);
        if (input.survivors() <= 0) {
            return new Evaluation(Outcome.PARTY_WIPE, required, false, false);
        }

        boolean objective = switch (input.mode()) {
            case "PURSUIT" -> pursuitObjective(input, handled, required);
            case "SETTLEMENT_ASSAULT" -> input.activeCoreFacilities() > 0;
            case "RIFT_PRESSURE" -> input.riftCount() > 0
                    && input.stabilizedRifts() >= input.riftCount();
            default -> throw new IllegalArgumentException("Unknown pressure mode " + input.mode());
        };

        if (objective && handled >= required) {
            return new Evaluation(Outcome.FULL_CLEAR, required, true, false);
        }
        if ("SETTLEMENT_ASSAULT".equals(input.mode()) && input.activeCoreFacilities() <= 0) {
            return new Evaluation(Outcome.FACILITY_BREACH, required, false, false);
        }
        if (input.elapsedSeconds() >= PRESSURE_LIMIT_SECONDS) {
            boolean residualCore = "RIFT_PRESSURE".equals(input.mode()) && !objective;
            return new Evaluation(Outcome.SURVIVED_RESIDUAL, required, objective, residualCore);
        }
        return new Evaluation(Outcome.ACTIVE, required, objective, false);
    }

    private static boolean pursuitObjective(Input input, int handled, int required) {
        if (input.pursuitRouteBlocked()) {
            return input.elapsedSeconds() >= PURSUIT_BLOCKED_SURVIVAL_SECONDS && handled >= required;
        }
        return input.pursuitTravelDistance() >= PURSUIT_ESCAPE_DISTANCE || handled >= required;
    }

    public static int requiredHandledBudget(int totalBudget) {
        if (totalBudget <= 0) return 0;
        return (int) Math.ceil(totalBudget * 0.70);
    }

    public static int handledBudget(List<Integer> slotCosts,
                                    Set<Integer> defeatedSlots,
                                    Set<Integer> controlledSlots,
                                    Set<Integer> sealedSlots) {
        int handled = 0;
        for (int index = 0; index < slotCosts.size(); index++) {
            if (defeatedSlots.contains(index) || controlledSlots.contains(index) || sealedSlots.contains(index)) {
                handled += Math.max(0, slotCosts.get(index));
            }
        }
        return handled;
    }
}
