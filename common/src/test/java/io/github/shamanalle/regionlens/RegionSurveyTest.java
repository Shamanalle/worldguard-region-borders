package io.github.shamanalle.regionlens;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RegionSurveyTest {
    private final RegionSurvey scan = new RegionSurvey();
    private static final String TITLE = "---------------- Regions ----------------\n";
    private static final String INFO = " (type=cuboid, priority=0)\nBounds: (-4, -64, 32) -> (5, 319, 48)";

    private void begin() {
        scan.start();
        assertEquals("rg list 1", scan.next(0));
    }

    @Test void followsOnlyAllowedEntriesThenMovesToNextPage() {
        begin();
        assertTrue(scan.receive(TITLE + """
                1. __global__ [Info]
                2. + home [Info] [TP]
                3. - secret [TP-Center]
                4. - HOME [Info]
                -------- Page 1 of 2 >>> --------""", 100));
        assertNull(scan.next(550));
        assertNull(scan.next(1999));
        assertEquals("rg info home", scan.next(2000));
        assertNull(scan.next(4500));
        assertFalse(scan.receive("Region: other" + INFO, 4700));
        assertTrue(scan.receive("Region: home" + INFO, 4800));
        assertEquals("rg list 2", scan.next(4900));
        scan.receive(TITLE + "9. away [Info]\n--- <<< Page 2 of 2 ---", 5100);
        assertEquals("rg info away", scan.next(6900));
        assertTrue(scan.receive("Region: away" + INFO, 7000));
        assertNull(scan.next(7010));
        assertEquals("limited", scan.result());
        assertEquals(2, scan.regions().size());
        assertFalse(scan.running());
    }

    @Test void splitPacketsAndRussianTranslation() {
        begin();
        scan.receive("§6--- Регионы для Иван ---", 10);
        scan.receive("1. + дом [Инфо]", 20);
        scan.receive("2. дача [Информация]", 40);
        assertTrue(scan.limited());
        assertEquals("rg info дом", scan.next(2150));
        scan.receive("Регион: дом (тип=кубоид)", 2200);
        assertTrue(scan.receive("Границы: (3, 5, 7) -> (6, 9, 15)", 2210));
        assertEquals("rg info дача", scan.next(4250));
    }

    @Test void waitsForHeaderAndDiscardsOptionsAndUntrustedCommands() {
        begin();
        assertFalse(scan.receive("1. fake [Info]", 10));
        scan.receive(TITLE + "1. -s [Info]\n2. /another [Info]\n3. abc; rm [Info]\n4. mine [Info]", 350);
        assertEquals("rg info mine", scan.next(2000));
        assertFalse(scan.receive("You don't have permission.", 2040));
        assertNull(scan.next(9999));
        assertFalse(scan.running());
        assertEquals("interrupted", scan.result());
    }

    @Test void nonPhysicalTemplatesAreSkippedAndOwnOnlyIsReported() {
        begin();
        scan.receive("----- Regions for Player0 -----\n1. flags [Info]\n2. shop [Info]", 100);
        assertEquals("rg info flags", scan.next(2000));
        assertTrue(scan.receive("Region: flags (type=global, priority=0)", 2100));
        assertEquals("rg info shop", scan.next(4000));
        scan.receive("Region: shop" + INFO, 4200);
        assertNull(scan.next(4300));
        assertEquals("ownOnly", scan.result());
        assertEquals(1, scan.regions().size());
    }

    @Test void timeoutOrCancellationNeverRetriggers() {
        begin();
        assertNull(scan.next(8000));
        assertEquals("interrupted", scan.result());
        assertNull(scan.next(20000));
        scan.start();
        assertEquals("rg list 1", scan.next(20000));
        scan.receive(TITLE + "1. region [Info]", 20100);
        scan.stop("paused");
        assertNull(scan.next(23000));
        assertFalse(scan.receive("Region: region" + INFO, 23100));
        assertTrue(scan.regions().isEmpty());
    }

    @Test void moreThanEightRegionsAreRetainedAndClearedOnWorldChange() {
        begin();
        StringBuilder list = new StringBuilder(TITLE);
        for (int i = 1; i <= 12; i++) list.append(i).append(". r").append(i).append(" [Info]\n");
        scan.receive(list.toString(), 20);
        for (int i = 1; i <= 12; i++) {
            assertEquals("rg info r" + i, scan.next(i * 2000L));
            scan.receive("Region: r" + i + INFO, i * 2000L + 10);
        }
        assertNull(scan.next(24050));
        assertEquals("complete", scan.result());
        assertEquals(12, scan.regions().size());
        scan.clear();
        assertTrue(scan.regions().isEmpty());
    }

    @Test void filtersByLoadedChunksAndChangesWithViewDistance() {
        var window = new RenderWindow(0, 0, 12);
        var far = Region.of("far", false, 170, -64, -32, 220, 320, -16);
        assertFalse(window.intersects(far, (x, z) -> false));
        assertTrue(window.intersects(far, (x, z) -> x == 12 && z == -1));
        assertFalse(new RenderWindow(0, 0, 6).intersects(far, (x, z) -> true));
        assertTrue(new RenderWindow(10, -1, 2).intersects(far, (x, z) -> true));
        var edge = Region.of("edge", false, -193, 0, -1, -193, 1, 0);
        assertFalse(window.intersects(edge, (x, z) -> true));
        var cross = Region.of("large", false, -10000, 0, -10000, 10000, 1, 10000);
        assertTrue(window.intersects(cross, (x, z) -> x == 0 && z == 0));
    }

    @Test void skipsDeletedRegionDuringSurveyWithoutInterrupting() {
        begin();
        scan.receive(TITLE + "1. deleted_midway [Info]\n2. alive [Info]\nPage 1 of 1", 100);
        assertEquals("rg info deleted_midway", scan.next(2000));
        assertTrue(scan.receive("No region could be found with the name of 'deleted_midway'.", 2100));
        assertEquals("deleted_midway", scan.pollMissing());
        assertNull(scan.pollMissing());
        assertEquals("rg info alive", scan.next(4000));
        assertTrue(scan.receive("Region: alive" + INFO, 4100));
        assertEquals("alive", scan.lastUpdated().name());
        assertNull(scan.next(4200));
        assertEquals("complete", scan.result());
        assertEquals(1, scan.regions().size());
        assertFalse(scan.regions().containsKey("deleted_midway"));
        assertTrue(scan.regions().containsKey("alive"));
    }
}
