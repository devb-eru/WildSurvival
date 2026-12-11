package com.lsc.corp.wsplugin.facility;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Durable observations and in-flight reconstruction work scoped to one run. */
public final class ReconstructionState {
    public Map<String, Set<String>> observations = new LinkedHashMap<>();
    public Map<String, Experiment> experiments = new LinkedHashMap<>();
    public Map<String, TimedCraft> crafting = new LinkedHashMap<>();
    public Map<String, String> researchStations = new LinkedHashMap<>();
    public Map<String, Visit> visits = new LinkedHashMap<>();
    public Map<String, CalibrationPlan> plans = new LinkedHashMap<>();
    public Map<String, NodeTrial> nodeTrials = new LinkedHashMap<>();

    public boolean observe(String type, String context) {
        return observations.computeIfAbsent(type, ignored -> new LinkedHashSet<>()).add(context);
    }

    public int observationsOf(String type) {
        return observations.getOrDefault(type, Set.of()).size();
    }

    public static final class Experiment {
        public String operation;
        public String facilityId;
        public String owner;
        public String context;
        public int value;
        public long durationMillis;
        public long processedMillis;
    }

    public static final class TimedCraft {
        public String stationType;
        public String stationId;
        public long durationMillis;
        public long processedMillis;
    }

    public static final class Visit {
        public String playerUuid;
        public long firstVisitedTick;
    }

    public static final class CalibrationPlan {
        public String revision;
        public Map<String, DirectionTrial> directions = new LinkedHashMap<>();
        public Map<String, java.util.List<StakeGeometry.Point>> nearbySites = new LinkedHashMap<>();
        public String currentDirection;
        public int currentValue;
        public long lastFeedbackTick;
        public int failedAttempts;
    }

    public static final class DirectionTrial {
        public int offset;
        public String world;
        public int x;
        public int y;
        public int z;
        public boolean temporary;
        public boolean validated;
        public String stakeId;
    }

    public static final class NodeTrial {
        public String definitionId;
        public int day;
        public String world;
        public java.util.List<NodePoint> points = new java.util.ArrayList<>();
        public String playerUuid;
        public int step;
        public int elapsedSeconds;
        public int validSeconds;
        public String state = "AVAILABLE";
        public String markerUuid;
        public long damageAtStart;
        public java.util.List<FieldBlock> fieldBlocks = new java.util.ArrayList<>();
    }

    public record NodePoint(int x, int y, int z) { }

    public record FieldBlock(int pointIndex, int x, int y, int z, String material, String original) { }
}
