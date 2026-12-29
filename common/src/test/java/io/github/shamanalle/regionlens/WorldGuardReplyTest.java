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
        assertTrue(r.contains(-5, 0, -9));
        assertFalse(r.contains(-4, 0, -9));
    }

    @Test void detectsRegionRemovalInEnglishAndRussian() {
        WorldGuardReply.Event e1 = parser.acceptEvent("§eSuccessfully removed 'myhome'.", 10).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.REMOVED, e1.kind());
        assertEquals("myhome", e1.id());

        WorldGuardReply.Event e2 = parser.acceptEvent("Region 'shop_1' removed.", 20).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.REMOVED, e2.kind());
        assertEquals("shop_1", e2.id());

        WorldGuardReply.Event e3 = parser.acceptEvent("[WorldGuard] Регион «дом_1» успешно удалён.", 30).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.REMOVED, e3.kind());
        assertEquals("дом_1", e3.id());

        // WorldGuard 7 unquoted single and multi-region removal (`/rg remove -f`)
        WorldGuardReply.Event e5 = parser.acceptEvent("Successfully removed parent, child_1, child_2.", 200).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.REMOVED, e5.kind());
        assertEquals(java.util.List.of("parent", "child_1", "child_2"), e5.ids());

        // Unnamed confirmation paired with recent /rg remove command (with flags)
        parser.command("/rg remove -f -w world old_base", 300);
        WorldGuardReply.Event e4 = parser.acceptEvent("Регион удалён.", 350).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.REMOVED, e4.kind());
        assertEquals("old_base", e4.id());
    }

    @Test void ignoresMemberOwnerFlagAndErrorMessages() {
        assertTrue(parser.acceptEvent("Removed 'Steve' from 'myhome'.", 10).isEmpty());
        assertTrue(parser.acceptEvent("Region 'myhome' updated with members removed.", 20).isEmpty());
        assertTrue(parser.acceptEvent("Flag 'pvp' removed from region 'myhome'.", 30).isEmpty());
        assertTrue(parser.acceptEvent("Region flag pvp removed from 'myhome'. (Any -g(roups) were also removed.)", 35).isEmpty());
        assertTrue(parser.acceptEvent("Участник 'Steve' удалён из региона 'myhome'.", 40).isEmpty());
        assertTrue(parser.acceptEvent("You don't have permission to remove region 'spawn'.", 50).isEmpty());
        assertTrue(parser.acceptEvent("Регион 'myhome' обновлён.", 60).isEmpty(),
                "Generic update without recent claim/redefine command should not fire");
    }

    @Test void detectsRegionCreationAndRedefineConfirmations() {
        parser.command("rg define -w world castle Steve Alex", 100);
        WorldGuardReply.Event created = parser.acceptEvent("A new region has been made named 'castle'.", 150).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.UPDATED, created.kind());
        assertEquals("castle", created.id());
        assertTrue(created.fromOwnCommand());

        // Real WorldGuard 7 /rg claim confirmation
        parser.command("/rg claim cozy_plot", 170);
        WorldGuardReply.Event claimed = parser.acceptEvent("A new region has been claimed named 'cozy_plot'.", 180).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.UPDATED, claimed.kind());
        assertEquals("cozy_plot", claimed.id());
        assertTrue(claimed.fromOwnCommand());

        // Real WorldGuard 7 /rg redefine confirmation ("with a new area")
        parser.command("/region redefine farm", 200);
        WorldGuardReply.Event redefined = parser.acceptEvent("Region 'farm' has been updated with a new area.", 250).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.UPDATED, redefined.kind());
        assertEquals("farm", redefined.id());
        assertTrue(redefined.fromOwnCommand());

        parser.command("/rg claim дача", 300);
        WorldGuardReply.Event ruCreated = parser.acceptEvent("Регион 'дача' обновлён.", 350).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.UPDATED, ruCreated.kind());
        assertEquals("дача", ruCreated.id());
        assertTrue(ruCreated.fromOwnCommand());

        // Explicit new area message without recent command still signals tracked updates (fromOwnCommand=false)
        WorldGuardReply.Event external = parser.acceptEvent("Границы региона 'market' обновлены.", 500).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.UPDATED, external.kind());
        assertEquals("market", external.id());
        assertFalse(external.fromOwnCommand());
    }

    @Test void detectsNotFoundAndNoRegionHereAndClearsTimeout() {
        parser.command("rg info ghost", 100);
        WorldGuardReply.Event missing = parser.acceptEvent("No region could be found with the name of 'ghost'.", 200).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.NOT_FOUND, missing.kind());
        assertEquals("ghost", missing.id());
        assertFalse(parser.expire(9000), "Timeout must not fire after NOT_FOUND");

        parser.command("rg info пропавший", 10_000);
        WorldGuardReply.Event ruMissing = parser.acceptEvent("Регион с таким названием не найден.", 10_100).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.NOT_FOUND, ruMissing.kind());
        assertEquals("пропавший", ruMissing.id());

        // Real WorldGuard 7 bare /rg info when standing outside any region (all three variants)
        parser.command("rg info", 20_000);
        WorldGuardReply.Event empty1 = parser.acceptEvent(
                "You're not standing in any regions. Using the global region for this world instead.", 20_100).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.NO_REGION_HERE, empty1.kind());
        assertFalse(parser.expire(30_000), "Timeout must not fire after NO_REGION_HERE");

        parser.command("rg info", 35_000);
        WorldGuardReply.Event empty2 = parser.acceptEvent(
                "You're not standing in a region. Specify an ID if you want to select a specific region.", 35_100).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.NO_REGION_HERE, empty2.kind());

        parser.command("rg info", 45_000);
        WorldGuardReply.Event empty3 = parser.acceptEvent(
                "No region could be found with the name of '__global__'.", 45_100).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.NO_REGION_HERE, empty3.kind());

        parser.command("rg info", 55_000);
        WorldGuardReply.Event empty4 = parser.acceptEvent(
                "Region: __global__ (type=global, priority=0)", 55_100).orElseThrow();
        assertEquals(WorldGuardReply.EventKind.NO_REGION_HERE, empty4.kind());

        // Unsolicited "not in a region" without an active unnamed rg info must be ignored
        assertTrue(parser.acceptEvent("Вы не находитесь в регионе.", 65_000).isEmpty());
    }
}
