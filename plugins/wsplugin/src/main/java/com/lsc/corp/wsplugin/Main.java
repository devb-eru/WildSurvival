package com.lsc.corp.wsplugin;

import com.lsc.corp.wsplugin.boss.PrototypeBossService;
import com.lsc.corp.wsplugin.boss.BossCallService;
import com.lsc.corp.wsplugin.boss.ArenaDeploymentService;
import com.lsc.corp.wsplugin.combat.AmmoService;
import com.lsc.corp.wsplugin.combat.BetterHudCombatBridge;
import com.lsc.corp.wsplugin.combat.CombatService;
import com.lsc.corp.wsplugin.combat.DamageNumberService;
import com.lsc.corp.wsplugin.combat.SwordSlashVfx;
import com.lsc.corp.wsplugin.content.ContentBundleService;
import com.lsc.corp.wsplugin.economy.EconomyService;
import com.lsc.corp.wsplugin.economy.ItemCodexService;
import com.lsc.corp.wsplugin.economy.LootService;
import com.lsc.corp.wsplugin.entity.EntityPresentationService;
import com.lsc.corp.wsplugin.death.GraveService;
import com.lsc.corp.wsplugin.facility.FacilityService;
import com.lsc.corp.wsplugin.facility.ReconstructionTrials;
import com.lsc.corp.wsplugin.growth.GrowthService;
import com.lsc.corp.wsplugin.ops.PrototypeCommand;
import com.lsc.corp.wsplugin.ops.TelemetryService;
import com.lsc.corp.wsplugin.player.EquipmentService;
import com.lsc.corp.wsplugin.player.PlayerStatService;
import com.lsc.corp.wsplugin.player.SkillLoadoutService;
import com.lsc.corp.wsplugin.run.RunRepository;
import com.lsc.corp.wsplugin.run.RunService;
import com.lsc.corp.wsplugin.testlab.TestLabCommand;
import com.lsc.corp.wsplugin.testlab.TestLabGui;
import com.lsc.corp.wsplugin.testlab.TestLabRepository;
import com.lsc.corp.wsplugin.testlab.TestLabService;
import com.lsc.corp.wsplugin.testlab.TestScenarioService;
import com.lsc.corp.wsplugin.testlab.VirtualPartyService;
import com.lsc.corp.wsplugin.tutorial.TutorialService;
import com.lsc.corp.wsplugin.world.PrototypeLoopService;
import com.lsc.corp.wsplugin.world.StartSiteService;
import com.lsc.corp.wsplugin.world.DiscoveryService;
import com.lsc.corp.wsplugin.world.EarlyActivityService;
import com.lsc.corp.wsplugin.world.EarlyPurificationTrials;
import com.lsc.corp.wsplugin.world.MidseasonDiscoveryService;
import com.lsc.corp.wsplugin.world.MockRescueDiscovery;
import com.lsc.corp.wsplugin.world.StatusDiscoveryService;
import com.lsc.corp.wsplugin.world.ResourceNodeService;
import com.lsc.corp.wsplugin.world.WorldPresentationService;
import com.lsc.corp.wsplugin.story.StoryService;
import com.lsc.corp.wsplugin.finale.FinalService;
import com.lsc.corp.wsplugin.ui.GuiPresentation;
import com.lsc.corp.wsplugin.ui.GuiResourcePack;
import com.lsc.corp.wsplugin.ui.PlayerMenuService;
import com.lsc.corp.wsplugin.research.ResearchService;
import com.lsc.corp.wsplugin.status.StatusService;
import java.util.Objects;
import java.util.logging.Level;
import org.bukkit.plugin.java.JavaPlugin;

public final class Main extends JavaPlugin {
    private RunService runService;
    private TelemetryService telemetry;
    private DamageNumberService damageNumbers;
    private TutorialService tutorial;
    private FinalService finale;
    private StatusService statuses;
    private CombatService combat;
    private SwordSlashVfx swordSlashVfx;
    private EntityPresentationService entityPresentations;
    private BetterHudCombatBridge combatHud;
    private MockRescueDiscovery mockRescue;

