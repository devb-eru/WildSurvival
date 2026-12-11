package com.lsc.corp.wsplugin.run;

import com.lsc.corp.wsplugin.facility.ReconstructionState;
import com.lsc.corp.wsplugin.world.MidseasonRiftState;
import com.lsc.corp.wsplugin.world.SessionTerrainSurvey;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RunSnapshot {
    public int schemaVersion = 3;
    public long version = 0;
    public String runId;
    public String contentRevision;
    public String runType = "SEASON_1";
    public String state = "LOBBY";
    public int day = 1;
    public long createdAtEpochMs;
    public long startedAtEpochMs;
    public long checkpointStartedAtEpochMs;
    public long seed;
    /** Existing running saves without this flag keep the world in their saved locations. */
    public boolean dedicatedWorld;
    public Map<Integer, SessionTerrainSurvey.Manifest> sessionMaps = new LinkedHashMap<>();
    public List<String> registeredPlayers = new ArrayList<>();
    public Map<String, PlayerState> players = new LinkedHashMap<>();
    public Map<String, Integer> resources = new LinkedHashMap<>();
    /** Persisted validate/reserve/process/commit records for personal and shared resource costs. */
    public Map<String, ResourceTransactionState> resourceTransactions = new LinkedHashMap<>();
    public Map<String, RevivalRitualState> revivalRituals = new LinkedHashMap<>();
    public Set<String> committedKeys = new LinkedHashSet<>();
    public List<OutboxEvent> outbox = new ArrayList<>();
    public Map<String, MilestoneLock> milestoneLocks = new LinkedHashMap<>();
    public String partyAugmentId;
    public List<String> partyAugmentIds = new ArrayList<>();
    public Set<Integer> resolvedPartyAugmentMilestones = new LinkedHashSet<>();
    public Integer activePartyAugmentMilestone;
    public Map<String, Integer> partyAugmentVotes = new LinkedHashMap<>();
    public boolean craftUnlocked;
    public boolean sharedLedgerUnlocked;
    public BossState boss;
    public ArenaManifestState arenaManifest;
    public Map<String, ArenaDeploymentState> arenaDeployments = new LinkedHashMap<>();
    public BossCallTransactionState bossCallTransaction;
    public FacilityState facility;
    public Map<String, FacilityInstanceState> facilities = new LinkedHashMap<>();
    public Set<String> facilityTypesEverActivated = new LinkedHashSet<>();
    public Map<String, Integer> facilityRecoveryLedger = new LinkedHashMap<>();
    public Map<String, LootTransactionState> lootTransactions = new LinkedHashMap<>();
    public Map<String, Integer> lootPityCounters = new LinkedHashMap<>();
    /** Party-wide early-Day natural enemy loot source budget. */
    public Map<Integer, Integer> naturalEnemyLootRollsByDay = new LinkedHashMap<>();
    public Map<Integer, Integer> naturalEnemySpawnSequenceByDay = new LinkedHashMap<>();
    /** 초반 압박 정예의 교대 규칙에 사용할 변이를 회차마다 고정한다. */
    public Map<Integer, String> pressureMutationByDay = new LinkedHashMap<>();
    public Map<String, RemainsState> remains = new LinkedHashMap<>();
    public Set<String> pendingOfflineDeathInventories = new LinkedHashSet<>();
    /** Original overworld daylight rules, restored when this run ends. */
    public Map<String, Boolean> daylightRulesBeforeRun = new LinkedHashMap<>();
    public DayState seasonDay = new DayState();
    public Map<String, EncounterState> encounters = new LinkedHashMap<>();
    public Map<String, ResearchNodeState> researchNodes = new LinkedHashMap<>();
    public Map<String, DiscoveryNodeState> discoveryNodes = new LinkedHashMap<>();
    public Map<String, ActivityState> activities = new LinkedHashMap<>();
    public Map<String, ResourceNodeState> resourceNodes = new LinkedHashMap<>();
    public Map<String, FieldSample> fieldSamples = new LinkedHashMap<>();
    public ReconstructionState reconstruction = new ReconstructionState();
    public MidseasonRiftState midseasonRift;
    public StoryState story = new StoryState();
    public Set<String> defeatedBossIds = new LinkedHashSet<>();
    public Set<String> reconstructionPartIds = new LinkedHashSet<>();
    public Set<String> discoveryIds = new LinkedHashSet<>();
    public FinalState finalObjective = new FinalState();
    public TestState test;
    public StartSiteState startSite;
    public String endReason;
    public long partyWipeDeadlineEpochMs;
    public Long partyWipePausedRemainingMillis;

    public static boolean isTerminalState(String state) {
        return "ENDED".equals(state) || "ABORTED".equals(state)
                || "FAILED".equals(state) || "COMPLETED".equals(state);
    }

    public static final class DownedInventoryState {
        public String world;
        public double x;
        public double y;
        public double z;
        public List<String> itemPayloads = new ArrayList<>();
    }

    public static final class StartSiteState {
        public String world;
        public int x;
        public int y;
        public int z;
        public int candidateIndex;
        public String templateSpawn;
        public int visibleLogs;
        public int visibleStone;
        public int availableFiber;
        public boolean foodSource;
        public int cacheX;
        public int cacheY;
        public int cacheZ;
        public int cacheLogs;
        public int cacheString;
        public int cacheCobblestone;
        public int cacheBread;
        public boolean cachePlaced;
    }

    public static final class PlayerState {
        public String uuid;
        public String lastKnownName;
        public String lifeState = "ACTIVE";
        public DownedInventoryState downedInventory;
        public String pendingDeathReason;
        public int level = 1;
        public int exp = 0;
        public double ap = 100.0;
        public int maxAp = 100;
        public int equipmentMaxApBonus;
        public long apRegenBlockedUntilEpochMs;
        public long lastDamageAtEpochMs;
        public long rejoinProtectionUntilEpochMs;
        public long lastRejoinProtectionAtEpochMs;
        public String mainWeaponId;
        public String mainWeaponInstanceId;
        public String offhandId;
        public String offhandInstanceId;
        public Map<String, String> equippedTemplateBySlot = new LinkedHashMap<>();
        public Map<String, String> equippedInstanceBySlot = new LinkedHashMap<>();
        public Set<String> ownedEquipment = new LinkedHashSet<>();
        public Map<String, EquipmentInstanceState> equipmentInstances = new LinkedHashMap<>();
        public Map<String, Integer> quickItems = new LinkedHashMap<>();
        public Map<Integer, String> quickBindings = new LinkedHashMap<>();
        public Map<String, Integer> quickItemUsesByDay = new LinkedHashMap<>();
        public Map<String, Integer> quickItemUsesByCombat = new LinkedHashMap<>();
        public Map<String, Integer> ammoLedger = new LinkedHashMap<>();
        /**
         * Short-lived absolute inventory checkpoints for durable-first physical item changes.
         * Keys are owned by the subsystem that created them (for example MATERIAL:ARROW).
         */
        public Map<String, Integer> pendingPhysicalItemCounts = new LinkedHashMap<>();
        /** Server-authoritative custom resource balance. Vanilla items remain in the Bukkit inventory. */
        public Map<String, Integer> personalResources = new LinkedHashMap<>();
        /** False only for legacy snapshots whose physical custom resources have not been adopted yet. */
        public boolean personalResourcesInitialized;
        public long personalCombatSequence;
        public long personalCombatScopeExpiresAtEpochMs;
        public int apStimPulsesRemaining;
        public int apStimTicksUntilNextPulse;
        public int rescueBraceCharges;
        public double rescueInterruptThresholdBonus;
        public double activeRescueInterruptThresholdBonus;
        public Map<String, Map<Integer, String>> weaponSkillLoadouts = new LinkedHashMap<>();
        public Map<Integer, String> commonSkillLoadout = new LinkedHashMap<>();
        public boolean productionWeaponSkillLoadoutsInitialized;
        public boolean productionCommonSkillLoadoutInitialized;
        public Set<String> discoveredItemIds = new LinkedHashSet<>();
        public Map<String, Integer> pendingRegisteredItems = new LinkedHashMap<>();
        public List<String> pendingEquipmentRewards = new ArrayList<>();
        /** Exact equipment instances awaiting idempotent physical materialization. */
        public Set<String> pendingEquipmentInstanceIds = new LinkedHashSet<>();
        public Set<String> pendingBlueprintUnlocks = new LinkedHashSet<>();
        public int lootValueReceived;
        /** Raw wild-enemy activity EXP spent per Day before personal EXP bonuses. */
        public Map<Integer, Integer> naturalEnemyExpByDay = new LinkedHashMap<>();
        /** Day:template -> credited kills, for per-template repeat attenuation. */
        public Map<String, Integer> naturalEnemyKillsByDayTemplate = new LinkedHashMap<>();
        public Set<String> completedTutorialQuests = new LinkedHashSet<>();
        public Set<String> tutorialSignals = new LinkedHashSet<>();
        public Map<String, Integer> investedStats = new LinkedHashMap<>();
        public boolean damageNumbersEnabled = true;
        public boolean detailedTooltips = false;
        public List<String> personalAugments = new ArrayList<>();
        public Set<Integer> resolvedPersonalMilestones = new LinkedHashSet<>();
        public String tridentState = "HELD";
        public int crossbowLoadedAmmo;
        public String tridentEntityUuid;
        public String tridentWorld;
        public double tridentX;
        public double tridentY;
        public double tridentZ;
        public long tridentThrownAtEpochMs;
        public long downedAtEpochMs;
        public long downedGraceUntilEpochMs;
        public double downedHp;
        public double downedMaxHp;
        public int injuryStacks;
        public double reviveProgress;
        public long reviveLastContributionAtEpochMs;
        public Map<String, Double> reviveContributions = new LinkedHashMap<>();
        public long reviveProtectionUntilEpochMs;
        public long reviveTailProtectionUntilEpochMs;
        public long helpSignalCooldownUntilEpochMs;
        public String lastSafeWorld;
        public double lastSafeX;
        public double lastSafeY;
        public double lastSafeZ;
        public long lastSafeAtEpochMs;
        public boolean voidRescueUsed;
        public int deathCount;
        public String remainsId;
        public DeathRecordState death;
        public Map<String, PendingRemainsDeliveryState> pendingRemainsDeliveries = new LinkedHashMap<>();
        public int resurrectionUsedCount;
        public String pendingResurrectionType;
        public long ritualProtectionUntilEpochMs;
        public double testDamageDealtMultiplier = 1.0;
        public double testBreakMultiplier = 1.0;
        public double testDamageTakenMultiplier = 1.0;
        public double testDamageReductionRate = 0.0;
        public double testCooldownMultiplier = 1.0;
        public double testApCostMultiplier = 1.0;
        public double testApRegenMultiplier = 1.0;
        public double testMoveSpeedMultiplier = 1.0;
        public double testMaxHealth = 20.0;
        public int testBaseMaxAp = 100;
        public boolean testInvulnerable;
        public String world;
        public double x;
        public double y;
        public double z;
        public float yaw;
        public float pitch;
    }

    public static final class EquipmentInstanceState {
        public String instanceId;
        public String templateId;
        public int currentDurability;
        public int maxDurability;
        public String condition = "ACTIVE";
        public int breakCount;
    }

    public static final class DeathRecordState {
        public int day;
        public String cause;
        public String world;
        public double x;
        public double y;
        public double z;
        public long occurredAtEpochMs;
    }

    public static final class RemainsState {
        public String remainsId;
        public String ownerUuid;
        public String ownerName;
        public int day;
        public String state = "AVAILABLE";
        public String world;
        public double x;
        public double y;
        public double z;
        public long createdAtEpochMs;
        public int lostConsumableCount;
        public String markerEntityUuid;
        public Map<String, RemainsItemState> contents = new LinkedHashMap<>();
        public Map<String, EquipmentInstanceState> equipmentInstances = new LinkedHashMap<>();
    }

    public static final class RemainsItemState {
        public String entryId;
        public String encodedItem;
        public String equipmentInstanceId;
        public String state = "AVAILABLE";
        public String claimedBy;
        public long claimedAtEpochMs;
    }

    public static final class PendingRemainsDeliveryState {
        public String deliveryId;
        public String remainsId;
        public String entryId;
        public String encodedItem;
        public long claimedAtEpochMs;
    }

    public static final class MilestoneLock {
        public String milestone;
        public String tier;
        public String firstPlayer;
        public long drawSeed;
        public String drawRevision = "prototype-draw-r1";
    }

    public static final class OutboxEvent {
        public String eventId;
        public String type;
        public String payload;
        public long createdAtEpochMs;
        public boolean delivered;
    }

    public static final class BossState {
        public String instanceId;
        public String arenaManifestId;
        public String callTransactionId;
        public String bossId;
        public String entityUuid;
        public String world;
        public double x;
        public double y;
        public double z;
        public String state = "ACTIVE";
        public int phase = 1;
        public double hp;
        public double maxHp;
        public double breakCurrent;
        public double breakMax;
        public boolean phaseTwoChannelResolved;
        public Set<String> channelParticipants = new LinkedHashSet<>();
        /** 현재 실행 중인 상호작용형 보스 패턴 ID다. */
        public String activePatternId;
        public long activePatternEndsAtEpochMs;
        /** 재기동 직후 서버와 클라이언트가 위치를 맞추는 상호 무피해 구간이다. */
        public long resumeSyncUntilEpochMs;
        public long phaseTransitionUntilEpochMs;
        public boolean finalPulseExecuted;
        public boolean rewardCommitted;
        public long patternSequence;
    }

    public static final class ArenaManifestState {
        public String manifestId;
        public String callTransactionId;
        public String callItemId;
        public String bossId;
        public String state = "VALIDATED";
        public String world;
        public double x;
        public double y;
        public double z;
        public int arenaRadius;
        public int recoveryRadius;
        public String candidateFingerprint;
        public List<String> stakeInstanceIds = new ArrayList<>();
        public double platformRatio;
        public int connectedStakePaths;
        public double maximumStepHeight;
        public double heightRange;
        public double liquidRatio;
        public double lavaRatio;
        public boolean bodyPassage;
        public boolean protectedOverlap;
        public int coverCount;
        public String terrainProfile;
        public long createdAtEpochMs;
        public long cleanedAtEpochMs;
    }

    /** Durable ownership and geometry of an arena's reversible physical deployment. */
    public static final class ArenaDeploymentState {
        public String id;
        public String world;
        public String state = "PLANNED";
        public String variant;
        public String facilityId;
        public int x;
        public int y;
        public int z;
        public int radius;
        public boolean relay;
        public List<ArenaBlockState> blocks = new ArrayList<>();
        public List<ArenaPosition> spawnPoints = new ArrayList<>();
        public List<String> componentIds = new ArrayList<>();
        public Set<String> usedFeatures = new LinkedHashSet<>();
    }

    public static final class ArenaBlockState {
        public int x;
        public int y;
        public int z;
        public String role;
        public String material;
        public String originalData;
        public boolean enabled = true;
    }

    public record ArenaPosition(int x, int y, int z) { }

    public static final class BossCallTransactionState {
        public String transactionId;
        public String callItemId;
        public String ownerUuid;
        public String manifestId;
        public String bossInstanceId;
        public String state = "VALIDATED";
        public int expectedPhysicalCount = -1;
        public long validatedAtEpochMs;
        public long manifestedAtEpochMs;
        public long reservedAtEpochMs;
        public long spawnedAtEpochMs;
        public long committedAtEpochMs;
        public long rolledBackAtEpochMs;
        public String failureReason;
    }

    public static final class FacilityState {
        public String id;
        public String world;
        public int x;
        public int y;
        public int z;
        public boolean active;
    }

    public static final class FacilityInstanceState {
        public String instanceId;
        /** Stable identity of the portable device item or deployment that owns this runtime instance. */
        public String portableInstanceId;
        public String facilityType;
        public String revision = "facility-data-d11-d50-r1";
        public int level = 1;
        public String state = "ACTIVE";
        public double hp;
        public double maxHp;
        public String networkId;
        public String world;
        public int x;
        public int y;
        public int z;
        public String coreMaterial;
        public String installedBy;
        public long installedAtEpochMs;
        public long lastUsedAtEpochMs;
        public long expiresAtEpochMs;
        public int triggerCharges;
        public List<FacilityWorkState> queue = new ArrayList<>();
        public Map<String, Integer> outputLedger = new LinkedHashMap<>();
        /** Slot-indexed Base64 Bukkit ItemStack payloads for facilities such as FAC-C03. */
        public Map<String, String> storageSlots = new LinkedHashMap<>();
    }

    public static final class FacilityWorkState {
        public String workId;
        public String operation;
        public String ownerUuid;
        public String state = "QUEUED";
        public long queuedAtEpochMs;
        public long processingStartedAtEpochMs;
        public long durationMillis;
        /** Active server time only. Offline wall-clock time must not advance facility work. */
        public long processedMillis;
        public Map<String, Integer> reservedInputs = new LinkedHashMap<>();
        public Map<String, Integer> outputs = new LinkedHashMap<>();
    }

    public static final class RevivalRitualState {
        public String id;
        public String casterUuid;
        public String targetUuid;
        public String remainsId;
        public String facilityId;
        public String scope;
        public String state;
        public long completionAt;
        public String world;
        public double x;
        public double y;
        public double z;
    }

    public static final class ResourceTransactionState {
        public String transactionId;
        public String costId;
        public String targetId;
        public String ledgerScope;
        public String ownerUuid;
        public String state = "VALIDATED";
        public Map<String, Integer> reservedResources = new LinkedHashMap<>();
        public long validatedAtEpochMs;
        public long reservedAtEpochMs;
        public long processingStartedAtEpochMs;
        public long committedAtEpochMs;
        public String failureReason;
        public int reservationAttempt = 1;
        public List<String> cancellationReasons = new ArrayList<>();
        /** Optional craft recovery envelope. Blank for research/facility resource costs. */
        public String transactionKind;
        public String inputSignature;
        public String outputSignature;
        public String outputType;
        public String outputId;
        public int outputAmount;
        public String outputInstanceId;
        public String baseInstanceId;
        public double outputDurabilityRatio = 1.0;
        /** Raw-normalization only: absolute plain vanilla counts after the reserved physical debit. */
        public Map<String, Integer> rawInputTargetCounts = new LinkedHashMap<>();
        public Map<String, Integer> rawInputAmounts = new LinkedHashMap<>();
    }

    public static final class LootTransactionState {
        public String transactionId;
        public String sourceId;
        public String lootTableId;
        public String revision = "loot-s1-r1";
        public List<String> eligibleContributors = new ArrayList<>();
        public List<LootRollState> rolledEntries = new ArrayList<>();
        public List<String> equipmentChoiceIds = new ArrayList<>();
        public Map<String, Integer> equipmentVotes = new LinkedHashMap<>();
        public boolean equipmentChoiceResolved;
        public long rolledAtEpochMs;
        public boolean claimed;
    }

    public static final class LootRollState {
        public String kind;
        public String itemId;
        public int amount;
        public String ownerUuid;
        public boolean queued;
    }

    public static final class DayState {
        public String dayId = "DAY-01";
        public int day = 1;
        public String state = "PREPARING";
        public String lockedBudgetProfileId = "STD-BALANCED";
        public int lockedThreatBudget3;
        /** Locked when Day begins; losses cannot discount an already planned pressure. */
        public int lockedPressurePartySize;
        public List<Integer> lockedResourceBudgets = new ArrayList<>();
        public List<String> eventQueue = new ArrayList<>();
        public String activeEventId;
        public long startedAtEpochMs;
        public long warningStartedAtEpochMs;
        public boolean warningAnnounced;
        /** Selected once at warning start; later movement or facility changes do not reroll it. */
        public String lockedPressureMode = "";
        public String lockedPressureTargetNetworkId;
        public List<PressureClusterState> lockedPressureClusters = new ArrayList<>();
        public long pressureStartedAtEpochMs;
        public long pressureEndsAtEpochMs;
        public long resolvedAtEpochMs;
        /** Persisted Day-only pause. TEST logical time and active-server research are separate. */
        public long pausedAtEpochMs;
        public long totalPausedMillis;
        /** Updated while a survivor is online and persisted on every run autosave. */
        public long lastActiveAtEpochMs;
        /** The t0 pressure cue can occur while the Day is still PREPARING. */
        public boolean firstPressureTelegraphed;
        public long sequence;
        public boolean progressionExpCommitted;
        public boolean activityExpCommitted;
    }

    public static final class PressureClusterState {
        public String world;
        public double x;
        public double y;
        public double z;
        public List<String> memberUuids = new ArrayList<>();
    }

    public static final class EncounterState {
        public String encounterId;
        public String eventId;
        public int day;
        public String executionOpcode;
        public String state = "QUEUED";
        public String budgetProfileId;
        public int threatBudget;
        public int waveIndex;
        public int waveCount;
        public List<String> plannedEnemyIds = new ArrayList<>();
        public List<Integer> plannedEnemyBudgetCosts = new ArrayList<>();
        public List<String> plannedEnemyVariants = new ArrayList<>();
        /** -1은 공용, 0/1은 경고 단계에서 고정한 균열 군집이다. */
        public List<Integer> plannedEnemyGroups = new ArrayList<>();
        /** End-exclusive flattened enemy indices, one per scheduled pressure wave. */
        public List<Integer> scheduledWaveEnds = new ArrayList<>();
        public List<Integer> scheduledWaveOffsetsSeconds = new ArrayList<>();
        public Set<Integer> telegraphedWaveIndices = new LinkedHashSet<>();
        public Set<Integer> defeatedSpawnSlots = new LinkedHashSet<>();
        /** 장시간 제어 등 처치 이외의 방식으로 대응 완료된 슬롯이다. */
        public Set<Integer> controlledSpawnSlots = new LinkedHashSet<>();
        /** 균열 봉합으로 생성하지 않고 보상 없이 처리한 슬롯이다. */
        public Set<Integer> sealedSpawnSlots = new LinkedHashSet<>();
        public Set<Integer> stabilizedRiftGroups = new LinkedHashSet<>();
        public Map<Integer, Integer> riftChannelCompletions = new LinkedHashMap<>();
        public Map<Integer, String> riftMarkerUuids = new LinkedHashMap<>();
        /** 12초 정지 페널티로 8블록 가까이 생성할 추적자 슬롯이다. */
        public Set<Integer> closerChaserSpawnSlots = new LinkedHashSet<>();
        public Set<Integer> unspawnedResidualSlots = new LinkedHashSet<>();
        /** Logical Day time: a late warning still reserves two full seconds before release. */
        public long waveReleaseNotBeforeEpochMs;
        /** Durable reservation before any Bukkit entity is created. */
        public int pendingWaveFromIndex;
        public int pendingWaveEndIndex;
        public Map<Integer, PressureSpawnSlotState> pressureSpawnSlots = new LinkedHashMap<>();
        public String pressureMode = "";
        public String pressureTargetNetworkId;
        public String pressureOutcome = "ACTIVE";
        public String pursuitWorld;
        public boolean pursuitCentroidInitialized;
        public double pursuitLastCentroidX;
        public double pursuitLastCentroidZ;
        public double pursuitDirectionX;
        public double pursuitDirectionZ;
        public double pursuitTravelDistance;
        public long pursuitLastMovedAtEpochMs;
        public boolean pursuitRouteBlocked;
        public long pursuitBlockedProbeStartedAtEpochMs;
        /** 공성 목표 시설망에 방어자가 없는 상태가 시작된 논리 Day 시각이다. */
        public long settlementUnattendedSinceEpochMs;
        /** 공성 피해가 마지막으로 확정된 논리 Day 시각이다. */
        public long settlementLastDamageAtEpochMs;
        /** 압박 슬롯별 연속 하드 제어 시작 시각이다. */
        public Map<Integer, Long> controlStartedAtBySlot = new LinkedHashMap<>();
        public int nextEnemyIndex;
        public Set<String> spawnedEntityUuids = new LinkedHashSet<>();
        public Set<String> participantUuids = new LinkedHashSet<>();
        public long startedAtEpochMs;
        public long resolvedAtEpochMs;
        public boolean rewardCommitted;
        public String failureReason;
    }

    public static final class PressureSpawnSlotState {
        public String world;
        public double x;
        public double y;
        public double z;
        public String entityUuid;
    }

    public static final class ResearchNodeState {
        public String researchId;
        public String state = "HIDDEN";
        public String startedByUuid;
        public long startedAtEpochMs;
        public long completesAtEpochMs;
        public long completedAtEpochMs;
        public long durationMillis;
        /** Active server time only; offline wall-clock time never advances research. */
        public long processedMillis;
        public Map<String, Integer> reservedCost = new LinkedHashMap<>();
        public boolean unlockCommitted;
    }

    public static final class DiscoveryNodeState {
        public String discoveryId;
        public String state = "HIDDEN";
        public int hintLevel;
        public Set<String> evidence = new LinkedHashSet<>();
        public String firstCluePlayerUuid;
        public long firstClueAtEpochMs;
        public long discoveredAtEpochMs;
        public long masteredAtEpochMs;
        public boolean unlockCommitted;
    }

    public static final class ActivityState {
        public String activityId;
        public int day;
        public String state = "PLANNED";
        public String world;
        public double x;
        public double y;
        public double z;
        public String markerUuid;
        public int requiredInteractions;
        public int completedInteractions;
        public List<String> measurementPoints = new ArrayList<>();
        public Set<String> participantUuids = new LinkedHashSet<>();
        public String rewardOwnerUuid;
        public long lastInteractionAtEpochMs;
        public long startedAtEpochMs;
        public long expiresAtEpochMs;
        public long completedAtEpochMs;
        public boolean rewardCommitted;
    }

    public static final class ResourceNodeState {
        public String nodeInstanceId;
        public String eventId;
        public boolean terrainFallback;
        public int day;
        public String state = "ACTIVE";
        public String world;
        public double x;
        public double y;
        public double z;
        public String markerUuid;
        public int requiredInteractions;
        public int completedInteractions;
        public long startedAtEpochMs;
        public long expiresAtEpochMs;
        public long lastInteractionAtEpochMs;
        public String rewardOwnerUuid;
        public boolean rewardCommitted;
    }

    public record FieldSample(String playerUuid, String resourceId, int amount, int day, long recordedAtEpochMs) { }

    public static final class StoryState {
        public Set<String> queuedSceneIds = new LinkedHashSet<>();
        public Set<String> playedSceneIds = new LinkedHashSet<>();
        public Set<String> unlockedLogIds = new LinkedHashSet<>();
        public String activeSceneId;
        public long sequence;
    }

    public static final class FinalState {
        public String objectiveId = "FINAL-D50-FIRST-RECONSTRUCTION-SIGNAL";
        public String state = "LOCKED";
        public int stage;
        public Map<String, Integer> componentProgress = new LinkedHashMap<>();
        public Set<String> activeEntityUuids = new LinkedHashSet<>();
        public Set<String> completedTransactionSteps = new LinkedHashSet<>();
        public long activatedAtEpochMs;
        public long resolvedAtEpochMs;
        public boolean uniqueInputReserved;
        public boolean completionCommitted;
        public int activationAttempt;
        public int stageOneWithdrawals;
        public long retryAtEpochMs;
        public int lastEndlessCheckpointDay;
        public String signalKeyId;
        public String signalKeyOwnerUuid;
        public boolean signalKeyAvailable;
        public boolean signalKeyDeliveryPending;
        public Set<String> withdrawnEntityUuids = new LinkedHashSet<>();
        public FinalRecoveryState recovery;
        public FinalResultState result;
        public SeasonBridgeState seasonBridgeSnapshot;
        public String failureReason;
        public int lockedPartySize;
        public Set<String> activationVotes = new LinkedHashSet<>();
        public long activationVoteStartedAtEpochMs;
        public String uniqueInputOwnerUuid;
        public String arenaManifestId;
        public String arenaWorld;
        public long outputDisabledUntilEpochMs;
        public double arenaX;
        public double arenaY;
        public double arenaZ;
        public List<Integer> stage1WaveBudgets = new ArrayList<>();
        public int stage1WaveIndex;
        public String finalBossEntityUuid;
        public double finalBossHp;
        public double finalBossMaxHp;
        public double finalBossBreakMax;
        public int finalBossPhase;
        public long finalBossPatternSequence;
        public long nextPatternAtTick;
        public boolean coreSubdued;
        public double purificationTicks;
        public int purificationCheckpointSeconds;
        public Set<String> confirmationUuids = new LinkedHashSet<>();
        public long confirmationOpenedAtEpochMs;
        public int confirmationRound;
        public boolean confirmationWindowOpen;
        public Map<String, FinalConfirmationSlot> confirmationSlots = new LinkedHashMap<>();
    }

    public static final class FinalConfirmationSlot {
        public String status = "PENDING";
        public int confirmationTicksRemaining;
        public int disconnectTicksRemaining;
        public String confirmedByUuid;
    }

    public static final class FinalRecoveryState {
        public String targetId;
        public String eventId;
        public String targetKind;
        public int registeredDay;
        public int lastEligibleDay;
        public int eligibleDays;
        public int reservedDay;
        public int reservedValue;
        public String priorEventId;
    }

    public static final class FinalResultState {
        public String completionId;
        public int completedDay;
        public Map<String, String> memberLifeStates = new LinkedHashMap<>();
        public Set<String> defeatedBossIds = new LinkedHashSet<>();
        public Set<String> reconstructionPartIds = new LinkedHashSet<>();
        public Set<String> partyAugmentIds = new LinkedHashSet<>();
        public List<String> responseHeaders = new ArrayList<>();
    }

    public static final class SeasonBridgeState {
        public String snapshotId;
        public int completedDay;
        public Map<String, String> memberLifeStates = new LinkedHashMap<>();
        public Set<String> selectedStoryLogs = new LinkedHashSet<>();
        public List<String> responseHeaders = new ArrayList<>();
    }

    public static final class TestState {
        public String ownerUuid;
        public int virtualPartySize = 1;
        public long deterministicSeed;
        public boolean timeFrozen = true;
        public double timeScale = 1.0;
        public long logicalNowEpochMs;
        public long logicalTick;
        public long snapshotSequence;
        public String activePreset = "DEFAULT";
        public String activeScenario = "SANDBOX";
        public boolean restorePending;
        public Map<String, Integer> virtualContributions = new LinkedHashMap<>();
    }
}
