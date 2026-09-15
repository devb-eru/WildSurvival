package com.lsc.corp.wsplugin.player;

import java.util.Map;

final class SkillLoadoutPolicy {
    private SkillLoadoutPolicy() {}

    static <T> T lookup(Map<String, T> values, String id) {
        return id == null ? null : values.get(id);
    }
}
