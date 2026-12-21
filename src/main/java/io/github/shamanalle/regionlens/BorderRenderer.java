package io.github.shamanalle.regionlens;

import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.Vec3;

/** Emits into Minecraft's per-tick collector. No render state or GPU buffers are retained. */
final class BorderRenderer {
    private static final int[] COLORS = {0xFF52F5CF, 0xFF88B4FF, 0xFFDD99FF, 0xFFFF85AE};
    private static final int APPROXIMATE = 0xFFFFAF4B;

    static int color(Region region, int slot) {
        return region.approximate() ? APPROXIMATE : COLORS[slot % COLORS.length];
    }

    static void draw(Region r, Vec3 player, int color, boolean grid, String label, RenderWindow window) {
        double x = player.x, y = player.y, z = player.z;
        double range = window == null ? 96 : Math.max(96, window.distance() * 16);
        double x0 = window == null ? x - range : window.minX();
        double z0 = window == null ? z - range : window.minZ();
        double x1 = window == null ? x + range : window.maxX();
        double z1 = window == null ? z + range : window.maxZ();
        if (x1 <= r.minX() || x0 >= r.east() || z1 <= r.minZ() || z0 >= r.south()
                || y + range <= r.minY() || y - range >= r.top()) return;

        double low = Math.max(y - range, r.minY());
        double high = Math.min(y + range, r.top());
        // Distant plots get outlines only. Avoid grids spanning hundreds of chunks.
        grid &= window == null || (r.minX() < x + 48 && r.east() > x - 48
                && r.minZ() < z + 48 && r.south() > z - 48);
        if (r.minZ() >= z0) wall(true, r.minZ(), r.minX(), r.east(), low, high, x0, x1, y, range, color, grid);
        if (r.south() <= z1) wall(true, r.south(), r.minX(), r.east(), low, high, x0, x1, y, range, color, grid);
        if (r.minX() >= x0) wall(false, r.minX(), r.minZ(), r.south(), low, high, z0, z1, y, range, color, grid);
        if (r.east() <= x1) wall(false, r.east(), r.minZ(), r.south(), low, high, z0, z1, y, range, color, grid);
        if (grid) {
            horizontal(r, r.minY(), player, color);
            horizontal(r, r.top(), player, color);
        }

        if (label == null) return;
        // Put a single name tag on the nearest vertical face, clear of the crosshair.
        double px = Math.clamp(x, r.minX(), r.east());
        double pz = Math.clamp(z, r.minZ(), r.south());
        if (px == x && pz == z) {
            double nearX = x - r.minX() < r.east() - x ? r.minX() : r.east();
            double nearZ = z - r.minZ() < r.south() - z ? r.minZ() : r.south();
            if (Math.abs(nearX - x) < Math.abs(nearZ - z)) px = nearX;
            else pz = nearZ;
        }
        double py = Math.clamp(Math.floor(y) + 2.85, low, high);
        if (high - py < 0.8) py = high + 0.85;
        else if (py - low < 0.8) py = low - 0.85;
        Vec3 anchor = new Vec3(px, py, pz);
        if (anchor.distanceToSqr(player) <= 48 * 48 && Math.hypot(px - x, pz - z) > 1.5) {
            float scale = Math.clamp((float) anchor.distanceTo(player) * 0.057f, 0.22f, 2.2f);
            Gizmos.billboardText(label, anchor.add(0, -scale * 0.12, 0),
                    TextGizmo.Style.forColorAndCentered(0xFF132639).withScale(scale)).setAlwaysOnTop();
            Gizmos.billboardText(label, anchor,
                    TextGizmo.Style.forColorAndCentered(color).withScale(scale)).setAlwaysOnTop();
        }
    }

    private static void wall(boolean alongX, double fixed, double start, double end,
                             double low, double high, double clipMin, double clipMax, double y,
                             double range, int color, boolean grid) {
        double a = Math.max(start, clipMin), b = Math.min(end, clipMax);
        if (a >= b || high <= low) return;
        // Never draw an edge at the clipping plane.
        if (a == start) line(alongX, fixed, a, low, a, high, color, 2.5f);
        if (b == end) line(alongX, fixed, b, low, b, high, color, 2.5f);
        if (low > y - range) line(alongX, fixed, a, low, b, low, color, 2.5f);
        if (high < y + range) line(alongX, fixed, a, high, b, high, color, 2.5f);

        double feet = Math.floor(y) + 0.045;
        if (feet > low && feet < high) line(alongX, fixed, a, feet, b, feet, color, 2.5f);
        if (!grid) return;
        int faint = alpha(color, 0x55);
        double bandLow = Math.max(low, Math.floor(y) - 16), bandHigh = Math.min(high, Math.floor(y) + 20);
        if (bandHigh <= bandLow) return;
        for (double h = nextGrid(bandLow); h < bandHigh; h += 4) {
            if (Math.abs(h - feet) > 0.1) line(alongX, fixed, a, h, b, h, faint, 1.2f);
        }
        for (double s = nextGrid(a); s < b; s += 4) {
            line(alongX, fixed, s, bandLow, s, bandHigh, faint, 1.2f);
        }
        Gizmos.rect(point(alongX, fixed, a, bandLow), point(alongX, fixed, b, bandLow),
                point(alongX, fixed, b, bandHigh), point(alongX, fixed, a, bandHigh),
                GizmoStyle.fill(alpha(color, 0x0C)));
    }

    private static void horizontal(Region r, double height, Vec3 player, int color) {
        if (Math.abs(height - player.y) > 16) return;
        double x0 = Math.max(player.x - 32, r.minX()), x1 = Math.min(player.x + 32, r.east());
        double z0 = Math.max(player.z - 32, r.minZ()), z1 = Math.min(player.z + 32, r.south());
        if (x0 >= x1 || z0 >= z1) return;
        int tint = alpha(color, 0x45);
        for (double x = nextGrid(x0); x < x1; x += 4) line(false, x, z0, height, z1, height, tint, 1);
        for (double z = nextGrid(z0); z < z1; z += 4) line(true, z, x0, height, x1, height, tint, 1);
    }

    private static double nextGrid(double from) { return (Math.floor(from / 4) + 1) * 4; }
    private static int alpha(int color, int a) { return (color & 0x00FFFFFF) | (a << 24); }

    private static Vec3 point(boolean alongX, double fixed, double u, double y) {
        return alongX ? new Vec3(u, y, fixed) : new Vec3(fixed, y, u);
    }

    private static void line(boolean alongX, double fixed, double a, double low,
                             double b, double high, int color, float width) {
        Gizmos.line(point(alongX, fixed, a, low), point(alongX, fixed, b, high), color, width)
                .setAlwaysOnTop();
    }
}
