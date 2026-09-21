package com.lsc.corp.wsplugin.world;

import com.lsc.corp.wsplugin.content.ProductionContentCatalog;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ResourceNodePolicy {
    private static final Pattern NUMBER = Pattern.compile("(\\d+)");
    private static final Map<String, String> RESOURCE_IDS = Map.ofEntries(
            Map.entry("목재", "WSR-WOOD"), Map.entry("섬유", "WSR-FIBER"),
            Map.entry("배급", "WSR-RATION"), Map.entry("석재", "WSR-STONE"),
            Map.entry("연료", "WSR-COAL"), Map.entry("철", "WSR-IRON"),
            Map.entry("구리", "WSR-COPPER"), Map.entry("회로", "WSR-REDSTONE"),
            Map.entry("자수정", "WSR-AMETHYST"), Map.entry("결정", "WSR-MAGIC_CRYSTAL"),
            Map.entry("가죽", "WSR-LEATHER"), Map.entry("조직", "WSR-TISSUE"),
            Map.entry("변이", "WSR-MUTATION_SHARD"));

    private ResourceNodePolicy() { }

    public static List<ProductionContentCatalog.EventEntry> eligible(
            Map<String, ProductionContentCatalog.EventEntry> events, int day) {
        return events.values().stream().filter(event -> "RESOURCE_NODE".equals(event.kind()))
                .filter(event -> inRange(text(event, "dayRange"), day))
                .sorted(Comparator.comparing(ProductionContentCatalog.EventEntry::id)).toList();
    }

    public static ProductionContentCatalog.EventEntry select(
            Map<String, ProductionContentCatalog.EventEntry> events, int day, long seed) {
        List<ProductionContentCatalog.EventEntry> eligible = eligible(events, day);
        if (eligible.isEmpty()) return null;
        int index = (int) Math.floorMod(seed + day * 31L, eligible.size());
        return eligible.get(index);
    }

    public static Map<String, Integer> capacity(String text) {
        Map<String, Integer> result = new LinkedHashMap<>();
        if (text == null) return result;
        for (String part : text.split(",")) {
            Matcher amount = NUMBER.matcher(part);
            if (!amount.find()) continue;
            for (Map.Entry<String, String> entry : RESOURCE_IDS.entrySet()) {
                if (part.contains(entry.getKey())) {
                    result.merge(entry.getValue(), Integer.parseInt(amount.group(1)), Integer::sum);
                    break;
                }
            }
        }
        return result;
    }

    public static int interactions(String text) {
        Matcher matcher = NUMBER.matcher(text == null ? "" : text);
        return matcher.find() ? Math.max(1, Integer.parseInt(matcher.group(1))) : 3;
    }

    public static long expirationMillis(String text) {
        Matcher matcher = NUMBER.matcher(text == null ? "" : text);
        return (matcher.find() ? Math.max(1, Integer.parseInt(matcher.group(1))) : 7) * 60_000L;
    }

    static String text(ProductionContentCatalog.EventEntry event, String key) {
        return event.payload() != null && event.payload().has(key) ? event.payload().get(key).getAsString() : "";
    }

    private static boolean inRange(String range, int day) {
        List<Integer> numbers = new ArrayList<>();
        Matcher matcher = NUMBER.matcher(range == null ? "" : range);
        while (matcher.find()) numbers.add(Integer.parseInt(matcher.group(1)));
        if (numbers.isEmpty()) return false;
        int minimum = numbers.getFirst();
        int maximum = numbers.size() > 1 ? numbers.get(1) : minimum;
        return day >= minimum && day <= maximum;
    }
}
