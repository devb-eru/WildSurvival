package com.lsc.corp.wsplugin.run;

import com.lsc.corp.wsplugin.combat.ApStimPulsePolicy;
import com.lsc.corp.wsplugin.world.SessionTerrainSurvey;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RunRepositoryTest {
    @Test
    void autosaveSkipsUnchangedSnapshotWithoutAdvancingVersion(@TempDir Path temporary) throws Exception {
        AtomicInteger replacements = new AtomicInteger();
        RunRepository repository = new RunRepository(temporary, (source, destination) -> {
            replacements.incrementAndGet();
            AtomicFileStore.replace(source, destination);
        });
        RunSnapshot snapshot = snapshot();

        repository.save(snapshot);
        assertEquals(false, repository.saveIfChanged(snapshot));
        assertEquals(1, snapshot.version);
        assertEquals(1, replacements.get());

        snapshot.day = 2;
        assertEquals(true, repository.saveIfChanged(snapshot));
        assertEquals(2, snapshot.version);
        assertEquals(2, replacements.get());
    }

    @Test
    void restoresPrototypeLockAndLedger(@TempDir Path temporary) throws Exception {
        RunRepository repository = new RunRepository(temporary);
        RunSnapshot snapshot = snapshot();
        snapshot.resources.put("WSR-IRON", 6);
        snapshot.committedKeys.add("reward-1");
        repository.save(snapshot);

        RunSnapshot restored = repository.load().orElseThrow();
        assertEquals("ws-prototype-r1", restored.contentRevision);
        assertEquals(6, restored.resources.get("WSR-IRON"));
        assertTrue(restored.committedKeys.contains("reward-1"));
        assertEquals(1, restored.version);
        assertEquals(3, restored.schemaVersion);
    }

    @Test
    void refusesLiveRevisionInPrototypeRepository(@TempDir Path temporary) throws Exception {
        RunRepository repository = new RunRepository(temporary);
        RunSnapshot snapshot = snapshot();
        snapshot.contentRevision = "ws-content-r2";

        assertThrows(IOException.class, () -> repository.save(snapshot));
    }

    @Test
    void persistsSeasonOneInAnIsolatedProductionRepository(@TempDir Path temporary) throws Exception {
        RunRepository repository = RunRepository.season1(temporary);
        RunSnapshot snapshot = snapshot();
        snapshot.runId = "s1-production";
        snapshot.runType = "SEASON_1";
        snapshot.contentRevision = "ws-content-r2";

        repository.save(snapshot);

        RunSnapshot restored = repository.load().orElseThrow();
        assertEquals("SEASON_1", restored.runType);
        assertEquals("ws-content-r2", restored.contentRevision);
        assertFalse(restored.dedicatedWorld);
        assertTrue(restored.sessionMaps.isEmpty());
        assertTrue(new RunRepository(temporary).load().isEmpty());
        assertThrows(IOException.class, () -> repository.save(snapshot()));
    }

    @Test
    void restoresDedicatedWorldAndPreparedFieldCandidates(@TempDir Path temporary) throws Exception {
        RunRepository repository = RunRepository.season1(temporary);
        RunSnapshot run = snapshot();
        run.runId = "s1-calendar";
        run.runType = "SEASON_1";
        run.contentRevision = "ws-content-r2.1";
        run.dedicatedWorld = true;
        run.startSite = new RunSnapshot.StartSiteState();
        run.startSite.world = "season-world";
        var site = new SessionTerrainSurvey.Site(SessionTerrainSurvey.Kind.ANOMALY, run.startSite.world,
                28, 70, 44, "wildsurvival:rift_basin", SessionTerrainSurvey.Mode.TERRAIN_MATCH, "RIFT_BASIN", 3);
        var manifest = new SessionTerrainSurvey.Manifest(run.startSite.world, 11, List.of(site), Map.of());
        run.sessionMaps.put(11, manifest);
        run.committedKeys.add("session-map:11");
        repository.save(run);

        RunSnapshot restored = RunRepository.season1(temporary).load().orElseThrow();
        assertTrue(restored.dedicatedWorld);
        assertEquals(run.startSite.world, restored.startSite.world);
        assertEquals(Map.of(11, manifest), restored.sessionMaps);
        assertTrue(restored.committedKeys.contains("session-map:11"));
    }

    @Test
    void restoresTheCurrentEndlessDayAndItsRecoveryReservation(@TempDir Path temporary) throws Exception {
        RunRepository repository = RunRepository.season1(temporary);
        RunSnapshot snapshot = snapshot();
        snapshot.runId = "s1-endless";
        snapshot.runType = "SEASON_1";
        snapshot.contentRevision = "ws-content-r2.1";
        snapshot.day = 57;
        snapshot.seasonDay.day = 57;
        snapshot.finalObjective.lastEndlessCheckpointDay = 55;
        snapshot.finalObjective.recovery = new RunSnapshot.FinalRecoveryState();
        snapshot.finalObjective.recovery.targetId = "WSR-POWER_MATRIX";
        snapshot.finalObjective.recovery.reservedDay = 57;
        snapshot.finalObjective.recovery.reservedValue = 8;

        repository.save(snapshot);

        RunSnapshot restored = repository.load().orElseThrow();
        assertEquals(57, restored.day);
        assertEquals(57, restored.seasonDay.day);
        assertEquals("DAY-57", restored.seasonDay.dayId);
        assertEquals(55, restored.finalObjective.lastEndlessCheckpointDay);
        assertEquals("WSR-POWER_MATRIX", restored.finalObjective.recovery.targetId);
        assertEquals(57, restored.finalObjective.recovery.reservedDay);
        assertEquals(8, restored.finalObjective.recovery.reservedValue);
    }

    @Test
    void testLabAcceptsLegacyRestoreAndNewProductionRevision(@TempDir Path temporary) throws Exception {
        RunRepository repository = RunRepository.testLab(temporary);
        RunSnapshot snapshot = snapshot();
        snapshot.runId = "test-production";
        snapshot.runType = "TEST";
        snapshot.contentRevision = "ws-content-r2";
        snapshot.test = new RunSnapshot.TestState();

        repository.save(snapshot);

        assertEquals("ws-content-r2", repository.load().orElseThrow().contentRevision);

        snapshot.contentRevision = "ws-content-r2.1";
        repository.save(snapshot);
        assertEquals("ws-content-r2.1", repository.load().orElseThrow().contentRevision);
    }

    @Test
    void isolatesTestLabRunsFromPrototypeRepository(@TempDir Path temporary) throws Exception {
        RunRepository testRepository = RunRepository.testLab(temporary);
        RunSnapshot snapshot = snapshot();
        snapshot.runId = "test-isolated";
        snapshot.runType = "TEST";
        snapshot.test = new RunSnapshot.TestState();
        snapshot.test.ownerUuid = "owner";
        testRepository.save(snapshot);

        assertTrue(new RunRepository(temporary).load().isEmpty());
        assertEquals("TEST", testRepository.load().orElseThrow().runType);
        assertThrows(IOException.class, () -> new RunRepository(temporary).save(snapshot));
    }

    @Test
    void archivesAndClearsFinishedTestRun(@TempDir Path temporary) throws Exception {
        RunRepository repository = RunRepository.testLab(temporary);
        RunSnapshot snapshot = snapshot();
        snapshot.runId = "test-archive";
        snapshot.runType = "TEST";
        snapshot.state = "ABORTED";
        repository.save(snapshot);

        repository.archiveAndClear(snapshot);

        assertTrue(repository.load().isEmpty());
        assertTrue(java.nio.file.Files.list(temporary.resolve("test-lab/runs/history")).findAny().isPresent());
    }

    @Test
    void rollsBackVersionAndCleansUniqueTemporaryFileWhenReplacementFails(@TempDir Path temporary) {
        RunRepository repository = new RunRepository(temporary,
                (source, destination) -> { throw new AccessDeniedException(destination.toString()); });
        RunSnapshot snapshot = snapshot();
        snapshot.version = 7;

        assertThrows(AccessDeniedException.class, () -> repository.save(snapshot));

        assertEquals(7, snapshot.version);
        assertTrue(Files.notExists(repository.currentFile()));
        assertTrue(listCurrentTemporaryFiles(temporary.resolve("runs")).isEmpty());
    }

    @Test
    void archiveRemovesLegacyAndUniqueTemporarySnapshots(@TempDir Path temporary) throws Exception {
        RunRepository repository = new RunRepository(temporary);
        RunSnapshot snapshot = snapshot();
        repository.save(snapshot);
        Path runs = temporary.resolve("runs");
        Files.writeString(runs.resolve("current.json.tmp"), "legacy", StandardCharsets.UTF_8);
        Files.writeString(runs.resolve("current.json.123.tmp"), "unique", StandardCharsets.UTF_8);
        Files.writeString(runs.resolve("unrelated.tmp"), "keep", StandardCharsets.UTF_8);

        repository.archiveAndClear(snapshot);

        assertTrue(listCurrentTemporaryFiles(runs).isEmpty());
        assertTrue(Files.exists(runs.resolve("unrelated.tmp")));
    }

    @Test
    void archiveRetainsCurrentWhenTemporaryCleanupFails(@TempDir Path temporary) throws Exception {
        RunRepository repository = new RunRepository(temporary);
        RunSnapshot snapshot = snapshot();
        repository.save(snapshot);
        Path runs = temporary.resolve("runs");
        Path lockedTemporary = runs.resolve("current.json.locked.tmp");
        Files.createDirectories(lockedTemporary);
        Files.writeString(lockedTemporary.resolve("held"), "locked", StandardCharsets.UTF_8);

        assertThrows(IOException.class, () -> repository.archiveAndClear(snapshot));

        assertTrue(Files.exists(repository.currentFile()));
        assertTrue(repository.load().isPresent());
    }

    @Test
    void archiveRetainsCurrentAndCleansHistoryTempWhenReplacementFails(@TempDir Path temporary) throws Exception {
        RunRepository repository = new RunRepository(temporary, (source, destination) -> {
            if ("history".equals(destination.getParent().getFileName().toString())) {
                throw new AccessDeniedException(destination.toString());
            }
            AtomicFileStore.replace(source, destination);
        });
        RunSnapshot snapshot = snapshot();
        repository.save(snapshot);
        snapshot.state = "ABORTED";

        assertThrows(AccessDeniedException.class, () -> repository.archiveAndClear(snapshot));

        assertTrue(Files.exists(repository.currentFile()));
        Path history = temporary.resolve("runs/history");
        try (var paths = Files.list(history)) {
            assertTrue(paths.noneMatch(path -> path.getFileName().toString().endsWith(".tmp")));
        }
    }

    @Test
    void migratesLegacyPrototypeIntoRecoverableSeasonState(@TempDir Path temporary) throws Exception {
        Path current = temporary.resolve("runs/current.json");
        Files.createDirectories(current.getParent());
        Files.writeString(current, """
                {
                  "schemaVersion": 1,
                  "runId": "legacy-proto",
                  "contentRevision": "ws-prototype-r1",
                  "runType": "PROTOTYPE",
                  "state": "RUNNING",
                  "day": 20
                }
                """, StandardCharsets.UTF_8);

        RunSnapshot restored = new RunRepository(temporary).load().orElseThrow();

        assertEquals(3, restored.schemaVersion);
        assertEquals(20, restored.seasonDay.day);
        assertEquals("DAY-20", restored.seasonDay.dayId);
        assertEquals("LOCKED", restored.finalObjective.state);
        assertTrue(restored.encounters.isEmpty());
        assertTrue(restored.researchNodes.isEmpty());
        assertTrue(restored.story.playedSceneIds.isEmpty());
        assertTrue(restored.defeatedBossIds.isEmpty());
    }

    @Test
    void migratesSchemaTwoPersonalLedgersAndRuntimeCounters(@TempDir Path temporary) throws Exception {
        Path current = temporary.resolve("runs/current.json");
        Files.createDirectories(current.getParent());
        Files.writeString(current, """
                {
                  "schemaVersion": 2,
                  "runId": "legacy-proto",
                  "contentRevision": "ws-prototype-r1",
                  "runType": "PROTOTYPE",
                  "state": "RUNNING",
                  "players": {
                    "player-1": {
                      "uuid": "player-1",
                      "apStimPulsesRemaining": 99,
                      "apStimTicksUntilNextPulse": 0,
                      "rescueBraceCharges": 4,
                      "rescueInterruptThresholdBonus": 0.21
                    }
                  }
                }
                """, StandardCharsets.UTF_8);

        RunSnapshot restored = new RunRepository(temporary).load().orElseThrow();
        RunSnapshot.PlayerState player = restored.players.get("player-1");

        assertEquals(3, restored.schemaVersion);
        assertTrue(restored.resourceTransactions.isEmpty());
        assertTrue(player.personalResources.isEmpty());
        assertFalse(player.personalResourcesInitialized);
        assertTrue(player.pendingPhysicalItemCounts.isEmpty());
        assertEquals(5, player.apStimPulsesRemaining);
        assertEquals(1, player.apStimTicksUntilNextPulse);
        assertEquals(1, player.rescueBraceCharges);
        assertEquals(0.10, player.rescueInterruptThresholdBonus);
    }

    @Test
    void persistsCraftRecoveryEnvelopeAndExactEquipmentDelivery(@TempDir Path temporary) throws Exception {
        RunRepository repository = new RunRepository(temporary);
        RunSnapshot snapshot = snapshot();
        RunSnapshot.PlayerState player = new RunSnapshot.PlayerState();
        player.uuid = "player-1";
        player.personalResourcesInitialized = true;
        player.pendingEquipmentInstanceIds.add("instance-1");
        snapshot.players.put(player.uuid, player);
        RunSnapshot.ResourceTransactionState craft = new RunSnapshot.ResourceTransactionState();
        craft.transactionId = "craft:player-1:one";
        craft.costId = "WSRCP-W01";
        craft.targetId = "EQL-W01";
        craft.ledgerScope = "PERSONAL";
        craft.ownerUuid = player.uuid;
        craft.state = "PROCESSING";
        craft.transactionKind = "CRAFT";
        craft.inputSignature = "grid-signature";
        craft.outputSignature = "WSRCP-W01|EQUIPMENT|EQL-W01|1|instance-1";
        craft.outputType = "EQUIPMENT";
        craft.outputId = "EQL-W01";
        craft.outputAmount = 1;
        craft.outputInstanceId = "instance-1";
        craft.outputDurabilityRatio = 0.75;
        snapshot.resourceTransactions.put(craft.transactionId, craft);

        repository.save(snapshot);
        RunSnapshot restored = repository.load().orElseThrow();

        RunSnapshot.ResourceTransactionState restoredCraft = restored.resourceTransactions.get(craft.transactionId);
        assertEquals("CRAFT", restoredCraft.transactionKind);
        assertEquals(craft.outputSignature, restoredCraft.outputSignature);
        assertEquals(0.75, restoredCraft.outputDurabilityRatio);
        assertTrue(restored.players.get(player.uuid).personalResourcesInitialized);
        assertTrue(restored.players.get(player.uuid).pendingEquipmentInstanceIds.contains("instance-1"));
    }

    @Test
    void persistsSeasonExecutionDomains(@TempDir Path temporary) throws Exception {
        RunRepository repository = new RunRepository(temporary);
        RunSnapshot snapshot = snapshot();
        snapshot.day = 50;
        snapshot.seasonDay.day = 50;
        snapshot.seasonDay.dayId = "DAY-50";
        snapshot.seasonDay.state = "ACTIVE";
        snapshot.seasonDay.eventQueue.add("EV50-D50-LAST-SIGNAL");
        RunSnapshot.EncounterState encounter = new RunSnapshot.EncounterState();
        encounter.encounterId = "encounter-50";
        encounter.eventId = "EV50-D50-LAST-SIGNAL";
        encounter.day = 50;
        encounter.pressureOutcome = "FULL_CLEAR";
        encounter.controlledSpawnSlots.add(2);
        encounter.sealedSpawnSlots.add(3);
        encounter.stabilizedRiftGroups.add(1);
        encounter.riftChannelCompletions.put(1, 2);
        encounter.riftMarkerUuids.put(1, "marker-1");
        encounter.closerChaserSpawnSlots.add(4);
        encounter.pursuitTravelDistance = 48.5;
        snapshot.encounters.put(encounter.encounterId, encounter);
        snapshot.defeatedBossIds.add("BOSS-D40");
        snapshot.reconstructionPartIds.add("D");
        snapshot.discoveryIds.add("C29");
        snapshot.story.playedSceneIds.add("ST5-FINAL-READY");
        snapshot.finalObjective.state = "AVAILABLE";
        RunSnapshot.FacilityInstanceState purifier = new RunSnapshot.FacilityInstanceState();
        purifier.instanceId = "portable:proto-test:device-1";
        purifier.portableInstanceId = "device-1";
        purifier.facilityType = "FAC-P05";
        snapshot.facilities.put(purifier.instanceId, purifier);
        RunSnapshot.ResourceTransactionState retriedCost = new RunSnapshot.ResourceTransactionState();
        retriedCost.transactionId = "cost:facility:retry";
        retriedCost.costId = "FCOST-RETRY";
        retriedCost.targetId = purifier.instanceId;
        retriedCost.state = "RESERVED";
        retriedCost.reservationAttempt = 2;
        retriedCost.cancellationReasons.add("RECOVERY_WORK_MISSING");
        snapshot.resourceTransactions.put(retriedCost.transactionId, retriedCost);
        repository.save(snapshot);

        RunSnapshot restored = repository.load().orElseThrow();

        assertEquals("ACTIVE", restored.seasonDay.state);
        assertEquals("EV50-D50-LAST-SIGNAL", restored.encounters.get("encounter-50").eventId);
        assertEquals("FULL_CLEAR", restored.encounters.get("encounter-50").pressureOutcome);
        assertTrue(restored.encounters.get("encounter-50").controlledSpawnSlots.contains(2));
        assertTrue(restored.encounters.get("encounter-50").sealedSpawnSlots.contains(3));
        assertTrue(restored.encounters.get("encounter-50").stabilizedRiftGroups.contains(1));
        assertEquals(2, restored.encounters.get("encounter-50").riftChannelCompletions.get(1));
        assertEquals("marker-1", restored.encounters.get("encounter-50").riftMarkerUuids.get(1));
        assertTrue(restored.encounters.get("encounter-50").closerChaserSpawnSlots.contains(4));
        assertEquals(48.5, restored.encounters.get("encounter-50").pursuitTravelDistance);
        assertTrue(restored.defeatedBossIds.contains("BOSS-D40"));
        assertTrue(restored.reconstructionPartIds.contains("D"));
        assertTrue(restored.discoveryIds.contains("C29"));
        assertTrue(restored.story.playedSceneIds.contains("ST5-FINAL-READY"));
        assertEquals("AVAILABLE", restored.finalObjective.state);
        assertEquals("device-1", restored.facilities.get("portable:proto-test:device-1").portableInstanceId);
        RunSnapshot.ResourceTransactionState restoredCost = restored.resourceTransactions.get("cost:facility:retry");
        assertEquals(2, restoredCost.reservationAttempt);
        assertEquals(java.util.List.of("RECOVERY_WORK_MISSING"), restoredCost.cancellationReasons);
    }

    @Test
    void apStimCheckpointSurvivesForcedReloadWithOnlyRemainingPulses(@TempDir Path temporary) throws Exception {
        RunRepository repository = new RunRepository(temporary);
        RunSnapshot snapshot = snapshot();
        RunSnapshot.PlayerState player = new RunSnapshot.PlayerState();
        player.uuid = "player-1";
        player.maxAp = 100;
        ApStimPulsePolicy.State pulse = ApStimPulsePolicy.start(20.0, player.maxAp);
        for (int tick = 0; tick < 40; tick++) {
            pulse = ApStimPulsePolicy.tick(pulse.ap(), pulse.maxAp(), pulse.pulsesRemaining(),
                    pulse.ticksUntilNextPulse());
        }
        player.ap = pulse.ap();
        player.apStimPulsesRemaining = pulse.pulsesRemaining();
        player.apStimTicksUntilNextPulse = pulse.ticksUntilNextPulse();
        player.quickItems.put("WSI-CONS-AP_STIM", 0);
        snapshot.players.put(player.uuid, player);
        repository.save(snapshot);

        RunSnapshot.PlayerState restored = repository.load().orElseThrow().players.get(player.uuid);
        assertEquals(36.0, restored.ap);
        assertEquals(3, restored.apStimPulsesRemaining);
        assertEquals(20, restored.apStimTicksUntilNextPulse);
        assertEquals(0, restored.quickItems.get("WSI-CONS-AP_STIM"));

        ApStimPulsePolicy.State resumed = new ApStimPulsePolicy.State(restored.ap, restored.maxAp,
                restored.apStimPulsesRemaining, restored.apStimTicksUntilNextPulse, false);
        for (int tick = 0; tick < 60; tick++) {
            resumed = ApStimPulsePolicy.tick(resumed.ap(), resumed.maxAp(), resumed.pulsesRemaining(),
                    resumed.ticksUntilNextPulse());
        }
        assertEquals(45.0, resumed.ap());
        assertEquals(0, resumed.pulsesRemaining());
    }

    private static RunSnapshot snapshot() {
        RunSnapshot snapshot = new RunSnapshot();
        snapshot.runId = "proto-test";
        snapshot.contentRevision = "ws-prototype-r1";
        snapshot.runType = "PROTOTYPE";
        snapshot.state = "RUNNING";
        return snapshot;
    }

    private static java.util.List<Path> listCurrentTemporaryFiles(Path runs) {
        try (java.util.stream.Stream<Path> paths = Files.list(runs)) {
            return paths.filter(path -> {
                String name = path.getFileName().toString();
                return name.equals("current.json.tmp") || name.startsWith("current.json.") && name.endsWith(".tmp");
            }).toList();
        } catch (IOException exception) {
            throw new AssertionError(exception);
        }
    }
}
