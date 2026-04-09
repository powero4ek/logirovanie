// ChatApplication.java
package com.example.demo;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.net.Socket;

public class ChatApplication extends JFrame implements ActionListener {
    private static final String HOST_NAME = "localhost";
    private static final int PORT_NUMBER = 8189;
    private static final int FRAME_WIDTH = 500;
    private static final int FRAME_HEIGHT = 400;

    private static final String COMPONENT_NAME = "ChatClient";

    private JTextArea messageDisplay;
    private JTextField textInput;
    private JButton submitButton;
    private BufferedWriter outputStream;
    private BufferedReader inputStream;
    private Socket connection;
    private boolean isConnected = false;

    private Logger logger;

    public ChatApplication() {
        logger = Logger.getInstance();
        logger.info("ChatApplication starting", COMPONENT_NAME);
        setupInterface();
        establishConnection();

        // Добавляем обработчик закрытия окна
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                logger.info("Window closing", COMPONENT_NAME);
                cleanup();
            }
        });
    }

    private void setupInterface() {
        logger.debug("Setting up GUI interface", COMPONENT_NAME);
        setTitle("Двухпользовательский чат");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(FRAME_WIDTH, FRAME_HEIGHT);
        setLocationRelativeTo(null);

        // Область отображения сообщений
        messageDisplay = new JTextArea();
        messageDisplay.setEditable(false);
        messageDisplay.setBackground(new Color(245, 245, 245));
        JScrollPane scrollContainer = new JScrollPane(messageDisplay);
        add(scrollContainer, BorderLayout.CENTER);

        // Панель управления вводом
        JPanel controlPanel = new JPanel(new BorderLayout());
        textInput = new JTextField();
        textInput.addActionListener(this);
        submitButton = new JButton("Отправить");
        submitButton.addActionListener(this);

        controlPanel.add(textInput, BorderLayout.CENTER);
        controlPanel.add(submitButton, BorderLayout.EAST);
        add(controlPanel, BorderLayout.SOUTH);

        setVisible(true);
        logger.debug("GUI interface setup complete", COMPONENT_NAME);
    }

    private void establishConnection() {
        try {
            logger.info(String.format("Attempting to connect to %s:%d", HOST_NAME, PORT_NUMBER), COMPONENT_NAME);
            connection = new Socket(HOST_NAME, PORT_NUMBER);
            outputStream = new BufferedWriter(new OutputStreamWriter(connection.getOutputStream(), "UTF-8"));
            inputStream = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
            isConnected = true;

            logger.info(String.format("Connected successfully to server from %s:%d",
                    connection.getLocalAddress().getHostAddress(), connection.getLocalPort()), COMPONENT_NAME);

            // Запуск потока обработки входящих сообщений
            new Thread(new ServerMessageHandler()).start();

            showMessage("Соединение с сервером установлено");
            logger.debug("Message receiver thread started", COMPONENT_NAME);

        } catch (IOException ex) {
            logger.error("Failed to connect to server", COMPONENT_NAME, ex);
            showMessage("Не удалось подключиться: " + ex.getMessage());
            isConnected = false;
            // Блокируем возможность отправки сообщений
            textInput.setEnabled(false);
            submitButton.setEnabled(false);
        }
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        String userInput = textInput.getText().trim();
        if (!userInput.isEmpty() && isConnected) {
            logger.debug(String.format("User input: %s", userInput.length() > 50 ? userInput.substring(0, 50) + "..." : userInput), COMPONENT_NAME);
            transmitMessage(userInput);
            textInput.setText("");
        } else if (!isConnected) {
            logger.warning("Attempted to send message but not connected", COMPONENT_NAME);
            showMessage("Нет соединения с сервером");
        }
    }

    private void transmitMessage(String text) {
        if (!isConnected || outputStream == null) {
            logger.warning("Cannot transmit message: not connected or output stream is null", COMPONENT_NAME);
            showMessage("Ошибка: нет соединения с сервером");
            return;
        }

        try {
            outputStream.write(text);
            outputStream.newLine();
            outputStream.flush();
            logger.debug("Message transmitted successfully", COMPONENT_NAME);
        } catch (IOException ex) {
            logger.error("Error transmitting message", COMPONENT_NAME, ex);
            showMessage("Ошибка передачи: " + ex.getMessage());
            isConnected = false;
        }
    }

    private void showMessage(String text) {
        SwingUtilities.invokeLater(() -> {
            messageDisplay.append(text + "\n");
            messageDisplay.setCaretPosition(messageDisplay.getDocument().getLength());
        });
    }

    private void cleanup() {
        logger.info("Cleaning up resources", COMPONENT_NAME);
        isConnected = false;
        try {
            if (outputStream != null) {
                outputStream.close();
                logger.debug("Output stream closed", COMPONENT_NAME);
            }
            if (inputStream != null) {
                inputStream.close();
                logger.debug("Input stream closed", COMPONENT_NAME);
            }
            if (connection != null && !connection.isClosed()) {
                connection.close();
                logger.debug("Socket connection closed", COMPONENT_NAME);
            }
        } catch (IOException ex) {
            logger.error("Error during cleanup", COMPONENT_NAME, ex);
        }
    }

    private class ServerMessageHandler implements Runnable {
        @Override
        public void run() {
            logger.debug("Server message handler started", COMPONENT_NAME);
            try {
                String serverResponse;
                while ((serverResponse = inputStream.readLine()) != null) {
                    logger.debug(String.format("Received: %s",
                                    serverResponse.length() > 100 ? serverResponse.substring(0, 100) + "..." : serverResponse),
                            COMPONENT_NAME);
                    showMessage(serverResponse);
                }
            } catch (IOException ex) {
                logger.error("Connection lost or error while reading", COMPONENT_NAME, ex);
                showMessage("Разрыв соединения с сервером");
            } finally {
                isConnected = false;
                try {
                    if (connection != null && !connection.isClosed()) {
                        connection.close();
                        logger.debug("Connection closed in message handler", COMPONENT_NAME);
                    }
                } catch (IOException ex) {
                    logger.error("Error closing connection in message handler", COMPONENT_NAME, ex);
                }
                // Блокируем интерфейс при разрыве соединения
                SwingUtilities.invokeLater(() -> {
                    textInput.setEnabled(false);
                    submitButton.setEnabled(false);
                    logger.info("UI controls disabled due to connection loss", COMPONENT_NAME);
                });
            }
            logger.debug("Server message handler stopped", COMPONENT_NAME);
        }
    }

    public static void main(String[] arguments) {
        SwingUtilities.invokeLater(() -> {
            new ChatApplication();
        });
    }
}