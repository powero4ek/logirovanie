// SecondClient.java
package com.example.demo;

public class SecondClient {
    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            Logger logger = Logger.getInstance();
            logger.info("Starting second client instance", "SecondClient");
            new ChatApplication();
        });
    }
}