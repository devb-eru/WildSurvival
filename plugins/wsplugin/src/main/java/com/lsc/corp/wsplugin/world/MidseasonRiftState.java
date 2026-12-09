package com.lsc.corp.wsplugin.world;

import java.util.LinkedHashMap;
import java.util.Map;

public final class MidseasonRiftState {
    public String world;
    public int openedDay;
    public Map<String, Site> sites = new LinkedHashMap<>();

    public static final class Site {
        public int x;
        public int y;
        public int z;
        public String markerUuid;
        public boolean stabilized;
    }
}
