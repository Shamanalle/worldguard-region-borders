package io.github.shamanalle.regionlens;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Accepts system messages only. A single response can span several packets. */
public final class WorldGuardReply {
    public enum EventKind {
        REGION,
        REMOVED,
        NOT_FOUND,
        NO_REGION_HERE,
        UPDATED
    }

    public static final class Event {
        private final EventKind kind;
        private final Region region;
        private final List<String> ids;
        private final boolean fromOwnCommand;

        private Event(EventKind kind, Region region, List<String> ids, boolean fromOwnCommand) {
            this.kind = kind;
            this.region = region;
            this.ids = ids;
            this.fromOwnCommand = fromOwnCommand;
        }

        public static Event region(Region region) {
            return new Event(EventKind.REGION, region, Collections.singletonList(region.name()), false);
        }

        public static Event removed(String id) {
            return new Event(EventKind.REMOVED, null, Collections.singletonList(id), false);
        }

        public static Event removedAll(List<String> ids) {
            return new Event(EventKind.REMOVED, null, Collections.unmodifiableList(new ArrayList<>(ids)), false);
        }

        public static Event notFound(String id) {
            return new Event(EventKind.NOT_FOUND, null, Collections.singletonList(id), false);
        }

        public static Event noRegionHere() {
            return new Event(EventKind.NO_REGION_HERE, null, Collections.emptyList(), false);
        }

        public static Event updated(String id, boolean fromOwnCommand) {
            return new Event(EventKind.UPDATED, null, Collections.singletonList(id), fromOwnCommand);
        }

        public EventKind kind() { return kind; }
        public Region region() { return region; }
        public String id() { return ids.isEmpty() ? null : ids.get(0); }
        public List<String> ids() { return ids; }
        public boolean fromOwnCommand() { return fromOwnCommand; }
    }

    private enum Mutation { REMOVE, UPSERT }

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final String ID = "[\\p{L}\\p{N}_.,'+/\\-]{1,100}";
    private static final String ID_IN_QUOTES = "[\\p{L}\\p{N}_.,+/\\-]{1,100}";
    private static final String ID_BARE = "[\\p{L}\\p{N}_,'+/\\-](?:[\\p{L}\\p{N}_.,'+/\\-]{0,98}[\\p{L}\\p{N}_,'+/\\-])?";
    private static final String OPT_FLAGS = "(?:\\s+-w\\s+\\S+|\\s+-[a-z])*";
    private static final String PREFIX = "^\\s*(?:\\[[^\\]\\r\\n]{1,40}\\]\\s*)?(?:[»>•|*\\-]\\s*)?";
    private static final String QID_NC = "(?:'" + ID_IN_QUOTES + "'|\"" + ID_IN_QUOTES + "\"|«" + ID_IN_QUOTES + "»|" + ID_BARE + ")";
    private static final String QUOTED_ID = "(" + QID_NC + ")";
    private static final String QUOTED_ID_LIST = "(" + QID_NC + "(?:\\s*,\\s*" + QID_NC + ")*)";

    private static final Pattern INFO_COMMAND = Pattern.compile(
            "^/?(?:worldguard:)?(?:rg|region)\\s+(?:i|info)" + OPT_FLAGS + "(?:\\s+(" + ID + "))?" + OPT_FLAGS + "\\s*$", FLAGS);
    private static final Pattern REMOVE_COMMAND = Pattern.compile(
            "^/?(?:worldguard:)?(?:rg|region)\\s+(?:remove|rem|delete|del)" + OPT_FLAGS + "\\s+(" + ID + ")" + OPT_FLAGS + "\\s*$", FLAGS);
    private static final Pattern UPSERT_COMMAND = Pattern.compile(
            "^/?(?:worldguard:)?(?:rg|region)\\s+(?:claim|define|def|d|redefine|update|move)" + OPT_FLAGS + "\\s+(" + ID + ")(?:\\s+.*)?$", FLAGS);

    private static final Pattern ANY_RG_COMMAND = Pattern.compile(
            "^/?(?:worldguard:)?(?:rg|region)\\s+.*", FLAGS);

