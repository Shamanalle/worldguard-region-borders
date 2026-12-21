package io.github.shamanalle.regionlens;

/** Pure 3D border, feet-guide, grid, translucent fill and billboard label geometry shared by every MC version. */
public final class BorderGeometry {
    private static final int[] COLORS = {0xFF52F5CF, 0xFF88B4FF, 0xFFDD99FF, 0xFFFF85AE};
    private static final int APPROXIMATE = 0xFFFFAF4B;
    public static final int LABEL_SHADOW = 0xFF132639;

    /** The nearest plot retains the detail, while neighbours still show their actual extent. */
    public enum Style {
        CLASSIC(2.5f, 0x55, 0x0C), FOCUS(2.5f, 0x3C, 0x08), NEIGHBOUR(1.45f, 0, 0);
        final float width;
        final int gridAlpha, fillAlpha;

        Style(float width, int gridAlpha, int fillAlpha) {
            this.width = width;
            this.gridAlpha = gridAlpha;
            this.fillAlpha = fillAlpha;
        }
    }

    public interface Sink {
        void line(double x1, double y1, double z1, double x2, double y2, double z2, int argb, float width);
        void quad(double x1, double y1, double z1,
                  double x2, double y2, double z2,
                  double x3, double y3, double z3,
                  double x4, double y4, double z4, int argb);
        void label(String text, double x, double y, double z, int color, float scale);
    }

    private BorderGeometry() {
    }

    public static int color(Region region, int slot) {
        return region.approximate() ? APPROXIMATE : COLORS[Math.floorMod(slot, COLORS.length)];
    }

    /** Distance to a side, not the centre. A huge enclosing plot should not monopolise focus. */
    public static double wallDistanceSquared(Region r, double x, double y, double z) {
        double dx = x - Jv.clamp(x, r.minX(), r.east());
        double dy = y - Jv.clamp(y, r.minY(), r.top());
        double dz = z - Jv.clamp(z, r.minZ(), r.south());
        if (dx == 0 && dz == 0) {
            dx = Math.min(Math.min(x - r.minX(), r.east() - x), Math.min(z - r.minZ(), r.south() - z));
        }
        return dx * dx + dy * dy + dz * dz;
    }

    public static void emit(Region r, double x, double y, double z, int color, DisplaySettings settings,
                            Style style, String label, RenderWindow window, Sink sink) {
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
        boolean grid = settings.grid && style != Style.NEIGHBOUR &&
                (window == null || (r.minX() < x + 48 && r.east() > x - 48
                && r.minZ() < z + 48 && r.south() > z - 48));
        int edge = style == Style.NEIGHBOUR ? alpha(color, 0xA0) : color;
        double feet = Math.floor(y) + 0.045;
        boolean guide = settings.feetGuide && feet > low && feet < high;
        if (r.minZ() >= z0) wall(true, r.minZ(), r.minX(), r.east(), low, high, x0, x1, y, range, edge, style, grid, guide, feet, sink);
        if (r.south() <= z1) wall(true, r.south(), r.minX(), r.east(), low, high, x0, x1, y, range, edge, style, grid, guide, feet, sink);
        if (r.minX() >= x0) wall(false, r.minX(), r.minZ(), r.south(), low, high, z0, z1, y, range, edge, style, grid, guide, feet, sink);
        if (r.east() <= x1) wall(false, r.east(), r.minZ(), r.south(), low, high, z0, z1, y, range, edge, style, grid, guide, feet, sink);
        if (grid) {
            int tint = alpha(color, style == Style.FOCUS ? 0x32 : 0x45);
            horizontal(r, r.minY(), x, y, z, tint, sink);
            horizontal(r, r.top(), x, y, z, tint, sink);
        }

        if (label == null) return;
        // Put a single name tag on the nearest vertical face, clear of the crosshair.
        double px = Jv.clamp(x, r.minX(), r.east());
        double pz = Jv.clamp(z, r.minZ(), r.south());
        if (px == x && pz == z) {
            double nearX = x - r.minX() < r.east() - x ? r.minX() : r.east();
            double nearZ = z - r.minZ() < r.south() - z ? r.minZ() : r.south();
            if (Math.abs(nearX - x) < Math.abs(nearZ - z)) px = nearX;
            else pz = nearZ;
        }
        double py = Jv.clamp(Math.floor(y) + 2.85, low, high);
        if (high - py < 0.8) py = high + 0.85;
        else if (py - low < 0.8) py = low - 0.85;
        double dx = px - x, dy = py - y, dz = pz - z;
        double distSq = dx * dx + dy * dy + dz * dz;
        if (distSq <= 48 * 48 && Math.hypot(dx, dz) > 1.5) {
            float scale = Jv.clamp((float) Math.sqrt(distSq) * 0.057f, 0.22f, 2.2f);
            sink.label(label, px, py, pz, color, scale);
        }
    }

