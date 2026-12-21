package io.github.shamanalle.regionlens;

import java.util.logging.Level;

/** Writes to SLF4J (MC 1.18+), Log4j 2 (MC 1.16-1.17), or java.util.logging. */
public final class ModLog {
    private interface Sink {
        void warn(String message, Throwable error);
    }

    public static final ModLog LOG = new ModLog("WorldGuard: Region Borders");
    private final Sink sink;

    private ModLog(String name) {
        Sink chosen;
        try {
            Class.forName("org.slf4j.LoggerFactory");
            chosen = Slf4j.of(name);
        } catch (Throwable t) {
            try {
                Class.forName("org.apache.logging.log4j.LogManager");
                chosen = Log4j.of(name);
            } catch (Throwable t2) {
                chosen = Jul.of(name);
            }
        }
        this.sink = chosen;
    }

    public void warn(String message, Throwable error) {
        sink.warn(message, error);
    }

    private static final class Slf4j {
        static Sink of(String name) {
            org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(name);
            return logger::warn;
        }
    }

    private static final class Log4j {
        static Sink of(String name) {
            org.apache.logging.log4j.Logger logger = org.apache.logging.log4j.LogManager.getLogger(name);
            return logger::warn;
        }
    }

    private static final class Jul {
        static Sink of(String name) {
            java.util.logging.Logger logger = java.util.logging.Logger.getLogger(name);
            return (message, error) -> logger.log(Level.WARNING, message, error);
        }
    }
}
