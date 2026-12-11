package com.lsc.corp.wsplugin.ui;

import static java.util.Map.entry;

import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/** The field kit's text palette for UI drawn on top of the playfield. */
public final class HudTheme {
    public static final TextColor PARCHMENT = TextColor.color(0xE4D4AF);
    public static final TextColor AMBER = TextColor.color(0xE3A649);
    public static final TextColor PEWTER = TextColor.color(0xACA99A);
    public static final TextColor DANGER = TextColor.color(0xF1917D);
    public static final TextColor SUCCESS = TextColor.color(0xBBD698);
    public static final TextColor WALNUT = TextColor.color(0x352820);
    public static final TextColor BROWN_INK = TextColor.color(0x795840);

    private static final LegacyComponentSerializer BOSS_TITLE = LegacyComponentSerializer.builder()
            .hexColors().useUnusualXRepeatedCharacterHexFormat().build();
    private static final Map<NamedTextColor, TextColor> FEEDBACK_COLORS = Map.ofEntries(
            entry(NamedTextColor.YELLOW, AMBER), entry(NamedTextColor.GOLD, AMBER),
            entry(NamedTextColor.RED, DANGER), entry(NamedTextColor.DARK_RED, DANGER),
            entry(NamedTextColor.GREEN, SUCCESS), entry(NamedTextColor.DARK_GREEN, SUCCESS),
            entry(NamedTextColor.GRAY, PEWTER), entry(NamedTextColor.DARK_GRAY, PEWTER),
            entry(NamedTextColor.WHITE, PARCHMENT), entry(NamedTextColor.AQUA, PARCHMENT),
            entry(NamedTextColor.DARK_AQUA, PARCHMENT));

    private HudTheme() {
    }

    static Component feedback(Component message) {
        // Image glyph messages carry their own colors.
        if (message.font() != null || !(message.color() instanceof NamedTextColor color)) return message;
        return message.color(FEEDBACK_COLORS.getOrDefault(color, color));
    }

    public static String bossTitle(String heading, TextColor accent, String detail) {
        var title = Component.text().append(Component.text(heading, accent));
        if (!detail.isEmpty()) {
            title.append(Component.text("  ·  ", PEWTER));
            title.append(Component.text(detail, PARCHMENT));
        }
        return BOSS_TITLE.serialize(title.build());
    }
}
