package com.lsc.corp.wsplugin.combat;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import com.lsc.corp.wsplugin.content.ProductionContentCatalog.SkillEntry;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Bounded vanilla cues driven by accepted skill actions and their existing hit results. */
public final class SkillVfx {
    public static final String GUARD_CUT = "ws.sword.guard_cut.v1";
    public static final String RESCUE = "ws.context.rescue.v1";
    public static final String FIELD_REPAIR = "ws.context.field_repair.v1";
    public static final String SAMPLE = "ws.context.sample.v1";
    public static final String AMMO_SHARE = "ws.context.ammo_share.v1";
    private static final int LINE_STEPS = 10;
    private static final int RING_STEPS = 16;
    private static final double MAX_LINK_RANGE = 24.0;

    private final Map<String, SkillVfxProfile> profiles;
    private final Map<SkillVfxProfile.Tone, Particle.DustOptions> colors = new EnumMap<>(SkillVfxProfile.Tone.class);

    public SkillVfx(ProductionContentCatalog production) {
        profiles = production.skills().stream().collect(Collectors.toUnmodifiableMap(SkillEntry::id, SkillVfxProfile::from));
        colors.put(SkillVfxProfile.Tone.STEEL, dust(0xD9EAF2));
        colors.put(SkillVfxProfile.Tone.EARTH, dust(0xD5AF88));
        colors.put(SkillVfxProfile.Tone.AMBER, dust(0xFFD16D));
        colors.put(SkillVfxProfile.Tone.FIRE, dust(0xFF7936));
        colors.put(SkillVfxProfile.Tone.FROST, dust(0x84E2FF));
        colors.put(SkillVfxProfile.Tone.POISON, dust(0x83CB4D));
        colors.put(SkillVfxProfile.Tone.BLOOD, dust(0xFF5057));
        colors.put(SkillVfxProfile.Tone.ARCANE, dust(0xB98EFF));
        colors.put(SkillVfxProfile.Tone.LIGHT, dust(0x80E6AA));
        colors.put(SkillVfxProfile.Tone.WATER, dust(0x5CE0D8));
    }

    void cast(String skillId, Location origin, double range, double arcDegrees, Location target) {
        SkillVfxProfile profile = profiles.get(skillId);
        if (profile == null) return;
        switch (profile.shape()) {
            case ARC -> arc(origin, range, arcDegrees, position -> point(position, profile));
            case RING -> ring(origin, range, profile);
            case LINE -> line(origin, endpoint(origin, range, target), profile);
            case LINK -> context(skillId, origin, target);
            case SELF -> self(origin, profile);
        }
        if (profile.shape() != SkillVfxProfile.Shape.LINK) playCastSound(skillId, origin, profile);
    }

    void guardCut(Player caster, Location origin, double range, double arcDegrees, Set<UUID> customViewers) {
        SkillVfxProfile profile = profiles.get(GUARD_CUT);
        if (profile == null) return;
        var vanillaViewers = origin.getWorld().getNearbyPlayers(origin, 24.0,
                viewer -> !customViewers.contains(viewer.getUniqueId()) && viewer.canSee(caster));
        if (!vanillaViewers.isEmpty()) {
            Particle.DustOptions color = colors.get(profile.tone());
            arc(origin, range, arcDegrees, position -> {
                for (Player viewer : vanillaViewers) viewer.spawnParticle(Particle.DUST, position, 1, color);
            });
        }
        playCastSound(GUARD_CUT, origin, profile);
    }

    void projectileLaunch(String skillId, Location origin) {
        SkillVfxProfile profile = profiles.get(skillId);
        if (profile == null) return;
        line(origin, endpoint(origin, 2.2, null), profile);
        playCastSound(skillId, origin, profile);
    }

    void impact(String skillId, Location point) {
        SkillVfxProfile profile = profiles.get(skillId);
        if (profile == null) return;
        point.getWorld().spawnParticle(accent(profile.tone()), point, 6, 0.18, 0.23, 0.18, 0.025);
    }

    public void context(String skillId, Location origin, Location target) {
        SkillVfxProfile profile = profiles.get(skillId);
        if (profile == null) return;
        if (target == null || !target.getWorld().equals(origin.getWorld())
                || target.distanceSquared(origin) < 0.09
                || target.distanceSquared(origin) > MAX_LINK_RANGE * MAX_LINK_RANGE) {
            self(origin, profile);
        } else {
            line(origin, target, profile);
            impact(skillId, target);
        }
        playCastSound(skillId, origin, profile);
    }

    public void sampleProgress(Location origin, Location target) {
        SkillVfxProfile profile = profiles.get(SAMPLE);
        if (profile != null) line(origin, target, profile);
    }

    public void sampleStart(Location origin, Location target) {
        SkillVfxProfile profile = profiles.get(SAMPLE);
        if (profile == null) return;
        line(origin, target, profile);
        playCastSound(SAMPLE, origin, profile);
    }

