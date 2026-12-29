package io.github.shamanalle.regionlens;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One opt-in pass over the public WorldGuard listing. Never execute server-supplied click events. */
public final class RegionSurvey {
    public static final long INTERVAL = 2_000;
    private static final long SETTLE = 500;
    private static final Pattern TITLE = Pattern.compile(
            "(?iu)^(?:\\[WorldGuard]\\s*)?[^\\p{L}\\d]*+(?:Regions|Регионы|Список регионов|Приваты)"
                    + "(?:\\s+(?:for|для|игрока)\\s+([\\p{L}\\d_\\.\\-]+))?[^\\p{L}\\d]*+$");
    private static final Pattern ROW = Pattern.compile(
            "(?iu)^\\s*\\d{1,8}[.)]\\s+(?:[+\\-]\\s+)?([\\p{L}\\p{N}_.,'+/\\-]{1,100})"
                    + "(?:\\s+\\[(Info|Инфо|Информация)])?(?:\\s+\\[[^\\]]{1,30}])*\\s*$");
    private static final Pattern PAGE = Pattern.compile(
            "(?iu)^(?:[^\\p{L}\\d]*+)(?:page|страница|стр\\.?)\\s*(\\d{1,6})\\s*(?:of|из|/)\\s*(\\d{1,6})[^\\p{L}\\d]*+$");
    private static final Pattern GLOBAL = Pattern.compile(
            "(?imu)^\\s*(?:region|регион)\\s*:\\s*(\\S+)\\s+\\((?:type|тип)\\s*=\\s*(?:global|глобальн\\p{L}*)\\b");
    private static final Pattern DENIED = Pattern.compile(
            "(?iu)(?:no permission|don't have permission|do not have permission|not permitted|not allowed"
                    + "|too (?:many|fast)|slow down|please slow|cooldown|нет прав|нет разрешения|недостаточно прав"
                    + "|слишком часто|подождите перед|нет доступа|не имеете прав)");
    private static final Pattern FORMAT = Pattern.compile("(?i)§[0-9a-fk-orx]");

    private final Map<String, Region> known = new LinkedHashMap<>();
    private final Set<String> seen = new HashSet<>();
    private final Queue<String> pending = new ArrayDeque<>();
    private final WorldGuardReply parser = new WorldGuardReply();
    private int page, pages;
    private boolean running, listing, title, rows, ownOnly, restricted;
    private String expected;
    private long sentAt, lastRow, nextSend;
    private String result;
    private int revision;
    private Region lastUpdated;
    private String lastMissing;

    public Map<String, Region> regions() { return known; }
    public boolean running() { return running; }
    public boolean limited() { return ownOnly || restricted; }
    public String result() { return result; }
    public int page() { return page; }
    public int pages() { return pages; }
    public int revision() { return revision; }
    public Region lastUpdated() { return lastUpdated; }
    public String pollMissing() {
        String missing = lastMissing;
        lastMissing = null;
        return missing;
    }

    public void restore(Collection<Region> saved) {
        clear();
        if (saved == null) return;
        for (Region region : saved) {
            if (region != null) {
                known.put(region.name().toLowerCase(Locale.ROOT), region);
            }
        }
    }

    public void start() {
        clear();
        page = 0;
        pages = 1;
        running = true;
    }

    public void clear() {
        stop(null);
        known.clear();
        ownOnly = restricted = false;
    }

    public void stop(String reason) {
        running = listing = false;
        expected = null;
        lastMissing = null;
        pending.clear();
        seen.clear();
        parser.reset();
        result = reason;
    }

    /** Returns at most one fixed-form command per tick. Timeouts stop the pass without retries. */
    public String next(long now) {
        if (!running) return null;
        if (listing && rows && now - lastRow >= SETTLE) listing = false;
        if (listing || expected != null) {
            if (now - sentAt >= WorldGuardReply.TIMEOUT_MS) stop("interrupted");
            return null;
        }
        if (pending.isEmpty() && page == pages) {
            stop(ownOnly ? "ownOnly" : restricted ? "limited" : "complete");
            return null;
        }
        if (now < nextSend) return null;
        sentAt = now;
        nextSend = now + INTERVAL;
        if (!pending.isEmpty()) {
            expected = pending.remove();
            return "rg info " + expected;
        }
        page++;
        listing = true;
        title = rows = false;
        return "rg list " + page;
    }

    /** Only consume a recognized reply to our own outstanding query. */
    public boolean receive(String message, long now) {
        if (!running || (!listing && expected == null) || message.length() > 65_536) return false;
        String plain = Jv.strip(FORMAT.matcher(message).replaceAll("").replace('\u00a0', ' '));
        if (listing) {
            if (plain.equalsIgnoreCase("No results found.") || plain.equalsIgnoreCase("Ничего не найдено.")) {
                stop("emptyList");
                return false;
            }
            boolean recognized = false;
            boolean foreign = false;
            for (String line : plain.split("\\R")) {
                line = Jv.strip(line);
                if (line.isEmpty()) continue;
                if (line.length() > 1024) { foreign = true; continue; }
                Matcher header = TITLE.matcher(line);
                if (header.matches()) {
                    title = true;
                    ownOnly |= header.group(1) != null;
                    recognized = true;
                    continue;
                }
                if (!title) { foreign = true; continue; }
                Matcher footer = PAGE.matcher(line);
                if (footer.matches()) {
                    int count = Integer.parseInt(footer.group(2));
                    if (Integer.parseInt(footer.group(1)) != page || count < page || count > 10_000) {
                        stop("interrupted");
                        return false;
                    }
                    pages = count;
                    recognized = true;
                    lastRow = now;
                    continue;
                }
                Matcher row = ROW.matcher(line);
                if (!row.matches()) { foreign = true; continue; }
                recognized = rows = true;
                lastRow = now;
                String id = row.group(1);
                if (id.equalsIgnoreCase("__global__")) continue;
                // WorldGuard only adds [Info] when the viewer may look up this region.
                if (row.group(2) == null || id.startsWith("-") || id.startsWith("/")) {
                    restricted = true;
                    continue;
                }
                if (seen.add(id.toLowerCase(Locale.ROOT))) pending.add(id);
            }
            if (recognized) return !foreign;
        } else {
            Matcher global = GLOBAL.matcher(plain);
            if (global.find() && expected.equalsIgnoreCase(global.group(1))) {
                parser.reset();
                expected = null;
                return true;
            }
            if (WorldGuardReply.isNotFound(plain, expected)) {
                known.remove(expected.toLowerCase(Locale.ROOT));
                lastMissing = expected;
                parser.reset();
                expected = null;
                return true;
            }
            var match = parser.accept(plain, now);
            if (match.isPresent() && expected.equalsIgnoreCase(match.get().name())) {
                known.put(expected.toLowerCase(Locale.ROOT), match.get());
                lastUpdated = match.get();
                revision++;
                expected = null;
                return true;
            }
        }
        if (DENIED.matcher(plain).find()) stop("interrupted");
        return false;
    }
}
