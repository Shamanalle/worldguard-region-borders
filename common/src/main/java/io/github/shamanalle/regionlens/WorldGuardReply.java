package io.github.shamanalle.regionlens;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Accepts system messages only. A single response can span several packets. */
public final class WorldGuardReply {
    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final String ID = "[\\p{L}\\p{N}_.,'+/\\-]{1,100}";
    private static final String PREFIX = "^\\s*(?:\\[[^\\]\\r\\n]{1,40}\\]\\s*)?(?:[»>•|*\\-]\\s*)?";
    private static final Pattern COMMAND = Pattern.compile(
            "^/?(?:worldguard:)?(?:rg|region)\\s+(?:i|info)(?:\\s+(" + ID + "))?\\s*$", FLAGS);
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
    public static final long TIMEOUT_MS = 7000;
    private String name;
    private boolean approximate;
    private boolean global;
    private boolean requested;
    private long started;

    public void command(String command, long now) {
        Matcher match = COMMAND.matcher(command);
        if (!match.matches()) return;
        reset();
        requested = true;
        name = match.group(1);
        started = now;
    }

    public boolean expire(long now) {
        if (now - started <= TIMEOUT_MS) return false;
        boolean warn = requested;
        reset();
        return warn;
    }

    public void reset() {
        name = null;
        approximate = false;
        global = false;
        requested = false;
    }

    public Optional<Region> accept(String message, long now) {
        if (message.length() > 65_536) return Optional.empty();
        expire(now);
        for (String line : FORMATTING.matcher(message).replaceAll("").replace('\u00a0', ' ').split("\\R")) {
            if (line.length() > 1024) continue;
            Matcher header = HEADER.matcher(line);
            if (header.find()) {
                name = header.group(1);
                started = now;
                global = name.equalsIgnoreCase("__global__");
                approximate = false;
                readType(line);
                continue;
            }
            if (name == null && !requested) continue;
            if (Jv.stripLeading(line).matches("(?iu)^(?:type|тип)\\s*[:=].*")) readType(line);
            Matcher bounds = BOUNDS.matcher(line);
            if (!bounds.find()) continue;
            try {
                if (global || "__global__".equalsIgnoreCase(name)) return Optional.empty();
                return Optional.of(Region.of(name == null ? "?" : name, approximate,
                        number(bounds, 1), number(bounds, 2), number(bounds, 3),
                        number(bounds, 4), number(bounds, 5), number(bounds, 6)));
            } catch (IllegalArgumentException invalid) {
                return Optional.empty();
            } finally {
                reset();
            }
        }
        return Optional.empty();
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