    private static final Pattern HEADER = Pattern.compile(PREFIX
            + "(?:region|регион|приват|название региона)\\s*[:=]\\s*(" + ID + ")", FLAGS);
    private static final Pattern TYPE = Pattern.compile(
            "(?:type|тип)\\s*[:=]\\s*([\\p{L}0-9_\\-]+)", FLAGS);
    private static final String TRIPLE =
            "[\\[(]?\\s*([+-]?\\d{1,10})[,;\\s]+([+-]?\\d{1,10})[,;\\s]+([+-]?\\d{1,10})\\s*[])]?";
    private static final Pattern BOUNDS = Pattern.compile(PREFIX
            + "(?:bounds|границы|границы региона|координаты|размеры|пределы)\\s*[:=]\\s*"
            + TRIPLE + "\\s*(?:-+>|=>|→|—|–|-|до|to)\\s*" + TRIPLE + "(?!\\d)", FLAGS);
    private static final Pattern FORMATTING = Pattern.compile("§[0-9a-fk-orx]", FLAGS);

    // Filter out member/owner/flag/priority/error messages so they never trigger region removal or refresh.
    private static final Pattern NON_REGION_CHANGE = Pattern.compile(
            "(?:\\b(?:member|members|owner|owners|flag|flags|priority|from)\\b"
                    + "|участник|владел|флаг|родител|приоритет|(?:^|\\s)из\\s+)", FLAGS);
    private static final Pattern ERROR_TEXT = Pattern.compile(
            "(?:no permission|don't have permission|do not have permission|not permitted|not allowed"
                    + "|cannot|can't|couldn't|could not|failed|error|overlap|too many|max regions"
                    + "|нет прав|недостаточно прав|нельзя|ошибка|не удалось|пересека|лимит)", FLAGS);

    // Region removed confirmations (EN + RU), including WorldGuard 7 multi-region `Successfully removed parent, child.`
    private static final Pattern REMOVED_NAMED = Pattern.compile(PREFIX
            + "(?:(?:successfully\\s+)?(?:removed|deleted)\\s+(?:the\\s+)?(?:regions?\\s+)?" + QUOTED_ID_LIST
            + "|(?:the\\s+)?region\\s+" + QUOTED_ID + "\\s+(?:has\\s+been\\s+|was\\s+)?(?:successfully\\s+)?(?:removed|deleted)"
            + "|(?:вы\\s+)?(?:успешно\\s+)?(?:удалили|удалён|удален|удалено)\\s+(?:(?:регион|приват)\\s+)?" + QUOTED_ID_LIST
            + "|(?:регион|приват)\\s+" + QUOTED_ID + "\\s+(?:был\\s+)?(?:успешно\\s+)?(?:удалён|удален))\\s*[.!]?\\s*$", FLAGS);
    private static final Pattern REMOVED_UNNAMED = Pattern.compile(PREFIX
            + "(?:(?:the\\s+)?region\\s+(?:has\\s+been\\s+|was\\s+)?(?:successfully\\s+)?(?:removed|deleted)"
            + "|(?:регион|приват)\\s+(?:был\\s+)?(?:успешно\\s+)?(?:удалён|удален))\\s*[.!]?\\s*$", FLAGS);

    // Region not found replies (EN + RU)
    private static final Pattern NOT_FOUND_NAMED = Pattern.compile(PREFIX
            + "(?:no\\s+region\\s+(?:could\\s+be\\s+found\\s+with\\s+the\\s+name\\s+of|named|with\\s+the\\s+name(?:\\s+of)?)\\s+" + QUOTED_ID
            + "(?:\\s+(?:was\\s+found|could\\s+be\\s+found))?"
            + "|could\\s+not\\s+find\\s+a\\s+region\\s+(?:named|with\\s+the\\s+name(?:\\s+of)?)\\s+" + QUOTED_ID
            + "|(?:the\\s+)?region\\s+" + QUOTED_ID + "\\s+(?:does\\s+not\\s+exist|was\\s+not\\s+found|not\\s+found|could\\s+not\\s+be\\s+found)"
            + "|(?:регион|приват)(?:\\s+с\\s+(?:названием|именем))?\\s+" + QUOTED_ID + "\\s+(?:не\\s+найден|не\\s+существует))\\s*[.!]?\\s*$", FLAGS);
    private static final Pattern NOT_FOUND_UNNAMED = Pattern.compile(PREFIX
            + "(?:could\\s+not\\s+find\\s+a\\s+region\\s+by\\s+that\\s+id"
            + "|no\\s+region\\s+(?:with\\s+that\\s+(?:name|id)\\s+)?(?:was\\s+)?found"
            + "|(?:регион|приват)(?:\\s+с\\s+таким\\s+(?:названием|именем))?\\s+не\\s+найден"
            + "|не\\s+удалось\\s+найти\\s+(?:регион|приват)(?:\\s+с\\s+таким\\s+(?:названием|именем))?)\\s*[.!]?\\s*$", FLAGS);

