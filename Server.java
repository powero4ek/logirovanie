// Server.java
package com.example.demo;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CopyOnWriteArrayList;

public class Server {
    private static final int PORT = 8189;
    private static CopyOnWriteArrayList<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private static Logger logger;
    private static final String COMPONENT_NAME = "Server";

    public static void main(String[] args) {
        logger = Logger.getInstance();
        logger.info("Server starting...", COMPONENT_NAME);
        logger.info(String.format("Server will listen on port %d", PORT), COMPONENT_NAME);

        // Включаем подробное логирование для сервера
        logger.setLogLevel(Logger.LogLevel.DEBUG);

        System.out.println("Сервер запущен...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            logger.info("Server socket created successfully", COMPONENT_NAME);

            while (clients.size() < 2) {
                logger.debug(String.format("Waiting for client connection... (current clients: %d/2)", clients.size()), COMPONENT_NAME);
                Socket socket = serverSocket.accept();
                String clientInfo = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
                logger.info(String.format("New client connected: %s", clientInfo), COMPONENT_NAME);
                System.out.println("Подключился клиент: " + socket);

                ClientHandler client = new ClientHandler(socket, "User" + (clients.size() + 1));
                clients.add(client);
                logger.debug(String.format("Client added to list. Total clients: %d", clients.size()), COMPONENT_NAME);
                new Thread(client).start();

                if (clients.size() == 2) {
                    String broadcastMsg = "СЕРВЕР: Оба пользователя подключены. Чат начался!";
                    logger.info("Both clients connected. Chat session started.", COMPONENT_NAME);
                    broadcastMessage(broadcastMsg);
                }
            }

            logger.info("Server reached maximum clients, waiting for connections to terminate", COMPONENT_NAME);

            // Ожидаем завершения работы клиентов
            while (!clients.isEmpty()) {
                Thread.sleep(1000);
            }

        } catch (IOException e) {
            logger.error("Server socket error", COMPONENT_NAME, e);
            e.printStackTrace();
        } catch (InterruptedException e) {
            logger.warning("Server thread interrupted", COMPONENT_NAME);
            Thread.currentThread().interrupt();
        } finally {
            logger.info("Server shutting down", COMPONENT_NAME);
            logger.close();
        }
    }

    public static void broadcastMessage(String message) {
        logger.debug(String.format("Broadcasting message to %d clients: %s", clients.size(),
                message.length() > 100 ? message.substring(0, 100) + "..." : message), COMPONENT_NAME);
        System.out.println(message);

        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
    }

    public static void removeClient(ClientHandler client) {
        String clientName = client.getClientName();
        logger.info(String.format("Removing client: %s", clientName), COMPONENT_NAME);
        clients.remove(client);
        String broadcastMsg = "СЕРВЕР: " + clientName + " покинул чат";
        broadcastMessage(broadcastMsg);
        logger.debug(String.format("Client removed. Remaining clients: %d", clients.size()), COMPONENT_NAME);
    }
}

class ClientHandler implements Runnable {
    private Socket socket;
    private BufferedReader in;
    private BufferedWriter out;
    private String clientName;
    private Logger logger;
    private static final String COMPONENT_NAME = "ClientHandler";

    public ClientHandler(Socket socket, String name) throws IOException {
        this.socket = socket;
        this.clientName = name;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
        this.out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"));
        this.logger = Logger.getInstance();

        String clientAddress = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
        logger.info(String.format("ClientHandler created for %s (%s)", name, clientAddress), COMPONENT_NAME);
    }

    @Override
    public void run() {
        logger.info(String.format("Starting message processing for client %s", clientName), COMPONENT_NAME);

        try {
            sendMessage("СЕРВЕР: Добро пожаловать в чат! Вы: " + clientName);
            sendMessage("СЕРВЕР: Ожидаем второго пользователя...");
            logger.debug(String.format("Welcome messages sent to %s", clientName), COMPONENT_NAME);

            String message;
            while ((message = in.readLine()) != null) {
                logger.debug(String.format("Received from %s: %s", clientName,
                        message.length() > 100 ? message.substring(0, 100) + "..." : message), COMPONENT_NAME);
                String formattedMessage = clientName + ": " + message;
                Server.broadcastMessage(formattedMessage);
            }
        } catch (IOException e) {
            logger.error(String.format("Error in client handler for %s", clientName), COMPONENT_NAME, e);
            System.out.println("Ошибка клиента " + clientName + ": " + e.getMessage());
        } finally {
            try {
                logger.info(String.format("Closing connection for client %s", clientName), COMPONENT_NAME);
                socket.close();
                logger.debug(String.format("Socket closed for %s", clientName), COMPONENT_NAME);
            } catch (IOException e) {
                logger.error(String.format("Error closing socket for %s", clientName), COMPONENT_NAME, e);
                e.printStackTrace();
            }
            Server.removeClient(this);
        }

        logger.info(String.format("Client handler stopped for %s", clientName), COMPONENT_NAME);
    }

    public void sendMessage(String message) {
        try {
            out.write(message);
            out.newLine();
            out.flush();
            logger.debug(String.format("Sent to %s: %s", clientName,
                    message.length() > 100 ? message.substring(0, 100) + "..." : message), COMPONENT_NAME);
        } catch (IOException e) {
            logger.error(String.format("Error sending message to %s", clientName), COMPONENT_NAME, e);
            System.out.println("Ошибка отправки сообщения клиенту " + clientName + ": " + e.getMessage());
        }
    }

    public String getClientName() {
        return clientName;
    }
}