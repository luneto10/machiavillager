package io.github.luneto10.machiavillager.domain.perception;

/**
 * Compass words for the facts. Minecraft: +x is east and +z is south, so north is -z. Pure Java: no Minecraft
 * imports.
 */
public final class Compass {
    private static final String[] POINTS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final double SECTOR_DEGREES = 45.0;
    private static final String HERE = "here";

    private Compass() {}

    /** The 8-way word from one point to another, or "here" when they are the same point. */
    public static String direction(int fromX, int fromZ, int toX, int toZ) {
        int dx = toX - fromX;
        int dz = toZ - fromZ;
        if (dx == 0 && dz == 0) {
            return HERE;
        }
        // Degrees clockwise from north: atan2 takes east first, and north is -z.
        double degrees = (Math.toDegrees(Math.atan2(dx, -dz)) + 360.0) % 360.0;
        long sector = Math.round(degrees / SECTOR_DEGREES) % POINTS.length;
        return POINTS[(int) sector];
    }

    /** Whole blocks in a straight line across the ground. */
    public static long blocks(int fromX, int fromZ, int toX, int toZ) {
        return Math.round(Math.hypot(toX - fromX, toZ - fromZ));
    }

    /** "about 212 blocks NE", the distance and the way to it. */
    public static String phrase(int fromX, int fromZ, int toX, int toZ) {
        return "about " + blocks(fromX, fromZ, toX, toZ) + " blocks " + direction(fromX, fromZ, toX, toZ);
    }

    /** "x=-1569 z=-334, about 212 blocks NE": where a place is, and how far and which way from the origin. */
    public static String describe(int fromX, int fromZ, int toX, int toZ) {
        return "x=" + toX + " z=" + toZ + ", " + phrase(fromX, fromZ, toX, toZ);
    }
}
