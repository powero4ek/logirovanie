// TCPConnection.java
package com.example.demo;

import java.io.*;
import java.net.Socket;
import java.nio.charset.Charset;

/**
 * Класс представляет TCP-соединение
 */
public class TCPConnection {
    private final Socket socket;
    private final Thread thread;
    private final TCPConnectionListener eventListener;
    private final BufferedReader in;
    private final BufferedWriter out;
    private final Logger logger;
    private static final String COMPONENT_NAME = "TCPConnection";
    private volatile boolean isRunning = true;

    public TCPConnection(TCPConnectionListener eventListener, String ipAddress, int port) throws IOException {
        this(eventListener, new Socket(ipAddress, port));
    }

    public TCPConnection(TCPConnectionListener eventListener, Socket socket) throws IOException {
        this.logger = Logger.getInstance();
        this.eventListener = eventListener;
        this.socket = socket;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), Charset.forName("UTF-8")));
        this.out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), Charset.forName("UTF-8")));

        logger.info(String.format("TCPConnection created: %s:%d", socket.getInetAddress().getHostAddress(), socket.getPort()), COMPONENT_NAME);

        this.thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    eventListener.onConnectionReady(TCPConnection.this);
                    logger.debug("Connection ready event fired", COMPONENT_NAME);

                    String receivedLine;
                    while (isRunning && (receivedLine = in.readLine()) != null) {
                        logger.debug(String.format("Received line: %s",
                                        receivedLine.length() > 100 ? receivedLine.substring(0, 100) + "..." : receivedLine),
                                COMPONENT_NAME);
                        eventListener.onReceiveString(TCPConnection.this, receivedLine);
                    }
                } catch (IOException e) {
                    if (isRunning) {
                        logger.error("IOException in connection thread", COMPONENT_NAME, e);
                        eventListener.onException(TCPConnection.this, e);
                    }
                } finally {
                    if (isRunning) {
                        logger.info("Connection thread terminating", COMPONENT_NAME);
                        eventListener.onDisconnect(TCPConnection.this);
                    }
                    disconnect();
                }
            }
        });
        thread.start();
        logger.debug("Connection thread started", COMPONENT_NAME);
    }

    public synchronized void sendString(String value) {
        try {
            out.write(value + "\r\n");
            out.flush();
            logger.debug(String.format("Sent: %s", value.length() > 100 ? value.substring(0, 100) + "..." : value), COMPONENT_NAME);
        } catch (IOException e) {
            logger.error("Error sending string", COMPONENT_NAME, e);
            eventListener.onException(this, e);
            disconnect();
        }
    }

    private synchronized void disconnect() {
        if (!isRunning) return;

        logger.info("Disconnecting", COMPONENT_NAME);
        isRunning = false;
        thread.interrupt();
        try {
            if (!socket.isClosed()) {
                socket.close();
                logger.debug("Socket closed", COMPONENT_NAME);
            }
        } catch (IOException e) {
            logger.error("Error closing socket", COMPONENT_NAME, e);
            eventListener.onException(this, e);
        }
    }

    @Override
    public String toString() {
        return "TCPConnection: " + socket.getInetAddress() + ": " + socket.getPort();
    }
}