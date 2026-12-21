package io.github.shamanalle.regionlens;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class BorderGeometryAndSettingsTest {
    @Test void emitsLinesQuadsAndLabelForVisibleRegion() {
        Region region = Region.of("lakeside", false, -6, 60, 10, 6, 65, 20);
        AtomicInteger lines = new AtomicInteger();
        AtomicInteger quads = new AtomicInteger();
        AtomicInteger labels = new AtomicInteger();
        BorderGeometry.emit(region, 0.5, 62.0, 0.5, BorderGeometry.color(region, 0),
                new DisplaySettings(), BorderGeometry.Style.FOCUS, "lakeside", null,
                new BorderGeometry.Sink() {
                    @Override public void line(double x1, double y1, double z1, double x2, double y2, double z2, int argb, float width) {
                        lines.incrementAndGet();
                    }
                    @Override public void quad(double x1, double y1, double z1, double x2, double y2, double z2,
                                               double x3, double y3, double z3, double x4, double y4, double z4, int argb) {
                        quads.incrementAndGet();
                    }
                    @Override public void label(String text, double x, double y, double z, int color, float scale) {
                        assertEquals("lakeside", text);
                        assertTrue(scale >= 0.22f && scale <= 2.2f);
                        labels.incrementAndGet();
                    }
                });
        assertTrue(lines.get() >= 12);
        assertEquals(4, quads.get());
        assertEquals(1, labels.get());
    }

    @Test void approximateRegionUsesOrangeColor() {
        Region poly = Region.of("plaza", true, 0, 0, 0, 10, 10, 10);
        assertEquals(0xFFFFAF4B, BorderGeometry.color(poly, 0));
        assertEquals(0xFF52F5CF, BorderGeometry.color(Region.of("a", false, 0, 0, 0, 1, 1, 1), 0));
    }

    @Test void displaySettingsRoundTrip(@TempDir Path dir) {
        DisplaySettings settings = new DisplaySettings(dir);
        assertTrue(settings.grid);
        assertTrue(settings.names);
        assertFalse(settings.feetGuide);
        assertTrue(settings.focusNearby);
        settings.feetGuide = true;
        settings.focusNearby = false;
        settings.grid = false;
        settings.names = true;
        assertTrue(settings.save());

        DisplaySettings reloaded = new DisplaySettings(dir);
        reloaded.load();
        assertFalse(reloaded.grid);
        assertTrue(reloaded.names);
        assertTrue(reloaded.feetGuide);
        assertFalse(reloaded.focusNearby);
    }

    @Test void oldConfigStartsWithoutGuideAndKeepsOtherChoices(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("regionlens.properties"), "grid=false\nnames=false\n");
        DisplaySettings settings = new DisplaySettings(dir);
        settings.load();
        assertFalse(settings.grid);
        assertFalse(settings.names);
        assertFalse(settings.feetGuide);
        assertTrue(settings.focusNearby);
    }

    private static final class Lines implements BorderGeometry.Sink {
        int guide, gridAt64, edges, quads, total;

        @Override public void line(double x1, double y1, double z1, double x2, double y2, double z2, int c, float w) {
            total++;
            if (y1 != y2) return;
            if (Math.abs(y1 - 64.045) < 1e-6) guide++;
            if (y1 == 64) gridAt64++;
            if ((y1 == 59 || y1 == 70) && (x1 == x2 && (x1 == -4 || x1 == 5)
                    || z1 == z2 && (z1 == 3 || z1 == 12))) edges++;
        }
        @Override public void quad(double a, double b, double c, double d, double e, double f,
                                   double g, double h, double i, double j, double k, double l, int argb) { quads++; }
        @Override public void label(String s, double x, double y, double z, int c, float scale) { }
    }

    private static Lines render(DisplaySettings settings, BorderGeometry.Style style, double y) {
        Lines lines = new Lines();
        Region r = Region.of("test", false, -4, 59, 3, 4, 69, 11);
        BorderGeometry.emit(r, 0, y, 0, BorderGeometry.color(r, 0), settings, style, null, null, lines);
        return lines;
    }

    @Test void guideDoesNotEraseGridOrDependOnIt() {
        DisplaySettings d = new DisplaySettings();
        for (boolean grid : new boolean[]{true, false}) {
            for (boolean guide : new boolean[]{false, true}) {
                d.grid = grid;
                d.feetGuide = guide;
                for (BorderGeometry.Style style : BorderGeometry.Style.values()) {
                    Lines l = render(d, style, 64.8);
                    boolean detail = grid && style != BorderGeometry.Style.NEIGHBOUR;
                    assertEquals(guide ? 4 : 0, l.guide);
                    assertEquals(detail && !guide ? 4 : 0, l.gridAt64);
                    assertEquals(8, l.edges);
                    assertEquals(detail ? 4 : 0, l.quads);
                    if (!detail) assertEquals(guide ? 16 : 12, l.total);
                }
            }
        }
        d.feetGuide = true;
        d.grid = false;
        assertEquals(12, render(d, BorderGeometry.Style.FOCUS, 71).total);
        assertEquals(12, render(d, BorderGeometry.Style.FOCUS, 58).total);
    }

    @Test void nearestWallAccountsForNestedPlotsAndDifferentFloors() {
        Region outer = Region.of("outer", false, -50, 0, -50, 50, 90, 50);
        Region inner = Region.of("inner", false, -2, 20, -3, 3, 35, 3);
        assertEquals(2500, BorderGeometry.wallDistanceSquared(outer, 0, 32, 0));
        assertEquals(4, BorderGeometry.wallDistanceSquared(inner, 0, 32, 0));
        assertEquals(0, BorderGeometry.wallDistanceSquared(inner, 4, 32, 0));
        assertEquals(25, BorderGeometry.wallDistanceSquared(inner, 7, 40, 0));
    }

    @Test void java8HelpersMatchExpectedBehavior() {
        assertEquals(5, Jv.clamp(5, 0, 10));
        assertEquals(0, Jv.clamp(-3, 0, 10));
        assertEquals(10, Jv.clamp(99, 0, 10));
        assertEquals("hello", Jv.strip(" \t\u2003hello \n "));
        assertEquals("type=cuboid", Jv.stripLeading("   type=cuboid"));
    }

    @Test void translationsHaveMatchingKeysAndCategoryEntries() throws IOException {
        Set<String> en = langKeys("/assets/regionlens/lang/en_us.json");
        Set<String> ru = langKeys("/assets/regionlens/lang/ru_ru.json");
        assertEquals(en, ru);
        assertTrue(en.contains("regionlens.ui.feetGuide"));
        assertTrue(en.contains("regionlens.ui.focusNearby"));
        assertTrue(en.contains("key.categories.regionlens"));
        assertTrue(en.contains("key.category.regionlens.main"));
    }

    private static Set<String> langKeys(String resource) throws IOException {
        try (InputStream in = BorderGeometryAndSettingsTest.class.getResourceAsStream(resource)) {
            assertNotNull(in, "Missing resource: " + resource);
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Set<String> keys = new TreeSet<>();
            Matcher m = Pattern.compile("\"([^\"]+)\"\\s*:").matcher(json);
            while (m.find()) keys.add(m.group(1));
            return keys;
        }
    }
}
