package io.github.shamanalle.regionlens;

/** The effective client/server view distance, in chunks. Region corners are inclusive. */
record RenderWindow(int centerX, int centerZ, int distance) {
    interface Loaded { boolean test(int x, int z); }

    int minX() { return (centerX - distance) * 16; }
    int maxX() { return (centerX + distance + 1) * 16; }
    int minZ() { return (centerZ - distance) * 16; }
    int maxZ() { return (centerZ + distance + 1) * 16; }

    boolean intersects(Region r, Loaded loaded) {
        int x0 = Math.max(centerX - distance, r.minX() >> 4);
        int x1 = Math.min(centerX + distance, r.maxX() >> 4);
        int z0 = Math.max(centerZ - distance, r.minZ() >> 4);
        int z1 = Math.min(centerZ + distance, r.maxZ() >> 4);
        if (x0 > x1 || z0 > z1) return false;
        int nearX = Math.clamp(centerX, x0, x1);
        int nearZ = Math.clamp(centerZ, z0, z1);
        if (loaded.test(nearX, nearZ)) return true;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (loaded.test(x, z)) return true;
            }
        }
        return false;
    }
}
