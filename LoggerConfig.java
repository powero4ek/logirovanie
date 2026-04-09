// LoggerConfig.java
package com.example.demo;

import java.io.*;
import java.util.Properties;

/**
 * Конфигурация системы логирования
 */
public class LoggerConfig {
    private static final String CONFIG_FILE = "logger.properties";
    private Properties properties;

    public LoggerConfig() {
        properties = new Properties();
        loadConfig();
    }

    private void loadConfig() {
        File configFile = new File(CONFIG_FILE);
        if (configFile.exists()) {
            try (FileInputStream fis = new FileInputStream(configFile)) {
                properties.load(fis);
                System.out.println("Logger configuration loaded from " + CONFIG_FILE);
            } catch (IOException e) {
                System.err.println("Could not load logger config, using defaults: " + e.getMessage());
                setDefaults();
            }
        } else {
            setDefaults();
            saveConfig();
        }
    }

    private void setDefaults() {
        properties.setProperty("log.level", "INFO");
        properties.setProperty("log.console", "true");
        properties.setProperty("log.max.files", "30");
        properties.setProperty("log.directory", "logs");
    }

    private void saveConfig() {
        try (FileOutputStream fos = new FileOutputStream(CONFIG_FILE)) {
            properties.store(fos, "Logger Configuration File");
            System.out.println("Default logger configuration saved to " + CONFIG_FILE);
        } catch (IOException e) {
            System.err.println("Could not save logger config: " + e.getMessage());
        }
    }

    public String getLogLevel() {
        return properties.getProperty("log.level", "INFO");
    }

    public boolean isConsoleOutput() {
        return Boolean.parseBoolean(properties.getProperty("log.console", "true"));
    }

    public int getMaxLogFiles() {
        return Integer.parseInt(properties.getProperty("log.max.files", "30"));
    }

    public String getLogDirectory() {
        return properties.getProperty("log.directory", "logs");
    }
}