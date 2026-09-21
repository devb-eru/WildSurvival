package com.lsc.corp.wsplugin.boss;

public final class BossPatternPolicy {
    public static final long PHASE_TRANSITION_MILLIS = 2_500L;
    public static final long RESUME_SYNC_MILLIS = 3_000L;
    public static final double LINE_HALF_WIDTH = 1.75;

    private BossPatternPolicy() { }

    public static boolean inCone(double originX, double originZ, double facingX, double facingZ,
                                 double targetX, double targetZ, double range, double degrees) {
        double dx = targetX - originX;
        double dz = targetZ - originZ;
        double distanceSquared = dx * dx + dz * dz;
        if (distanceSquared > range * range) return false;
        if (distanceSquared < 0.0001) return true;
        double facingLength = Math.sqrt(facingX * facingX + facingZ * facingZ);
        if (facingLength < 0.0001) return false;
        double dot = (dx * facingX + dz * facingZ) / (Math.sqrt(distanceSquared) * facingLength);
        return dot >= Math.cos(Math.toRadians(degrees / 2.0));
    }

    public static boolean inLine(double originX, double originZ, double directionX, double directionZ,
                                 double targetX, double targetZ, double length, double halfWidth) {
        double directionLength = Math.sqrt(directionX * directionX + directionZ * directionZ);
        if (directionLength < 0.0001) return false;
        double nx = directionX / directionLength;
        double nz = directionZ / directionLength;
        double dx = targetX - originX;
        double dz = targetZ - originZ;
        double forward = dx * nx + dz * nz;
        if (forward < 0.0 || forward > length) return false;
        double side = Math.abs(dx * -nz + dz * nx);
        return side <= halfWidth;
    }

    public static boolean inRing(double centerX, double centerZ, double targetX, double targetZ,
                                 double innerRadius, double outerRadius) {
        double dx = targetX - centerX;
        double dz = targetZ - centerZ;
        double squared = dx * dx + dz * dz;
        return squared >= innerRadius * innerRadius && squared <= outerRadius * outerRadius;
    }

    public static boolean inQuadrant(double centerX, double centerZ, double targetX, double targetZ,
                                     int quadrant) {
        boolean east = targetX >= centerX;
        boolean south = targetZ >= centerZ;
        return switch (Math.floorMod(quadrant, 4)) {
            case 0 -> east && !south;
            case 1 -> east && south;
            case 2 -> !east && south;
            default -> !east && !south;
        };
    }

    public static boolean outsideRecoveryRadius(double centerX, double centerZ, double targetX,
                                                double targetZ, double recoveryRadius) {
        double dx = targetX - centerX;
        double dz = targetZ - centerZ;
        return dx * dx + dz * dz > recoveryRadius * recoveryRadius;
    }
}