    // "You're not standing in a region / any regions" replies (EN + RU)
    private static final Pattern NO_REGION_HERE = Pattern.compile(PREFIX
            + "(?:you(?:'re|\\s+are)\\s+not\\s+(?:standing\\s+)?in\\s+(?:a\\s+region|any\\s+regions?)"
            + "|no\\s+applicable\\s+regions|there\\s+are\\s+no\\s+regions\\s+here"
            + "|вы\\s+не\\s+(?:находитесь\\s+|стоите\\s+)?в\\s+(?:регионе|привате|каком-либо\\s+регионе)"
            + "|здесь\\s+нет\\s+(?:регионов|приватов)|нет\\s+(?:доступных\\s+)?(?:регионов|приватов))(?:\\s*[.!,].*)?\\s*$", FLAGS);

    // Region created / claimed / area redefined confirmations (EN + RU)
    private static final Pattern AREA_UPDATED_NAMED = Pattern.compile(PREFIX
            + "(?:a\\s+new\\s+region\\s+has\\s+been\\s+(?:made|created|claimed)\\s+named\\s+" + QUOTED_ID
            + "|(?:new\\s+)?region\\s+" + QUOTED_ID + "\\s+(?:has\\s+been\\s+)?(?:created|claimed|redefined|updated\\s+with\\s+(?:a\\s+)?new\\s+area)"
            + "|(?:вы\\s+)?(?:успешно\\s+)?заприватили\\s+(?:(?:регион|приват)\\s+)?" + QUOTED_ID
            + "|(?:создан\\s+новый|новый)\\s+(?:регион|приват)(?:\\s+с\\s+(?:названием|именем))?\\s+" + QUOTED_ID + "(?:\\s+создан)?"
            + "|(?:регион|приват)\\s+" + QUOTED_ID + "\\s+(?:успешно\\s+)?(?:создан|запривачен|переопределён|переопределен)"
            + "|границы\\s+(?:региона|привата)\\s+" + QUOTED_ID + "\\s+(?:успешно\\s+)?обновлены)\\s*[.!]?\\s*$", FLAGS);
    private static final Pattern GENERIC_UPDATED_NAMED = Pattern.compile(PREFIX
            + "(?:(?:the\\s+)?region\\s+" + QUOTED_ID + "\\s+(?:has\\s+been\\s+)?(?:successfully\\s+)?updated"
            + "|(?:регион|приват)\\s+" + QUOTED_ID + "\\s+(?:успешно\\s+)?(?:обновлён|обновлен))\\s*[.!]?\\s*$", FLAGS);
    private static final Pattern GENERIC_UPDATED_UNNAMED = Pattern.compile(PREFIX
            + "(?:(?:the\\s+)?region\\s+(?:has\\s+been\\s+)?(?:successfully\\s+)?(?:created|claimed|updated|redefined)"
            + "|(?:регион|приват)\\s+(?:успешно\\s+)?(?:создан|запривачен|обновлён|обновлен|переопределён|переопределен))\\s*[.!]?\\s*$", FLAGS);

    public static final long TIMEOUT_MS = 7000;
    private String name;
    private boolean approximate;
    private boolean global;
    private boolean requested;
    private long started;
    private Mutation mutation;
    private String mutationName;
    private long mutationAt;

    public void command(String command, long now) {
        if (command == null) return;
        Matcher info = INFO_COMMAND.matcher(command);
        if (info.matches()) {
            resetInfo();
            requested = true;
            name = info.group(1);
            started = now;
            return;
        }
        Matcher remove = REMOVE_COMMAND.matcher(command);
        if (remove.matches()) {
            String target = remove.group(1);
            if (!target.startsWith("-")) {
                mutation = Mutation.REMOVE;
                mutationName = target;
                mutationAt = now;
            }
            return;
        }
        Matcher upsert = UPSERT_COMMAND.matcher(command);
        if (upsert.matches()) {
            String target = upsert.group(1);
            if (!target.startsWith("-")) {
                mutation = Mutation.UPSERT;
                mutationName = target;
                mutationAt = now;
            }
            return;
        }
        if (ANY_RG_COMMAND.matcher(command).matches()) {
            clearMutation();
        }
    }