    private static void wall(boolean alongX, double fixed, double start, double end,
                             double low, double high, double clipMin, double clipMax, double y,
                             double range, int color, Style style, boolean grid,
                             boolean guide, double feet, Sink sink) {
        double a = Math.max(start, clipMin), b = Math.min(end, clipMax);
        if (a >= b || high <= low) return;
        // A corner belongs to two walls. Draw it once so translucent edges stay consistent.
        if (alongX && a == start) line(alongX, fixed, a, low, a, high, color, style.width, sink);
        if (alongX && b == end) line(alongX, fixed, b, low, b, high, color, style.width, sink);
        if (low > y - range) line(alongX, fixed, a, low, b, low, color, style.width, sink);
        if (high < y + range) line(alongX, fixed, a, high, b, high, color, style.width, sink);

        if (guide) line(alongX, fixed, a, feet, b, feet, color, style.width, sink);
        if (!grid) return;
        int faint = alpha(color, style.gridAlpha);
        double bandLow = Math.max(low, Math.floor(y) - 16), bandHigh = Math.min(high, Math.floor(y) + 20);
        if (bandHigh <= bandLow) return;
        for (double h = nextGrid(bandLow); h < bandHigh; h += 4) {
            if (!guide || Math.abs(h - feet) > 0.1) line(alongX, fixed, a, h, b, h, faint, 1.2f, sink);
        }
        for (double s = nextGrid(a); s < b; s += 4) {
            line(alongX, fixed, s, bandLow, s, bandHigh, faint, 1.2f, sink);
        }
        int fill = alpha(color, style.fillAlpha);
        if (alongX) {
            sink.quad(a, bandLow, fixed, b, bandLow, fixed, b, bandHigh, fixed, a, bandHigh, fixed, fill);
        } else {
            sink.quad(fixed, bandLow, a, fixed, bandLow, b, fixed, bandHigh, b, fixed, bandHigh, a, fill);
        }
    }

    private static void horizontal(Region r, double height, double px, double py, double pz, int tint, Sink sink) {
        if (Math.abs(height - py) > 16) return;
        double x0 = Math.max(px - 32, r.minX()), x1 = Math.min(px + 32, r.east());
        double z0 = Math.max(pz - 32, r.minZ()), z1 = Math.min(pz + 32, r.south());
        if (x0 >= x1 || z0 >= z1) return;
        for (double x = nextGrid(x0); x < x1; x += 4) line(false, x, z0, height, z1, height, tint, 1.0f, sink);
        for (double z = nextGrid(z0); z < z1; z += 4) line(true, z, x0, height, x1, height, tint, 1.0f, sink);
    }

    private static double nextGrid(double from) { return (Math.floor(from / 4) + 1) * 4; }
    private static int alpha(int color, int a) { return (color & 0x00FFFFFF) | (a << 24); }

    private static void line(boolean alongX, double fixed, double a, double low,
                             double b, double high, int color, float width, Sink sink) {
        if (alongX) sink.line(a, low, fixed, b, high, fixed, color, width);
        else sink.line(fixed, low, a, fixed, high, b, color, width);
    }
}
