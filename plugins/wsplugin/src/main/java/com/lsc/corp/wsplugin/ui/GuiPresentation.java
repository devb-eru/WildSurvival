package com.lsc.corp.wsplugin.ui;

import java.util.Objects;
import java.util.function.Predicate;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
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
            return Bukkit.createInventory(holder, 54, vanillaTitle);
        }
        return Bukkit.createInventory(holder, 54, themedTitle(screen));
    }

    static Component themedTitle(Screen screen) {
        String panel = MOVE_TO_PANEL_EDGE + screen.backgroundGlyph + RESTORE_TITLE_POSITION;
        return Component.text()
                .append(Component.text(panel, NamedTextColor.WHITE).font(GUI_FONT))
                .append(Component.text(screen.title, TITLE_INK))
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
        PLAYER_MENU('\uE000', "플레이어 메뉴"),
        ITEM_CODEX('\uE001', "아이템 도감"),
        CRAFT('\uE002', "제작");

        private final char backgroundGlyph;
        private final String title;

        Screen(char backgroundGlyph, String title) {
            this.backgroundGlyph = backgroundGlyph;
            this.title = title;
        }
    }
}