    public boolean expire(long now) {
        if (mutation != null && now - mutationAt > TIMEOUT_MS) {
            clearMutation();
        }
        if (now - started <= TIMEOUT_MS) return false;
        boolean warn = requested;
        resetInfo();
        return warn;
    }

    public void reset() {
        resetInfo();
        clearMutation();
    }

    private void resetInfo() {
        name = null;
        approximate = false;
        global = false;
        requested = false;
    }

    private void clearMutation() {
        mutation = null;
        mutationName = null;
    }

    public Optional<Region> accept(String message, long now) {
        Optional<Event> event = acceptEvent(message, now);
        if (event.isPresent() && event.get().kind() == EventKind.REGION) {
            return Optional.of(event.get().region());
        }
        return Optional.empty();
    }

    public Optional<Event> acceptEvent(String message, long now) {
        if (message == null || message.length() > 65_536) return Optional.empty();
        expire(now);
        String plain = FORMATTING.matcher(message).replaceAll("").replace('\u00a0', ' ');
        for (String line : plain.split("\\R")) {
            if (line.length() > 1024) continue;
            Matcher header = HEADER.matcher(line);
            if (header.find()) {
                String foundName = header.group(1);
                if (requested && name == null && isGlobalId(foundName)) {
                    resetInfo();
                    return Optional.of(Event.noRegionHere());
                }
                name = foundName;
                started = now;
                global = isGlobalId(foundName);
                approximate = false;
                readType(line);
                continue;
            }
            if (name != null || requested) {
                if (Jv.stripLeading(line).matches("(?iu)^(?:type|тип)\\s*[:=].*")) readType(line);
                Matcher bounds = BOUNDS.matcher(line);
                if (bounds.find()) {
                    try {
                        if (global || "__global__".equalsIgnoreCase(name)) return Optional.empty();
                        return Optional.of(Event.region(Region.of(name == null ? "?" : name, approximate,
                                number(bounds, 1), number(bounds, 2), number(bounds, 3),
                                number(bounds, 4), number(bounds, 5), number(bounds, 6))));
                    } catch (IllegalArgumentException invalid) {
                        return Optional.empty();
                    } finally {
                        resetInfo();
                    }
                }
            }
            Optional<Event> status = parseStatusLine(line, now);
            if (status.isPresent()) return status;
        }
        return Optional.empty();
    }

