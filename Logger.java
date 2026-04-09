// Logger.java
package com.example.demo;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Класс для централизованного логирования приложения
 */
public class Logger {
    private static Logger instance;
    private static final ReentrantLock lock = new ReentrantLock();
    private PrintWriter logWriter;
    private LogLevel currentLogLevel = LogLevel.INFO;
    private boolean consoleOutput = true;

    private static final String LOG_DIRECTORY = "logs";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    public enum LogLevel {
        DEBUG(0, "DEBUG"),
        INFO(1, "INFO"),
        WARNING(2, "WARNING"),
        ERROR(3, "ERROR");

        private final int level;
        private final String name;

        LogLevel(int level, String name) {
            this.level = level;
            this.name = name;
        }

        public int getLevel() { return level; }
        public String getName() { return name; }
    }

    private Logger() {
        try {
            // Создаем директорию для логов, если её нет
            File logDir = new File(LOG_DIRECTORY);
            if (!logDir.exists()) {
                logDir.mkdirs();
            }

            // Создаем файл лога с текущей датой
            String logFileName = LOG_DIRECTORY + File.separator +
                    "chat_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".log";
            logWriter = new PrintWriter(new FileWriter(logFileName, true), true);

            log(LogLevel.INFO, "Logger initialized", "System");
        } catch (IOException e) {
            System.err.println("Failed to initialize logger: " + e.getMessage());
            consoleOutput = true;
        }
    }

    public static Logger getInstance() {
        if (instance == null) {
            lock.lock();
            try {
                if (instance == null) {
                    instance = new Logger();
                }
            } finally {
                lock.unlock();
            }
        }
        return instance;
    }

    public void setLogLevel(LogLevel level) {
        this.currentLogLevel = level;
        log(LogLevel.INFO, "Log level changed to " + level.getName(), "System");
    }

    public void setConsoleOutput(boolean enabled) {
        this.consoleOutput = enabled;
    }

    private void log(LogLevel level, String message, String component) {
        if (level.getLevel() < currentLogLevel.getLevel()) {
            return;
        }

        String timestamp = LocalDateTime.now().format(DATE_FORMATTER);
        String logMessage = String.format("[%s] [%-7s] [%-15s] %s",
                timestamp, level.getName(), component, message);

        // Записываем в файл
        if (logWriter != null) {
            logWriter.println(logMessage);
            logWriter.flush();
        }

        // Выводим в консоль
        if (consoleOutput) {
            if (level == LogLevel.ERROR) {
                System.err.println(logMessage);
            } else {
                System.out.println(logMessage);
            }
        }
    }

    // Удобные методы для логирования из разных компонентов

    public void debug(String message, String component) {
        log(LogLevel.DEBUG, message, component);
    }

    public void info(String message, String component) {
        log(LogLevel.INFO, message, component);
    }

    public void warning(String message, String component) {
        log(LogLevel.WARNING, message, component);
    }

    public void error(String message, String component) {
        log(LogLevel.ERROR, message, component);
    }

    public void error(String message, String component, Throwable throwable) {
        log(LogLevel.ERROR, message + " - " + throwable.toString(), component);
        if (throwable.getStackTrace() != null && consoleOutput) {
            throwable.printStackTrace();
        }
    }

    public void close() {
        if (logWriter != null) {
            info("Closing logger", "System");
            logWriter.close();
        }
    }
}