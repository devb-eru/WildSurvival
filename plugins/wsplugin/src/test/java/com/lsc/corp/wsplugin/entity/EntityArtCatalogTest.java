package com.lsc.corp.wsplugin.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EntityArtCatalogTest {
    private static EntityArtCatalog catalog() throws Exception {
        return EntityArtCatalog.load(EntityArtCatalogTest.class.getResourceAsStream("/entity/entity-rigs.json.gz"));
    }

    @Test
    void packedCatalogCoversSharedRigsHowlerAndGlyphVariants() throws Exception {
        EntityArtCatalog catalog = catalog();
        assertEquals(13, catalog.glyphs().size());
        assertEquals(Set.of("PHYSICAL", "STATUS"), catalog.entityGlyphs().get("EN-D15-01").keySet());
        assertEquals(catalog.entityGlyphs().get("EN-D28-E01"), catalog.entityGlyphs().get("EN-D49-E01"));
        assertEquals(catalog.entities().get("EN-D12-02"), catalog.entities().get("EN-D31-01"));
        assertEquals(catalog.entities().get("EN-D12-02"), catalog.entities().get("MUT_BREAK_SHELL"));
        var howler = catalog.models().get(catalog.entities().get("EN-D17-01").getFirst());
        assertEquals(15, howler.clips().size());
        assertFalse(catalog.models().containsKey("player-downed-pose-study"));
    }

    @Test
    void storyModesPreserveMotionAndHoldTerminatesAtLastFrame() throws Exception {
        EntityArtCatalog catalog = catalog();
        var full = catalog.models().get("story-boss-damage-full");
        var reduced = catalog.models().get("story-boss-damage-reduced");
        var fracture = full.clips().get("fracture");
        assertEquals(full.parts().size(), reduced.parts().size());
        assertTrue(Arrays.deepEquals(fracture.frames(), reduced.clips().get("fracture").frames()));
        assertFalse(Arrays.deepEquals(fracture.at(0), fracture.at(fracture.ticks())));
        assertTrue(Arrays.deepEquals(fracture.at(fracture.ticks()), fracture.at(fracture.ticks() + 10)));
    }

    @Test
    void actionCuesOnlyPlayClipsOnTheBoundRig() {
        assertEquals("heavy_channel", TelegraphArt.resolve("ed50_heavy_channel", Set.of("heavy_channel")));
        assertNull(TelegraphArt.resolve("ed50_heavy_channel", Set.of("wall_cling")));
        assertNull(TelegraphArt.resolve("b20_core_unsplice", Set.of("core_unsplice_open_channel")));
    }
}