    private static void arc(Location origin, double range, double arcDegrees, Consumer<Location> emit) {
        double radius = Math.min(range, 5.0);
        double aimX = origin.getDirection().getX();
        double aimZ = origin.getDirection().getZ();
        double bearing = Math.atan2(aimZ, aimX);
        double half = Math.toRadians(Math.min(180.0, arcDegrees) / 2.0);
        for (int step = 0; step <= LINE_STEPS; step++) {
            double direction = bearing - half + 2.0 * half * step / LINE_STEPS;
            emit.accept(origin.clone().add(radius * Math.cos(direction), 0, radius * Math.sin(direction)));
        }
    }

    private void ring(Location origin, double range, SkillVfxProfile profile) {
        double radius = Math.max(0.7, Math.min(range, 6.0));
        for (int step = 0; step < RING_STEPS; step++) {
            double angle = 2.0 * Math.PI * step / RING_STEPS;
            point(origin.clone().add(radius * Math.cos(angle), -0.85, radius * Math.sin(angle)), profile);
        }
    }

    private void line(Location origin, Location target, SkillVfxProfile profile) {
        Vector path = target.toVector().subtract(origin.toVector());
        int count = Math.clamp((int) Math.ceil(path.length() * 2), 3, LINE_STEPS);
        for (int step = 1; step <= count; step++) {
            point(origin.clone().add(path.clone().multiply((double) step / count)), profile);
        }
    }

    private void self(Location origin, SkillVfxProfile profile) {
        ring(origin, 0.8, profile);
        origin.getWorld().spawnParticle(accent(profile.tone()), origin, 5, 0.25, 0.3, 0.25, 0.015);
    }

    private void point(Location location, SkillVfxProfile profile) {
        location.getWorld().spawnParticle(Particle.DUST, location, 1, 0, 0, 0, 0, colors.get(profile.tone()));
    }

    private static Location endpoint(Location origin, double range, Location target) {
        if (target != null && target.getWorld().equals(origin.getWorld())
                && target.distanceSquared(origin) <= range * range) {
            return target;
        }
        return origin.clone().add(origin.getDirection().multiply(Math.clamp(range, 0.0, 24.0)));
    }

    private static Particle.DustOptions dust(int rgb) {
        return new Particle.DustOptions(Color.fromRGB(rgb), 0.85f);
    }

    private static Particle accent(SkillVfxProfile.Tone tone) {
        return switch (tone) {
            case FROST -> Particle.SNOWFLAKE;
            case FIRE -> Particle.SMALL_FLAME;
            case POISON -> Particle.SPORE_BLOSSOM_AIR;
            case EARTH -> Particle.DUST_PLUME;
            case ARCANE -> Particle.GLOW;
            case LIGHT -> Particle.COMPOSTER;
            case WATER -> Particle.SPLASH;
            default -> Particle.CRIT;
        };
    }

    private static void playCastSound(String skillId, Location origin, SkillVfxProfile profile) {
        Sound sound = switch (skillId) {
            case "ws.basic.bow.v1", "ws.bow.pin_shot.v1", "ws.bow.barbed_rain.v1",
                    "ws.bow.piercing_lane.v1", "ws.bow.rescue_flare.v1" -> Sound.ENTITY_ARROW_SHOOT;
            case "ws.basic.crossbow.v1", "ws.crossbow.breach_bolt.v1", "ws.crossbow.magazine_volley.v1",
                    "ws.crossbow.suppressive_bolt.v1" -> Sound.ITEM_CROSSBOW_SHOOT;
            case "ws.crossbow.snap_reload.v1" -> Sound.ITEM_CROSSBOW_LOADING_END;
            case "ws.trident.cast_recall.v1" -> Sound.ITEM_TRIDENT_THROW;
            case FIELD_REPAIR -> Sound.BLOCK_ANVIL_USE;
            case AMMO_SHARE -> Sound.ITEM_ARMOR_EQUIP_IRON;
            case SAMPLE -> Sound.BLOCK_AMETHYST_BLOCK_CHIME;
            default -> switch (profile.tone()) {
                case STEEL, BLOOD -> Sound.ENTITY_PLAYER_ATTACK_SWEEP;
                case EARTH -> Sound.BLOCK_STONE_HIT;
                case AMBER, ARCANE -> Sound.BLOCK_AMETHYST_BLOCK_RESONATE;
                case FIRE -> Sound.ITEM_FIRECHARGE_USE;
                case FROST -> Sound.BLOCK_GLASS_HIT;
                case POISON -> Sound.ENTITY_SPIDER_HURT;
                case LIGHT -> Sound.BLOCK_NOTE_BLOCK_CHIME;
                case WATER -> Sound.ITEM_TRIDENT_THROW;
            };
        };
        origin.getWorld().playSound(origin, sound, 0.7f, 1.1f);
    }
}
