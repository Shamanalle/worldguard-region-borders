package io.github.shamanalle.regionlens;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Per-world (server/singleplayer + dimension) persistent cache of saved region borders.
 * Stored as small UTF-8 files under {@code <configDir>/regionlens/worlds/} with atomic writes.
 */
public final class RegionStore {
    private static final int FORMAT_VERSION = 1;
    private static final int MAX_LINES = 20_000;
    private static final int MAX_NAME_LENGTH = 200;

    public static final class Snapshot {
        public static final Snapshot EMPTY = new Snapshot(false, true, Collections.<Region>emptyList(), Collections.<Region>emptyList());

        private final boolean all;
        private final boolean visible;
        private final List<Region> manual;
        private final List<Region> survey;

        public Snapshot(boolean all, boolean visible, List<Region> manual, List<Region> survey) {
            this.all = all;
            this.visible = visible;
            this.manual = Collections.unmodifiableList(new ArrayList<>(manual));
            this.survey = Collections.unmodifiableList(new ArrayList<>(survey));
        }

        public boolean all() { return all; }
        public boolean visible() { return visible; }
        public List<Region> manual() { return manual; }
        public List<Region> survey() { return survey; }
        public boolean isEmpty() { return manual.isEmpty() && survey.isEmpty(); }
    }

    private Path worldsDir;

    public RegionStore() {
    }

    public RegionStore(Path configDir) {
        setConfigDir(configDir);
    }

    public void setConfigDir(Path configDir) {
        if (configDir != null) {
            this.worldsDir = configDir.resolve("regionlens").resolve("worlds");
        }
    }

    public Path worldsDir() {
        return worldsDir;
    }

    public static String scopeKey(String kind, String worldId, String dimension) {
        if (worldId == null) return null;
        String cleanWorld = Jv.strip(worldId);
        if (cleanWorld.isEmpty()) return null;
        String cleanDim = dimension == null ? "" : Jv.strip(dimension).toLowerCase(Locale.ROOT);
        if (cleanDim.isEmpty()) cleanDim = "minecraft:overworld";
        return kind + ":" + cleanWorld + "|" + cleanDim;
    }

