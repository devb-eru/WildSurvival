package com.lsc.corp.wsplugin.facility;

import com.lsc.corp.wsplugin.facility.StakeGeometry.Direction;
import com.lsc.corp.wsplugin.facility.StakeGeometry.Point;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class StakeGeometryTest {
    private final ReconstructionPolicy.Stakes limits = ReconstructionPolicy.standard().stakes();
    private final Point lens = new Point(0, 64, 0);
    private final List<Direction> order = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);

    @Test
    void findsACombinationBeyondTheClosestIndividuallyLegalCandidates() {
        Point clearNorth = new Point(0, 64, -26);
        Point east = new Point(16, 64, -6);
        Point south = new Point(0, 64, 17);
        List<Point> points = List.of(
                new Point(6, 64, -15), new Point(6, 64, -16), new Point(7, 64, -17),
                new Point(7, 64, -18), new Point(7, 64, -19), clearNorth, east, south);
        var plan = StakeGeometry.select(lens, order, points, Map.of(), limits, false);
        assertNotNull(plan);
        assertEquals(clearNorth, plan.physical().get(Direction.NORTH));
        assertEquals(east, plan.physical().get(Direction.EAST));
        assertTrue(plan.missing().isEmpty());
        assertFalse(StakeGeometry.withinSector(lens, new Point(0, 77, -20), Direction.NORTH, limits));
    }

    @Test
    void reorientsBeforeMarkingMissingDirections() {
        Point retained = new Point(0, 64, -28);
        Point east = new Point(18, 64, 0);
        Point west = new Point(-16, 64, 0);
        var plan = StakeGeometry.select(lens, order, List.of(retained, east, west),
                Map.of(Direction.NORTH, retained), limits, false);
        assertNotNull(plan);
        assertEquals(Map.of(Direction.NORTH, retained, Direction.EAST, east, Direction.WEST, west), plan.physical());
        assertTrue(plan.missing().isEmpty());
    }

    @Test
    void incompleteSurveyDoesNotAuthorizeTemporaryObservationPoints() {
        Point north = new Point(0, 61, -16);
        Point west = new Point(-21, 64, 0);
        assertNull(StakeGeometry.select(lens, order, List.of(north, west), Map.of(Direction.WEST, west), limits, false));
        var surveyed = StakeGeometry.select(lens, order, List.of(north, west), Map.of(Direction.WEST, west), limits, true);
        assertNotNull(surveyed);
        assertEquals(List.of(Direction.EAST), surveyed.missing());
        assertEquals(west, surveyed.physical().get(Direction.WEST));
    }
}
