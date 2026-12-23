package io.github.shamanalle.regionlens;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class RegionStoreTest {
    @Test void roundTripsManualAndSurveyRegionsWithUnicodeAndFlags(@TempDir Path dir) {
        RegionStore store = new RegionStore(dir);
        String scope = RegionStore.scopeKey("server",
                RegionStore.normalizeServerAddress("Play.Example.COM.:25565"), "minecraft:overworld");
        assertEquals("server:play.example.com|minecraft:overworld", scope);

        Region r1 = Region.of("дом_1", false, -100, -64, 200, 50, 319, 400);
        Region r2 = Region.of("plaza", true, 0, 60, 0, 12, 70, 12);
        Region s1 = Region.of("spawn", false, -50, 0, -50, 50, 255, 50);

        assertTrue(store.save(scope, true, false, Arrays.asList(r1, r2), Arrays.asList(s1, r2)));
        assertTrue(Files.isRegularFile(store.fileFor(scope)));

        RegionStore reloadedStore = new RegionStore(dir);
        RegionStore.Snapshot loaded = reloadedStore.load(scope);
        assertFalse(loaded.isEmpty());
        assertTrue(loaded.all());
        assertFalse(loaded.visible());
        assertEquals(Arrays.asList(r1, r2), loaded.manual());
        assertEquals(Arrays.asList(s1, r2), loaded.survey());
    }

    @Test void separatesDifferentServersAndDimensions(@TempDir Path dir) {
        RegionStore store = new RegionStore(dir);
        String overworld = RegionStore.scopeKey("server", "play.a.net", "minecraft:overworld");
        String nether = RegionStore.scopeKey("server", "play.a.net", "minecraft:the_nether");
        String otherServer = RegionStore.scopeKey("server", "play.b.net", "minecraft:overworld");

        Region rOver = Region.of("base", false, 0, 60, 0, 10, 70, 10);
        Region rNether = Region.of("hub", false, -5, 120, -5, 5, 127, 5);
        assertTrue(store.save(overworld, false, true, Collections.singletonList(rOver), Collections.<Region>emptyList()));
        assertTrue(store.save(nether, false, true, Collections.singletonList(rNether), Collections.<Region>emptyList()));

        assertEquals(Collections.singletonList(rOver), store.load(overworld).manual());
        assertEquals(Collections.singletonList(rNether), store.load(nether).manual());
        assertTrue(store.load(otherServer).isEmpty());
    }

    @Test void normalizesServerAddressesConsistently() {
        assertEquals("play.example.com", RegionStore.normalizeServerAddress("play.example.com"));
        assertEquals("play.example.com", RegionStore.normalizeServerAddress(" PLAY.EXAMPLE.COM.:25565 "));
        assertEquals("play.example.com:25566", RegionStore.normalizeServerAddress("play.example.com.:25566"));
        assertEquals("[::1]", RegionStore.normalizeServerAddress("[::1]:25565"));
        assertEquals("[::1]:25566", RegionStore.normalizeServerAddress("[::1]:25566"));
        assertEquals("", RegionStore.normalizeServerAddress("   "));
    }

    @Test void savingEmptyOrDeletingRemovesFile(@TempDir Path dir) {
        RegionStore store = new RegionStore(dir);
        String scope = RegionStore.scopeKey("server", "mc.local", "minecraft:overworld");
        Region r = Region.of("home", false, 1, 2, 3, 4, 5, 6);
        assertTrue(store.save(scope, false, true, Collections.singletonList(r), Collections.<Region>emptyList()));
        Path file = store.fileFor(scope);
        assertTrue(Files.isRegularFile(file));

        assertTrue(store.save(scope, false, true, Collections.<Region>emptyList(), Collections.<Region>emptyList()));
        assertFalse(Files.exists(file));

        assertTrue(store.save(scope, false, true, Collections.singletonList(r), Collections.<Region>emptyList()));
        assertTrue(Files.isRegularFile(file));
        store.delete(scope);
        assertFalse(Files.exists(file));
    }

    @Test void skipsMalformedLinesAndHandlesCorruptFilesSafely(@TempDir Path dir) throws IOException {
        RegionStore store = new RegionStore(dir);
        String scope = RegionStore.scopeKey("server", "mc.local", "minecraft:overworld");
        Path file = store.fileFor(scope);
        Files.createDirectories(file.getParent());
        String content = "# comment\n"
                + "v=1\n"
                + "all=true\n"
                + "visible=true\n"
                + "M\t0\tnotanumber\t0\t0\t1\t1\t1\tbad\n"
                + "M\t2\t0\t0\t0\t1\t1\t1\tbadapprox\n"
                + "M\t0\t-5\t60\t-5\t5\t70\t5\tgood\n"
                + "S\t1\t99999999\t0\t0\t1\t1\t1\toutofbounds\n";
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));

        RegionStore.Snapshot snap = store.load(scope);
        assertFalse(snap.all(), "all resets to false when no valid survey regions remain");
        assertTrue(snap.visible());
        assertEquals(1, snap.manual().size());
        assertEquals("good", snap.manual().get(0).name());
        assertTrue(snap.survey().isEmpty());
    }

    @Test void surveyRestoreAndRevisionTracking() {
        RegionSurvey survey = new RegionSurvey();
        assertEquals(0, survey.revision());
        Region r = Region.of("market", false, 0, 60, 0, 10, 70, 10);
        survey.restore(Collections.singletonList(r));
        assertEquals(1, survey.regions().size());
        assertEquals(r, survey.regions().get("market"));

        survey.start();
        assertEquals("rg list 1", survey.next(0));
        assertTrue(survey.receive("Regions\n1. market [Info]\nPage 1 of 1", 100));
        assertEquals("rg info market", survey.next(2_500));
        int revBefore = survey.revision();
        assertTrue(survey.receive("Region: market (type=cuboid, priority=0)\nBounds: (1, 60, 1) -> (11, 70, 11)", 2_600));
        assertEquals(revBefore + 1, survey.revision());
    }
}
