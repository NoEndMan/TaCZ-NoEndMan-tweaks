package net.flameslight.tacz_noendman_tweaks.logger;

import net.flameslight.tacz_noendman_tweaks.config.CommonConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.text.MessageFormat;
import java.util.HashSet;
import java.util.Set;

/**
 * The mod's logger: prefixes every line with the mod's name and prints debug lines only when isDebugMod is on.
 */
public class ModLogger {
    private static final Logger LOGGER = LoggerFactory.getLogger("tacz_noendman_tweaks");

    /*
        Messages debugOnce already logged. debugOnce runs on the server and render threads, so the set is never
        changed: each new message publishes a new immutable copy (rare), and reads (every later call) need no lock.
     */
    private static volatile Set<String> loggedOnce = null;

    public static void info(String message, Object ... args) {
        LOGGER.info(buildMessageLog(message), args);
    }

    public static void debug(String message, Object ... args) {
        if (CommonConfig.isDebugMod())
            LOGGER.info(buildMessageLog("[DEBUG]: " + message), args);
    }

    /**
     * Logs a [DEBUG] line once per game session, only when isDebugMod is on.
     */
    public static void debugOnce(String message) {
        if (!CommonConfig.isDebugMod())
            return;

        Set<String> logged = loggedOnce;

        if (logged != null && logged.contains(message))
            return;

        synchronized (ModLogger.class) {
            logged = loggedOnce;

            if (logged != null && logged.contains(message))
                return;

            Set<String> next = logged == null ? new HashSet<>() : new HashSet<>(logged);
            next.add(message);
            loggedOnce = Set.copyOf(next);
        }

        LOGGER.info(buildMessageLog("[DEBUG]: " + message));
    }

    public static void warn(String message, Object ... args) {
        LOGGER.warn(buildMessageLog(message), args);
    }


    public static void error(String message, Object ... args) {
        LOGGER.error(buildMessageLog(message), args);
    }

    public static void error(String message, Throwable error) {
        LOGGER.error(buildMessageLog(message), error);
    }

    private static String buildMessageLog(String message) {
        return MessageFormat.format("{0}: {1}", "TaCZ NoEndMan Tweaks-logger", message);
    }
}
