package com.itmecasey.barelysorts.config;

import java.lang.reflect.Method;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Writes to the game log (log4j, which every Minecraft version ships) so migration lines show up in latest.log; falls
 * back to java.util.logging where log4j is not there, such as in unit tests.
 */
final class Log {
    private static final Logger JUL = Logger.getLogger("barelysorts");
    private static final Object LOG4J;
    private static final Method INFO;
    private static final Method WARN;

    static {
        Object logger = null;
        Method info = null;
        Method warn = null;
        try {
            Class<?> manager = Class.forName("org.apache.logging.log4j.LogManager");
            logger = manager.getMethod("getLogger", String.class).invoke(null, "BarelySorts");
            Class<?> type = Class.forName("org.apache.logging.log4j.Logger");
            info = type.getMethod("info", String.class);
            warn = type.getMethod("warn", String.class, Throwable.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            logger = null;
        }
        LOG4J = logger;
        INFO = info;
        WARN = warn;
    }

    private Log() {
    }

    static void info(String message) {
        if (LOG4J != null) {
            try {
                INFO.invoke(LOG4J, message);
                return;
            } catch (ReflectiveOperationException e) {
                // Fall through to java.util.logging.
            }
        }
        JUL.info(message);
    }

    static void warn(String message, Throwable cause) {
        if (LOG4J != null) {
            try {
                WARN.invoke(LOG4J, message, cause);
                return;
            } catch (ReflectiveOperationException e) {
                // Fall through to java.util.logging.
            }
        }
        JUL.log(Level.WARNING, message, cause);
    }

    static void warn(String message) {
        warn(message, null);
    }
}