    @Override
    public void onEnable() {
        try {
            ContentBundleService content = new ContentBundleService(getClassLoader());
            content.loadAndValidate();

            telemetry = new TelemetryService(getDataFolder().toPath());
            RunRepository seasonRepository = RunRepository.season1(getDataFolder().toPath());
            RunRepository legacyPrototypeRepository = new RunRepository(getDataFolder().toPath());
            RunRepository testRepository = RunRepository.testLab(getDataFolder().toPath());
            runService = new RunService(this, seasonRepository, legacyPrototypeRepository, testRepository,
                    content.content(), content.productionRevision(), telemetry);
            tutorial = new TutorialService(this, runService);
            GuiResourcePack guiPack = new GuiResourcePack(this);
            GuiPresentation gui = new GuiPresentation(guiPack::isLoaded);

            ItemCodexService codex = new ItemCodexService(this, runService, content.content(), content.productionCatalog(), telemetry, gui);
            runService.setPersonalResourceReconciler(codex::reconcilePersonalResources);
            GrowthService growth = new GrowthService(this, runService, content.content(), content.productionCatalog(), telemetry, gui);
            EquipmentService equipment = new EquipmentService(this, runService, content.content(),
                    content.productionCatalog(), telemetry, codex, gui);
            SkillLoadoutService skills = new SkillLoadoutService(runService, content.content(), content.productionCatalog(), equipment);
            statuses = new StatusService(this, runService, content.productionCatalog(), equipment, telemetry);
            combat = new CombatService(this, runService, content.content(), content.productionCatalog(),
                    equipment, growth, skills, telemetry, statuses);
            swordSlashVfx = new SwordSlashVfx(this);
            combat.setSwordSlashVfx(swordSlashVfx);
            entityPresentations = new EntityPresentationService(this);
            combat.setEntityPresentations(entityPresentations);
            equipment.setSkillVfx(combat.skillVfx());
            GraveService graves = new GraveService(this, runService, content.content(),
                    content.productionCatalog(), codex, equipment, telemetry);
            graves.setEntityPresentations(entityPresentations);
            combat.setDeathHandlers(graves::prepareDeath, graves::prepareOfflineDeath, graves::captureDownedInventory);
            EconomyService economy = new EconomyService(this, runService, content.content(),
                    content.productionCatalog(), equipment, growth, codex, gui);
            LootService loot = new LootService(this, runService, content.productionCatalog(), codex, equipment, growth, telemetry);
            PlayerStatService stats = new PlayerStatService(this, runService, growth, equipment);
            equipment.setStatRefresher(stats::apply);
            FacilityService facility = new FacilityService(this, runService, content.productionCatalog(), codex, equipment, telemetry, gui);
            AmmoService ammo = new AmmoService(this, runService, content.productionCatalog(), codex, telemetry);
            facility.setSkillVfx(combat.skillVfx());
            ammo.setSkillVfx(combat.skillVfx());
            ResearchService research = new ResearchService(runService, content.productionCatalog(), gui);
            research.setPortableAnalyzer(player -> codex.countItem(player, "WSI-PORTABLE-ANALYZER") > 0);
            facility.setOpeners(economy::openCraft, economy::openLedger, codex::open, stats::open,
                    research::open, growth::openAugments);
            facility.setCraftStationOpener((player, station) -> economy.openCraftAt(player, station.type(), station.id()));
            ReconstructionTrials reconstructionTrials = new ReconstructionTrials(runService, codex, gui);
            facility.setReconstructionTrials(reconstructionTrials);
            economy.setVirtualFacilityHandler(facility::canAssembleVirtual, facility::assembleVirtual);
            DiscoveryService discoveries = new DiscoveryService(runService, content.productionCatalog(), codex, gui);
            mockRescue = new MockRescueDiscovery(this, runService, discoveries);
            mockRescue.setRegisteredRewards(codex);
            discoveries.setMockRescue(mockRescue);
            var statusDiscoveries = new StatusDiscoveryService(this, runService, content.productionCatalog(), codex, discoveries, gui);
            var purificationDiscoveries = new EarlyPurificationTrials(runService, codex, discoveries);
            combat.setEarlyPurificationTrials(purificationDiscoveries);
            var midseasonDiscoveries = new MidseasonDiscoveryService(this, runService, content.productionCatalog(), discoveries);
            statuses.setDiscoveryObservations(statusDiscoveries);
            combat.setMidseasonDiscovery(midseasonDiscoveries);
            facility.setStatusDiscoveryOpener(statusDiscoveries::open);
            facility.setPortableDiscoveryOpeners(player -> statusDiscoveries.open(player, null), purificationDiscoveries::open);
            EarlyActivityService activities = new EarlyActivityService(this, runService,
                    content.productionCatalog(), codex, growth, discoveries);
            activities.setFieldStatuses(statuses);
            ResourceNodeService resourceNodes = new ResourceNodeService(this, runService,
                    content.productionCatalog(), codex);
            resourceNodes.setFieldStatuses(statuses);
            StoryService story = new StoryService(runService, content.productionCatalog(), gui);
            story.setEntityPresentations(entityPresentations);
            damageNumbers = new DamageNumberService(this, runService);
            combat.setItemRewardHandler((player, resourceId, amount) -> codex.grantResource(player, resourceId, amount));
            combat.setProductionLootHandler(loot::rewardEnemy);
            combat.setDamageNumbers(damageNumbers);
            combat.setFacilityService(facility);
            combat.setAmmoService(ammo);
            facility.setCombatService(combat);
            PrototypeBossService boss = new PrototypeBossService(this, runService, content.productionCatalog(),
                    combat, growth, loot, telemetry);
            ArenaDeploymentService arenaDeployment = new ArenaDeploymentService(runService);
            boss.setArenaDeployment(arenaDeployment);
            boss.setEntityPresentations(entityPresentations);
            BossCallService bossCalls = new BossCallService(runService, content.productionCatalog(), codex,
                    combat, boss, telemetry, discoveries);
            finale = new FinalService(this, runService, content.productionCatalog(), codex, combat, story, gui);
            finale.setArenaDeployment(arenaDeployment);
            finale.setEntityPresentations(entityPresentations);
            WorldPresentationService worldPresentations = new WorldPresentationService(
                    runService, entityPresentations, finale::componentChannelActive);
            PlayerMenuService menu = new PlayerMenuService(runService, economy, codex, stats, equipment, skills,
                    growth, tutorial, discoveries, story, finale, research, ammo, gui);
            combat.setMenuOpener(menu::open);
            combat.setBossDamageHandler((attacker, entity, damage, breakDamage, executionId) -> {
                if (finale.handles(entity)) finale.damage(attacker, entity, damage, breakDamage, executionId);
                else boss.damage(attacker, entity, damage, breakDamage, executionId);
            });
            StartSiteService startSite = new StartSiteService(this, runService);
            PrototypeLoopService loop = new PrototypeLoopService(this, runService,
                    content.productionCatalog(), economy, combat, graves, boss, growth, stats, telemetry, startSite,
                    statuses);
            loop.setActivityService(activities);
            loop.setResourceNodeService(resourceNodes);
            loop.setFinalRecoveryTick(finale::tickRecovery);
            statusDiscoveries.setCombatActive(loop::isCombatActive);
            var revival = new com.lsc.corp.wsplugin.death.RevivalRitualService(
                    runService, codex, loop::isCombatActive, statuses);
            facility.setRevivalOpener(revival::open);
            facility.setSurvivalObservationHandlers(discoveries::registerSurvivalPatternObservations,
                    discoveries::registerSurvivalCallSignal);
            var survivalTrials = new com.lsc.corp.wsplugin.facility.SurvivalBenchTrials(
                    runService, codex, discoveries, statuses, loop::isCombatActive);
            facility.setSurvivalBenchTrials(survivalTrials);
            combat.setRevivalRitual(revival::interruptCombatAction, revival::onDamage);

            TestLabRepository testLabRepository = new TestLabRepository(getDataFolder().toPath());
            TestLabService testLab = new TestLabService(this, runService, testLabRepository, content.content(),
                    content.productionCatalog(), facility, equipment, growth, combat, boss, loop, telemetry);
            VirtualPartyService virtualParty = new VirtualPartyService(this, runService);
            TestScenarioService scenarios = new TestScenarioService(testLab, runService, growth, combat, boss, virtualParty, economy);
            TestLabGui testLabGui = new TestLabGui(this, testLab, scenarios, virtualParty, runService);
            TestLabCommand testLabCommand = new TestLabCommand(testLab, testLabGui, scenarios, virtualParty, combat,
                    runService, entityPresentations);

            runService.attach(loop, equipment, growth);
            registerListeners(guiPack, equipment, skills, statuses, combat, swordSlashVfx, graves, economy, facility, reconstructionTrials, ammo, codex, loot, stats, menu, discoveries, activities, resourceNodes, story, finale,
                    research, tutorial, damageNumbers, growth, boss, bossCalls, loop, startSite, testLab, virtualParty, testLabGui,
                    revival, mockRescue, statusDiscoveries, purificationDiscoveries, midseasonDiscoveries,
                    entityPresentations, arenaDeployment);

            PrototypeCommand command = new PrototypeCommand(content, runService, equipment, economy, growth, boss,
                    telemetry, testLabCommand, menu, entityPresentations);
            Objects.requireNonNull(getCommand("wildsurvival"), "wildsurvival command").setExecutor(command);
            Objects.requireNonNull(getCommand("wildsurvival"), "wildsurvival command").setTabCompleter(command);

            runService.restore();
            revival.restore();
            activities.restore();
            resourceNodes.restore();
            bossCalls.restore();
            economy.restore();
            facility.restore();
            reconstructionTrials.restore();
            graves.restore();
            research.restore();
            finale.restore();
            arenaDeployment.reconcile();
            getServer().getScheduler().runTaskTimer(this, arenaDeployment::reconcile, 20L, 20L);
            getServer().getScheduler().runTaskTimer(this, facility::tick, 20L, 20L);
            getServer().getScheduler().runTaskTimer(this, reconstructionTrials::tick, 20L, 20L);
            getServer().getScheduler().runTaskTimer(this, reconstructionTrials::surveyEnvironment, 1L, 1L);
            getServer().getScheduler().runTaskTimer(this, economy::tickReconstructionCraft, 20L, 20L);
            getServer().getScheduler().runTaskTimer(this, discoveries::tick, 20L, 20L);
            getServer().getScheduler().runTaskTimer(this, mockRescue::tick, 5L, 5L);
            getServer().getScheduler().runTaskTimer(this, statusDiscoveries::tick, 20L, 20L);
            getServer().getScheduler().runTaskTimer(this, purificationDiscoveries::tick, 1L, 1L);
            getServer().getScheduler().runTaskTimer(this, midseasonDiscoveries::tick, 20L, 20L);
            getServer().getScheduler().runTaskTimer(this, activities::tick, 20L, 20L);
            getServer().getScheduler().runTaskTimer(this, resourceNodes::tick, 20L, 20L);
            getServer().getScheduler().runTaskTimer(this, resourceNodes::tickFieldChannels, 1L, 1L);
            getServer().getScheduler().runTaskTimer(this, story::tick, 30L, 20L);
            getServer().getScheduler().runTaskTimer(this, research::tick, 30L, 20L);
            getServer().getScheduler().runTaskTimer(this, finale::tick, 40L, 1L);
            getServer().getScheduler().runTaskTimer(this, revival::tick, 1L, 1L);
            getServer().getScheduler().runTaskTimer(this, survivalTrials::tick, 1L, 1L);
            getServer().getScheduler().runTaskTimer(this, statuses::tick, 1L, 1L);
            getServer().getScheduler().runTaskTimer(this, worldPresentations::tick, 5L, 5L);
            getServer().getScheduler().runTaskTimer(this, entityPresentations::tick, 1L, 1L);
            tutorial.start();
            for (org.bukkit.entity.Player player : runService.onlineMembers()) {
                ammo.reconcilePendingInventory(player);
                codex.reconcile(player);
                loot.deliverPending(player);
                stats.apply(player);
            }
            virtualParty.cleanupOrphans();
            testLab.recoverActiveSession();
            runService.startHeartbeat();
            if (getServer().getPluginManager().isPluginEnabled("BetterHud")) {
                try {
                    combatHud = BetterHudCombatBridge.enable(this, runService, equipment, skills, combat);
                } catch (RuntimeException | LinkageError error) {
                    getLogger().log(Level.WARNING, "BetterHud integration could not be enabled; the action bar remains available.", error);
                }
            }
            getLogger().info("WildSurvival Season 1 runtime + ws-content-r2.1 catalog are ready "
                    + "(70 files, 335 codex entries, 21 statuses).");
        } catch (Exception exception) {
            getLogger().log(java.util.logging.Level.SEVERE, "Prototype bootstrap failed; disabling plugin.", exception);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (entityPresentations != null) entityPresentations.close();
        if (combatHud != null) combatHud.close();
        if (swordSlashVfx != null) swordSlashVfx.close();
        if (mockRescue != null) mockRescue.cleanup();
        if (tutorial != null) {
            tutorial.shutdown();
        }
        if (damageNumbers != null) {
            damageNumbers.cleanup();
        }
        if (finale != null) {
            finale.cleanup();
        }
        if (combat != null) {
            combat.shutdown();
        }
        if (statuses != null) {
            statuses.shutdown();
        }
        if (runService != null) {
            runService.shutdown();
        }
        if (telemetry != null) {
            telemetry.close();
        }
    }

    private void registerListeners(org.bukkit.event.Listener... listeners) {
        for (org.bukkit.event.Listener listener : listeners) {
            getServer().getPluginManager().registerEvents(listener, this);
        }
    }
}
