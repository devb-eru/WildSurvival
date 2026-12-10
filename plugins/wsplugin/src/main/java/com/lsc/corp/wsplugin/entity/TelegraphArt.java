package com.lsc.corp.wsplugin.entity;

import java.util.Map;
import java.util.Set;

/** Animation cues for timed actions already scheduled by the existing combat runners. */
final class TelegraphArt {
    private static final Map<String, String> CLIP_BY_ACTION = Map.ofEntries(
            Map.entry("ed20_reverse_carapace", "reverse_carapace"),
            Map.entry("ed20_rescuer_charge", "rescuer_charge_brace"),
            Map.entry("ed50_purify_drain", "attach_to_purifier"),
            Map.entry("ed50_parasite_leap", "parasite_leap_telegraph"),
            Map.entry("ed50_heavy_channel", "heavy_channel"),
            Map.entry("ed50_suture_break", "suture_ready"),
            Map.entry("ed50_phase_reset", "phase_reset"),
            Map.entry("ed50_boss_echo", "reveal_echo"),
            Map.entry("ed50_calibration_intrude", "stake_channel"),
            Map.entry("b20_tissue_sweep", "parry_spines_telegraph"),
            Map.entry("b20_final_suture", "suture_lock"),
            Map.entry("b30_mutation_shift", "mutation_shift"),
            Map.entry("b30_feed_line", "feeding_shell_cycle"),
            Map.entry("b30_final_feed", "feeding_shell_cycle"),
            Map.entry("b40_fracture_slam", "phase_armor_reconfigure"),
            Map.entry("f50_fracture_channel", "fracture_channel"));

    private TelegraphArt() {}

    static String resolve(String action, Set<String> available) {
        String named = CLIP_BY_ACTION.getOrDefault(action, action);
        return available.contains(named) ? named : null;
    }
}
