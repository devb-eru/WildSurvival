package com.lsc.corp.wsplugin.combat;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog.SkillEntry;

record SkillVfxProfile(Shape shape, Tone tone) {
    enum Shape { ARC, RING, LINE, LINK, SELF }

    enum Tone { STEEL, EARTH, AMBER, FIRE, FROST, POISON, BLOOD, ARCANE, LIGHT, WATER }

    static SkillVfxProfile from(SkillEntry skill) {
        return new SkillVfxProfile(shape(skill), tone(skill));
    }

    private static Shape shape(SkillEntry skill) {
        return switch (skill.id()) {
            case SkillVfx.RESCUE, SkillVfx.SAMPLE, SkillVfx.AMMO_SHARE,
                    "ws.common.threat_ping.v1", "ws.common.break_call.v1", "ws.common.rescue_line.v1",
                    "ws.sword.focused_duel.v1" -> Shape.LINK;
            case SkillVfx.FIELD_REPAIR, "ws.common.field_bandage.v1", "ws.common.quick_purify.v1",
                    "ws.common.ap_stim.v1", "ws.common.control_break.v1", "ws.crossbow.snap_reload.v1",
                    "ws.unarmed.centered_stance.v1" -> Shape.SELF;
            case "ws.staff.purifying_field.v1", "ws.unarmed.guard_intercept.v1",
                    "ws.common.emergency_cover.v1", "ws.common.shared_breath.v1" -> Shape.RING;
            case "ws.trident.cast_recall.v1", "ws.common.guard_step.v1",
                    "ws.pickaxe.fault_line.v1", "ws.dagger.fading_feint.v1" -> Shape.LINE;
            default -> switch (skill.weaponClass()) {
                case "BOW", "CROSSBOW", "STAFF" -> skill.arcDegrees() >= 359.0 ? Shape.RING : Shape.LINE;
                default -> skill.arcDegrees() >= 359.0 ? Shape.RING : Shape.ARC;
            };
        };
    }

    private static Tone tone(SkillEntry skill) {
        return switch (skill.id()) {
            case SkillVfx.GUARD_CUT -> Tone.BLOOD;
            case SkillVfx.RESCUE, "ws.common.rescue_line.v1", "ws.common.quick_purify.v1" -> Tone.LIGHT;
            case SkillVfx.FIELD_REPAIR, SkillVfx.AMMO_SHARE, "ws.common.ap_stim.v1",
                    "ws.common.threat_ping.v1" -> Tone.AMBER;
            case SkillVfx.SAMPLE, "ws.common.control_break.v1" -> Tone.ARCANE;
            case "ws.common.emergency_cover.v1", "ws.common.break_call.v1" -> Tone.EARTH;
            default -> switch (skill.effect()) {
                case "BURN" -> Tone.FIRE;
                case "POISON" -> Tone.POISON;
                case "ROOT", "SLOW" -> Tone.FROST;
                case "BLEED" -> Tone.BLOOD;
                case "HEAL", "CLEANSE" -> Tone.LIGHT;
                case "MARK" -> Tone.AMBER;
                default -> switch (skill.weaponClass()) {
                    case "AXE", "MACE", "PICKAXE" -> Tone.EARTH;
                    case "BOW", "CROSSBOW" -> Tone.AMBER;
                    case "TRIDENT" -> Tone.WATER;
                    case "STAFF" -> Tone.ARCANE;
                    default -> Tone.STEEL;
                };
            };
        };
    }
}
