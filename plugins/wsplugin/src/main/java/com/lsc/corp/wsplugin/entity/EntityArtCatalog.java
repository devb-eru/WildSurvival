package com.lsc.corp.wsplugin.entity;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

record EntityArtCatalog(Map<String, Rig> models, Map<String, List<String>> entities,
                        Map<String, String> glyphs, Map<String, Map<String, String>> entityGlyphs) {
    record Rig(List<Part> parts, Map<String, Clip> clips) {}
    record Part(String item, float[] rest) {}

    record Clip(String loop, int ticks, float[][][] frames) {
        float[][] at(long elapsed) {
            long offset = "loop".equals(loop) ? elapsed % Math.max(1, ticks) : Math.min(ticks, elapsed);
            return frames[(int) offset];
        }
    }

    static EntityArtCatalog load(InputStream source) throws IOException {
        if (source == null) throw new IOException("Entity art catalog is missing");
        try (var reader = new InputStreamReader(new GZIPInputStream(source), StandardCharsets.UTF_8)) {
            EntityArtCatalog catalog = new Gson().fromJson(reader, EntityArtCatalog.class);
            if (catalog == null) throw new IOException("Entity art catalog is empty");
            catalog.validate();
            return catalog;
        }
    }

    private void validate() throws IOException {
        if (models == null || models.isEmpty() || entities == null || glyphs == null || entityGlyphs == null) {
            throw new IOException("Entity art catalog has missing sections");
        }
        for (var entry : models.entrySet()) {
            Rig rig = entry.getValue();
            if (rig == null || rig.parts == null || rig.parts.isEmpty() || rig.clips == null) {
                throw new IOException("Broken rig: " + entry.getKey());
            }
            for (Part part : rig.parts) {
                if (part.item == null || (!part.item.startsWith("wildsurvival:entity/")
                        && !part.item.startsWith("wildsurvival:world/"))) {
                    throw new IOException("Broken part key: " + entry.getKey());
                }
                validateMatrix(part.rest);
            }
            for (Clip clip : rig.clips.values()) {
                if (clip.loop == null || clip.ticks < 1 || clip.frames == null || clip.frames.length != clip.ticks + 1) {
                    throw new IOException("Broken clip: " + entry.getKey());
                }
                for (float[][] frame : clip.frames) {
                    if (frame.length != rig.parts.size()) throw new IOException("Wrong part count: " + entry.getKey());
                    for (float[] matrix : frame) validateMatrix(matrix);
                }
            }
        }
        for (var entry : entities.entrySet()) {
            if (entry.getValue().isEmpty() || !models.keySet().containsAll(entry.getValue())) {
                throw new IOException("Unknown rig for " + entry.getKey());
            }
        }
        for (var entry : entityGlyphs.entrySet()) {
            if (!glyphs.keySet().containsAll(entry.getValue().values())) {
                throw new IOException("Unknown glyph for " + entry.getKey());
            }
        }
    }

    private static void validateMatrix(float[] matrix) throws IOException {
        if (matrix == null || matrix.length != 16) throw new IOException("Broken display matrix");
        for (float value : matrix) {
            if (!Float.isFinite(value)) throw new IOException("Nonfinite display matrix");
        }
    }
}
