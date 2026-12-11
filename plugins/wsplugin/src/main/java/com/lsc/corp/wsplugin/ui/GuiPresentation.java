package com.lsc.corp.wsplugin.ui;

import java.util.Objects;
import java.util.function.Predicate;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/** Renders the server's GUI pack for players who have finished loading it. */
public final class GuiPresentation {
    private static final Key GUI_FONT = Key.key("wildsurvival", "gui");
    private static final TextColor TITLE_INK = TextColor.color(0x352820);
    private static final String MOVE_TO_PANEL_EDGE = "\uE010";
    private static final String RESTORE_TITLE_POSITION = "\uE011";
    private static final String WORLD_ATLAS_PREFIX = "world:";

    private final Predicate<Player> packLoaded;

    public GuiPresentation(Predicate<Player> packLoaded) {
        this.packLoaded = Objects.requireNonNull(packLoaded);
    }

    public Inventory createInventory(Player viewer, InventoryHolder holder, Screen screen, String vanillaTitle) {
        if (!packLoaded.test(viewer)) {
            return Bukkit.createInventory(holder, screen.slots, vanillaTitle);
        }
        return Bukkit.createInventory(holder, screen.slots, themedTitle(screen, vanillaTitle));
    }

    static Component themedTitle(Screen screen, String vanillaTitle) {
        String title = screen.title == null ? ChatColor.stripColor(vanillaTitle) : screen.title;
        String panel = MOVE_TO_PANEL_EDGE + screen.backgroundGlyph + RESTORE_TITLE_POSITION;
        return Component.text()
                .append(Component.text(panel, NamedTextColor.WHITE).font(GUI_FONT))
                .append(Component.text(title, TITLE_INK))
                .build();
    }

    /** Decorates a menu control or preview while keeping the supplied item and its data intact. */
    public ItemStack icon(Player viewer, ItemStack vanillaItem, String glyph) {
        if (!packLoaded.test(viewer)) {
            return vanillaItem;
        }
        ItemStack decorated = vanillaItem.clone();
        decorated.editMeta(meta -> meta.setItemModel(modelKey(glyph)));
        return decorated;
    }

    public void setIcon(Player viewer, Inventory inventory, int slot, ItemStack vanillaItem, String glyph) {
        inventory.setItem(slot, icon(viewer, vanillaItem, glyph));
    }

    /** Adds the shared Story or Final symbol to a player-facing message once the pack has loaded. */
    public Component notice(Player viewer, Notice notice, Component message) {
        if (!packLoaded.test(viewer)) return message;
        return Component.text()
                .append(Component.text(notice.glyph, NamedTextColor.WHITE).font(GUI_FONT))
                .append(Component.space())
                .append(message)
                .build();
    }

    public enum Notice {
        STORY_SCENE('\uE100'),
        FINAL_COMPLETE('\uE101');

        private final char glyph;

        Notice(char glyph) {
            this.glyph = glyph;
        }
    }

    static NamespacedKey modelKey(String glyph) {
        String folder = "gui/";
        if (glyph.startsWith(WORLD_ATLAS_PREFIX)) {
            return new NamespacedKey("wildsurvival", folder + "world/" + glyph.substring(WORLD_ATLAS_PREFIX.length()));
        }
        return new NamespacedKey("wildsurvival", folder + glyph);
    }

    public enum Screen {
        PLAYER_MENU('\uE000', 6, "플레이어 메뉴"),
        ITEM_CODEX('\uE001', 6, "아이템 도감"),
        CRAFT('\uE002', 6, "제작"),
        SEASON_SETUP('\uE020', 6),
        SEASON_LOBBY('\uE021', 3),
        SETTINGS('\uE022', 3, "설정"),
        PARTY_AMMO('\uE023', 6),
        STAT_ALLOCATION('\uE024', 6),
        EQUIPMENT('\uE025', 6, "장비"),
        SKILL_LOADOUT('\uE026', 6),
        AUGMENT_SILVER('\uE027', 3),
        AUGMENT_GOLD('\uE028', 3),
        AUGMENT_PRISM('\uE029', 3),
        AUGMENT_PARTY('\uE02A', 3),
        AUGMENT_OWNED('\uE02B', 6),
        CRAFT_UNLOCK('\uE02C', 3),
        RAW_NORMALIZATION('\uE02D', 4),
        SHARED_LEDGER('\uE02E', 6),
        BOSS_LOOT_VOTE('\uE02F', 3),
        GRAVE('\uE030', 6),
        REVIVAL_RITUAL('\uE031', 3),
        FACILITY('\uE032', 6),
        FACILITY_CLINIC('\uE033', 6),
        FACILITY_OBSERVATORY('\uE034', 6),
        FACILITY_SURVIVAL_BENCH('\uE035', 6),
        FACILITY_TRAINING('\uE036', 6),
        FACILITY_REBUILD_OBSERVATION('\uE037', 6),
        FACILITY_CRAFTING('\uE038', 6),
        FACILITY_STORAGE('\uE039', 1),
        PORTABLE_ANALYZER('\uE03A', 3),
        REBUILD_LOCKED('\uE03B', 6),
        REBUILD_OBSERVATION('\uE03C', 6),
        REBUILD_SAMPLE('\uE03D', 6),
        REBUILD_FRAME('\uE03E', 6),
        REBUILD_POWER('\uE03F', 6),
        REBUILD_LENS('\uE040', 6),
        REBUILD_PURIFIER('\uE041', 6),
        REBUILD_STAKE('\uE042', 6),
        FINAL('\uE043', 6),
        DISCOVERY('\uE044', 6),
        MUTATION_SAMPLES('\uE045', 3),
        STORY_LOG('\uE046', 6),
        RESEARCH('\uE047', 6),
        TEST_LAB('\uE048', 6),
        STATUS_OBSERVATION('\uE049', 6),
        REBUILD_SCAN('\uE04A', 6);

        private final char backgroundGlyph;
        private final int slots;
        private final String title;

        Screen(char backgroundGlyph, int rows) {
            this(backgroundGlyph, rows, null);
        }

        Screen(char backgroundGlyph, int rows, String title) {
            this.backgroundGlyph = backgroundGlyph;
            this.slots = rows * 9;
            this.title = title;
        }
    }
}
