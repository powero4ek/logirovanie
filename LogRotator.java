// LogRotator.java
package com.example.demo;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;

/**
 * Утилита для ротации и очистки старых логов
 */
public class LogRotator {
    private static final Logger logger = Logger.getInstance();
    private static final String COMPONENT_NAME = "LogRotator";

    public static void cleanupOldLogs(int daysToKeep) {
        logger.info(String.format("Starting log cleanup, keeping logs from last %d days", daysToKeep), COMPONENT_NAME);

        Path logDir = Paths.get("logs");
        if (!Files.exists(logDir)) {
            logger.debug("Log directory does not exist, nothing to clean", COMPONENT_NAME);
            return;
        }

        LocalDate cutoffDate = LocalDate.now().minusDays(daysToKeep);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");

        try {
            Files.list(logDir)
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".log"))
                    .filter(path -> {
                        String fileName = path.getFileName().toString();
                        if (fileName.startsWith("chat_") && fileName.length() >= 17) {
                            try {
                                String dateStr = fileName.substring(5, 13);
                                LocalDate fileDate = LocalDate.parse(dateStr, formatter);
                                return fileDate.isBefore(cutoffDate);
                            } catch (Exception e) {
                                return false;
                            }
                        }
                        return false;
                    })
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                            logger.info(String.format("Deleted old log file: %s", path.getFileName()), COMPONENT_NAME);
                        } catch (IOException e) {
                            logger.error(String.format("Failed to delete log file: %s", path.getFileName()), COMPONENT_NAME, e);
                        }
                    });
        } catch (IOException e) {
            logger.error("Error during log cleanup", COMPONENT_NAME, e);
        }

        logger.info("Log cleanup completed", COMPONENT_NAME);
    }
}