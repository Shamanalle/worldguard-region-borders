package io.github.shamanalle.regionlens;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorldGuardReplyTest {
    private final WorldGuardReply parser = new WorldGuardReply();
    private static final String BOUNDS = "Bounds: (-12, -64, 100) -> (4, 319, 200) [Teleport]";

    @Test void standardPrintoutWithClickableSuffix() {
        Region region = parser.accept("§9Region: §eplot-3 (type=cuboid, priority=0)\nFlags: (none)\n" + BOUNDS, 0)
                .orElseThrow();
        assertEquals(new Region("plot-3", false, -12, -64, 100, 4, 319, 200), region);
        assertEquals(17, region.width());
        assertEquals(101, region.depth());
        assertEquals(5, region.east());
        assertEquals(320, region.top());
        assertEquals(201, region.south());
    }

    @Test void russianSplitPacketsAndReversedCorners() {
        parser.accept("[WorldGuard] Регион: дом_1 (тип=кубоид, приоритет=1)", 12);
        parser.accept("Владельцы: user", 13);
        assertEquals(new Region("дом_1", false, -35, 44, -7, 0, 100, 8),
                parser.accept("Границы: [0; 100; 8] → [-35; 44; -7]", 15).orElseThrow());
    }

    @Test void polygonIsOnlyAnEnvelope() {
        parser.accept("Region: plaza (type=poly2d, priority=1)", 5);
        assertTrue(parser.accept(BOUNDS, 10).orElseThrow().approximate());
    }

    @Test void globalHasNoPhysicalBorder() {
        parser.command("rg info __global__", 0);
        assertTrue(parser.accept("Region: __global__ (type=global, priority=0)\n" + BOUNDS, 2).isEmpty());
        assertTrue(parser.accept("Region: parent (type=global, priority=3)\n" + BOUNDS, 5).isEmpty());
    }

    @Test void isolatedOrUnrelatedCoordinatesAreIgnored() {
        assertTrue(parser.accept(BOUNDS, 10).isEmpty());
        parser.command("rg info base", 20);
        assertTrue(parser.accept("User: " + BOUNDS, 25).isEmpty());
        assertTrue(parser.accept("Teleport: (8, 4, 1) -> (5, 6, 9)", 30).isEmpty());
        assertEquals("base", parser.accept(BOUNDS, 40).orElseThrow().name());
        assertTrue(parser.accept(BOUNDS, 45).isEmpty());
        assertFalse(parser.expire(10000));
    }

    @Test void expiresOnlyOnceAndClearsOnWorldChange() {
        parser.command("/region i home", 100);
        assertTrue(parser.expire(7200));
        assertFalse(parser.expire(7500));
        assertTrue(parser.accept(BOUNDS, 8000).isEmpty());
        parser.accept("Region: plot (type=cuboid)", 9000);
        parser.reset();
        assertTrue(parser.accept(BOUNDS, 9001).isEmpty());
    }

    @Test void malformedAndExtremeValues() {
        for (String line : new String[]{
                "Bounds: (0, 0, 0) -> (3, 5)",
                "Bounds: (0, 0, 0) -> (30000001, 4, 18)",
                "Bounds: (0, 0, 0) -> (8, 9999999999, 18)",
                "Bounds: (0, 0, 0) -> (8, 1, 12345678901)"}) {
            parser.command("rg info", 0);
            assertTrue(parser.accept(line, 4).isEmpty());
        }
    }

    @Test void oneBlockAndUnboundedHeightDoNotOverflow() {
        parser.command("rg info a", 0);
        Region r = parser.accept("Bounds: (-5, -2147483648, -9) -> (-5, 2147483647, -9)", 2).orElseThrow();
        assertEquals(1, r.width());
        assertEquals(1, r.depth());
        assertEquals(2147483648D, r.top());
    }
}