    private Optional<Event> parseStatusLine(String line, long now) {
        String trimmed = Jv.strip(line);
        if (trimmed.isEmpty()) return Optional.empty();

        // 1. Not found (explicit region name or matching our outstanding /rg info <id> / mutation)
        String notFoundId = firstId(NOT_FOUND_NAMED.matcher(trimmed));
        if (notFoundId != null) {
            if (isGlobalId(notFoundId)) {
                if (requested && name == null) {
                    resetInfo();
                    return Optional.of(Event.noRegionHere());
                }
                return Optional.empty();
            }
            resetInfo();
            clearMutation();
            return Optional.of(Event.notFound(notFoundId));
        }
        if (NOT_FOUND_UNNAMED.matcher(trimmed).matches()) {
            String target = (requested && name != null) ? name
                    : (mutation != null && now - mutationAt <= TIMEOUT_MS ? mutationName : null);
            if (target != null && !isGlobalId(target)) {
                resetInfo();
                clearMutation();
                return Optional.of(Event.notFound(target));
            }
        }

        // 2. "You're not standing in a region / any regions" on an unnamed /rg info (U) request
        if (requested && name == null && NO_REGION_HERE.matcher(trimmed).matches()) {
            resetInfo();
            return Optional.of(Event.noRegionHere());
        }

        // Ignore errors and non-boundary messages (members, owners, flags, parents, priority)
        if (ERROR_TEXT.matcher(trimmed).find() || NON_REGION_CHANGE.matcher(trimmed).find()) {
            return Optional.empty();
        }

        // 3. Region removed confirmations (single or comma-separated list from `/rg remove -f`)
        String removedRaw = firstRawGroup(REMOVED_NAMED.matcher(trimmed));
        if (removedRaw != null) {
            List<String> removedIds = parseIdList(removedRaw);
            if (!removedIds.isEmpty()) {
                for (String rid : removedIds) {
                    if (rid.equalsIgnoreCase(name)) resetInfo();
                }
                clearMutation();
                return Optional.of(Event.removedAll(removedIds));
            }
        }
        if (mutation == Mutation.REMOVE && mutationName != null && now - mutationAt <= TIMEOUT_MS
                && REMOVED_UNNAMED.matcher(trimmed).matches()) {
            String id = mutationName;
            clearMutation();
            if (!isGlobalId(id)) return Optional.of(Event.removed(id));
        }

        // 4. Region created / claimed / area redefined confirmations
        boolean ownUpsert = mutation == Mutation.UPSERT && mutationName != null && now - mutationAt <= TIMEOUT_MS;
        String updatedId = firstId(AREA_UPDATED_NAMED.matcher(trimmed));
        if (updatedId != null && !isGlobalId(updatedId)) {
            boolean matchesOwn = ownUpsert && updatedId.equalsIgnoreCase(mutationName);
            if (matchesOwn) clearMutation();
            return Optional.of(Event.updated(updatedId, matchesOwn));
        }
        if (ownUpsert) {
            String genericId = firstId(GENERIC_UPDATED_NAMED.matcher(trimmed));
            if (genericId != null && genericId.equalsIgnoreCase(mutationName) && !isGlobalId(genericId)) {
                clearMutation();
                return Optional.of(Event.updated(genericId, true));
            }
            if (GENERIC_UPDATED_UNNAMED.matcher(trimmed).matches() && !isGlobalId(mutationName)) {
                String id = mutationName;
                clearMutation();
                return Optional.of(Event.updated(id, true));
            }
        }
        return Optional.empty();
    }

    /** Checks whether a plain (unformatted) system message states that {@code expectedId} does not exist. */
    public static boolean isNotFound(String plain, String expectedId) {
        if (plain == null || expectedId == null) return false;
        for (String line : plain.split("\\R")) {
            String trimmed = Jv.strip(line);
            if (trimmed.isEmpty() || trimmed.length() > 1024) continue;
            String named = firstId(NOT_FOUND_NAMED.matcher(trimmed));
            if (named != null && named.equalsIgnoreCase(expectedId)) return true;
            if (NOT_FOUND_UNNAMED.matcher(trimmed).matches()) return true;
        }
        return false;
    }

    private static String firstRawGroup(Matcher matcher) {
        if (!matcher.matches()) return null;
        for (int i = 1; i <= matcher.groupCount(); i++) {
            String g = matcher.group(i);
            if (g != null && !g.isEmpty()) return g;
        }
        return null;
    }

    private static String firstId(Matcher matcher) {
        String raw = firstRawGroup(matcher);
        return raw == null ? null : unquote(raw);
    }

    private static List<String> parseIdList(String raw) {
        List<String> out = new ArrayList<>();
        for (String part : raw.split(",")) {
            String id = unquote(Jv.strip(part));
            if (!id.isEmpty() && !isGlobalId(id)) {
                out.add(id);
            }
        }
        return out;
    }

    private static String unquote(String token) {
        if (token.length() >= 2) {
            char first = token.charAt(0);
            char last = token.charAt(token.length() - 1);
            if ((first == '\'' && last == '\'')
                    || (first == '"' && last == '"')
                    || (first == '«' && last == '»')) {
                return token.substring(1, token.length() - 1);
            }
        }
        return token;
    }

    private static boolean isGlobalId(String id) {
        return "__global__".equalsIgnoreCase(id);
    }

    private void readType(String line) {
        Matcher type = TYPE.matcher(line);
        if (!type.find()) return;
        String value = type.group(1);
        global |= value.matches("(?iu)global|глобальн.*");
        approximate = !value.matches("(?iu)cuboid|кубоид|куб|прямоугольн.*");
    }

    private static int number(Matcher match, int index) {
        return Integer.parseInt(match.group(index));
    }
}
