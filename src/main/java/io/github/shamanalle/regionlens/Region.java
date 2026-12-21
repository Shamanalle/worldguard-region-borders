package io.github.shamanalle.regionlens;

/** WorldGuard stores both corners inclusively. Drawing uses the outside faces of the last block. */
record Region(String name, boolean approximate, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    static final int LIMIT = 30_000_000;

    static Region of(String name, boolean approximate, int x1, int y1, int z1, int x2, int y2, int z2) {
        if (outsideWorld(x1) || outsideWorld(x2) || outsideWorld(z1) || outsideWorld(z2)) {
            throw new IllegalArgumentException("Invalid world coordinates");
        }
        return new Region(name, approximate,
                Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
                Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
    }

    private static boolean outsideWorld(int value) {
        return value < -LIMIT || value > LIMIT;
    }

    int width() { return maxX - minX + 1; }
    int depth() { return maxZ - minZ + 1; }
    double east() { return maxX + 1.0; }
    double top() { return maxY + 1.0; }
    double south() { return maxZ + 1.0; }
}
