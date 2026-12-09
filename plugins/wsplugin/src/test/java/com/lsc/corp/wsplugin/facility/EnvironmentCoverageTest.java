package com.lsc.corp.wsplugin.facility;

import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class EnvironmentCoverageTest {
    @Test
    void scansWholeBorderBeyondTheOldWidthLimitWithoutRepeatedCoordinates() {
        var bounds = new EnvironmentCoverage.Bounds(-13, 136, -225, 678);
        var cursor = new EnvironmentCoverage.ChunkCursor(bounds, 0, 37);
        var visited = new HashSet<EnvironmentCoverage.ChunkPosition>();
        assertEquals(new EnvironmentCoverage.ChunkPosition(0, 37), cursor.next());
        visited.add(new EnvironmentCoverage.ChunkPosition(0, 37));
        EnvironmentCoverage.ChunkPosition next;
        while ((next = cursor.next()) != null) {
            assertTrue(bounds.contains(next));
            assertTrue(visited.add(next));
        }
        assertEquals(bounds.chunkCount(), visited.size());
    }
}