    /** Normalizes a multiplayer server address so case, trailing dots and default port :25565 map to one key. */
    public static String normalizeServerAddress(String raw) {
        if (raw == null) return "";
        String value = Jv.strip(raw).toLowerCase(Locale.ROOT);
        if (value.isEmpty()) return "";
        if (value.startsWith("[")) {
            int close = value.indexOf(']');
            if (close > 0) {
                String host = value.substring(0, close + 1);
                String rest = value.substring(close + 1);
                if (rest.equals(":25565") || rest.isEmpty()) return host;
                return host + rest;
            }
            return value;
        }
        int colon = value.lastIndexOf(':');
        String host = value;
        String port = "";
        if (colon > 0 && value.indexOf(':') == colon) {
            host = value.substring(0, colon);
            port = value.substring(colon + 1);
        }
        while (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        if (port.isEmpty() || port.equals("25565")) return host;
        return host + ":" + port;
    }

    public Path fileFor(String scopeKey) {
        if (worldsDir == null || scopeKey == null || scopeKey.isEmpty()) return null;
        String prefix = sanitizePrefix(scopeKey);
        String hash = sha256Hex(scopeKey).substring(0, 16);
        return worldsDir.resolve(prefix + "-" + hash + ".txt");
    }

    public Snapshot load(String scopeKey) {
        Path file = fileFor(scopeKey);
        if (file == null || !Files.isRegularFile(file)) return Snapshot.EMPTY;

        boolean all = false;
        boolean visible = true;
        List<Region> manual = new ArrayList<>();
        List<Region> survey = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int count = 0;
            while ((line = reader.readLine()) != null && count < MAX_LINES) {
                count++;
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (line.startsWith("v=")) {
                    int version = parseInt(line.substring(2), -1);
                    if (version != FORMAT_VERSION) return Snapshot.EMPTY;
                    continue;
                }
                if (line.startsWith("scope=")) continue;
                if (line.startsWith("all=")) {
                    all = Boolean.parseBoolean(Jv.strip(line.substring(4)));
                    continue;
                }
                if (line.startsWith("visible=")) {
                    visible = Boolean.parseBoolean(Jv.strip(line.substring(8)));
                    continue;
                }
                if (line.startsWith("M\t") || line.startsWith("S\t")) {
                    Region parsed = parseRegionLine(line);
                    if (parsed != null) {
                        if (line.charAt(0) == 'M') manual.add(parsed);
                        else survey.add(parsed);
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            ModLog.LOG.warn("Cannot read saved regions for " + scopeKey, e);
            return Snapshot.EMPTY;
        }
        if (manual.isEmpty() && survey.isEmpty()) return Snapshot.EMPTY;
        if (all && survey.isEmpty()) all = false;
        return new Snapshot(all, visible, manual, survey);
    }

    public boolean save(String scopeKey, boolean all, boolean visible,
                        Collection<Region> manual, Collection<Region> survey) {
        Path file = fileFor(scopeKey);
        if (file == null) return false;
        if ((manual == null || manual.isEmpty()) && (survey == null || survey.isEmpty())) {
            delete(scopeKey);
            return true;
        }
        try {
            Files.createDirectories(worldsDir);
            Path tmp = worldsDir.resolve(file.getFileName().toString() + ".tmp");
            try (BufferedWriter out = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                out.write("# WorldGuard: Region Borders saved regions");
                out.newLine();
                out.write("v=" + FORMAT_VERSION);
                out.newLine();
                out.write("scope=" + cleanField(scopeKey));
                out.newLine();
                out.write("all=" + all);
                out.newLine();
                out.write("visible=" + visible);
                out.newLine();
                if (manual != null) {
                    for (Region r : manual) {
                        writeRegionLine(out, 'M', r);
                    }
                }
                if (survey != null) {
                    for (Region r : survey) {
                        writeRegionLine(out, 'S', r);
                    }
                }
            }
            moveAtomically(tmp, file);
            return true;
        } catch (IOException e) {
            ModLog.LOG.warn("Cannot save regions for " + scopeKey, e);
            return false;
        }
    }

    public void delete(String scopeKey) {
        Path file = fileFor(scopeKey);
        if (file == null) return;
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            ModLog.LOG.warn("Cannot delete saved regions for " + scopeKey, e);
        }
    }

    private static void writeRegionLine(BufferedWriter out, char kind, Region r) throws IOException {
        if (r == null) return;
        String name = cleanField(r.name());
        if (name.isEmpty()) return;
        out.write(kind);
        out.write('\t');
        out.write(r.approximate() ? '1' : '0');
        out.write('\t');
        out.write(Integer.toString(r.minX()));
        out.write('\t');
        out.write(Integer.toString(r.minY()));
        out.write('\t');
        out.write(Integer.toString(r.minZ()));
        out.write('\t');
        out.write(Integer.toString(r.maxX()));
        out.write('\t');
        out.write(Integer.toString(r.maxY()));
        out.write('\t');
        out.write(Integer.toString(r.maxZ()));
        out.write('\t');
        out.write(name);
        out.newLine();
    }

    private static Region parseRegionLine(String line) {
        String[] parts = line.split("\t", 9);
        if (parts.length != 9) return null;
        String name = Jv.strip(parts[8]);
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) return null;
        boolean approx;
        if ("1".equals(parts[1])) approx = true;
        else if ("0".equals(parts[1])) approx = false;
        else return null;
        try {
            int minX = Integer.parseInt(parts[2]);
            int minY = Integer.parseInt(parts[3]);
            int minZ = Integer.parseInt(parts[4]);
            int maxX = Integer.parseInt(parts[5]);
            int maxY = Integer.parseInt(parts[6]);
            int maxZ = Integer.parseInt(parts[7]);
            return Region.of(name, approx, minX, minY, minZ, maxX, maxY, maxZ);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String cleanField(String value) {
        if (value == null) return "";
        String cleaned = value.replace('\t', ' ').replace('\r', ' ').replace('\n', ' ');
        return Jv.strip(cleaned);
    }

    private static int parseInt(String raw, int fallback) {
        try {
            return Integer.parseInt(Jv.strip(raw));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static void moveAtomically(Path tmp, Path target) throws IOException {
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String sanitizePrefix(String scopeKey) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < scopeKey.length() && out.length() < 40; i++) {
            char c = scopeKey.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '_') {
                out.append(c);
            } else if (c >= 'A' && c <= 'Z') {
                out.append((char) (c + 32));
            } else if (out.length() > 0 && out.charAt(out.length() - 1) != '_') {
                out.append('_');
            }
        }
        String result = out.toString();
        while (result.endsWith("_")) result = result.substring(0, result.length() - 1);
        return result.isEmpty() ? "world" : result;
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            char[] hex = new char[digest.length * 2];
            final char[] digits = "0123456789abcdef".toCharArray();
            for (int i = 0; i < digest.length; i++) {
                int v = digest[i] & 0xFF;
                hex[i * 2] = digits[v >>> 4];
                hex[i * 2 + 1] = digits[v & 0x0F];
            }
            return new String(hex);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
