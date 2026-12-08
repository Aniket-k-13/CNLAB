import java.io.*;
import java.net.*;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class TCPServer {

    private static final int PORT = 5000;
    private static final int MAX_CLIENTS = 5;

    private static final Map<Integer, ClientHandler> clients =
            new ConcurrentHashMap<>();

    private static final AtomicInteger clientCounter =
            new AtomicInteger(1);

    private static volatile boolean running = true;
    private static ServerSocket serverSocket;
    private static ExecutorService threadPool =
            Executors.newCachedThreadPool();

    public static void main(String[] args) {

        try {
            serverSocket = new ServerSocket(PORT);

            System.out.println("=================================");
            System.out.println(" TCP MULTITHREADED CHAT SERVER");
            System.out.println(" Server started on port " + PORT);
            System.out.println(" Maximum clients: " + MAX_CLIENTS);
            System.out.println("=================================");
            System.out.println("Commands: /shutdown to stop server");
            System.out.println();

            Thread acceptThread = new Thread(() -> {
                while (running) {
                    try {
                        Socket socket = serverSocket.accept();

                        if (clients.size() >= MAX_CLIENTS) {
                            PrintWriter reject = new PrintWriter(
                                    socket.getOutputStream(), true);
                            reject.println("SERVER_FULL");
                            socket.close();
                            continue;
                        }

                        int id = clientCounter.getAndIncrement();
                        ClientHandler handler =
                                new ClientHandler(id, socket);

                        clients.put(id, handler);
                        threadPool.execute(handler);

                        System.out.println(
                                "Client " + id + " connected from "
                                + socket.getInetAddress());

                        broadcast(
                                "Client " + id + " joined the chat.",
                                id);

                    } catch (SocketException e) {
                        if (running) {
                            System.out.println(
                                    "Socket error: " + e.getMessage());
                        }
                        break;
                    } catch (IOException e) {
                        if (running) {
                            System.out.println(
                                    "Connection error: " + e.getMessage());
                        }
                    }
                }
            });

            acceptThread.start();

            BufferedReader console = new BufferedReader(
                    new InputStreamReader(System.in));

            String message;

            while (running && (message = console.readLine()) != null) {
                if (message.equalsIgnoreCase("/shutdown")) {
                    running = false;
                    serverSocket.close();
                    break;
                }

                if (!message.trim().isEmpty()) {
                    broadcast("SERVER: " + message, -1);
                }
            }

        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());

        } finally {
            running = false;

            try {
                if (serverSocket != null && !serverSocket.isClosed()) {
                    serverSocket.close();
                }
            } catch (IOException ignored) {
            }

            for (ClientHandler client : clients.values()) {
                client.closeConnection();
            }

            threadPool.shutdownNow();
            System.out.println("Server stopped.");
        }
    }

    private static void broadcast(String message, int excludedClientId) {
        for (Map.Entry<Integer, ClientHandler> entry
                : clients.entrySet()) {

            if (entry.getKey() != excludedClientId) {
                entry.getValue().send(message);
            }
        }
    }

    private static class ClientHandler implements Runnable {

        private final int id;
        private final Socket socket;
        private PrintWriter out;
        private BufferedReader in;

        ClientHandler(int id, Socket socket) {
            this.id = id;
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));

                out = new PrintWriter(
                        new OutputStreamWriter(socket.getOutputStream()),
                        true);

                send("Welcome! You are Client " + id + ".");
                send("Messages are broadcast to all connected clients.");
                send("Type /quit to leave the chat.");

                String message;

                while ((message = in.readLine()) != null) {
                    if (message.equalsIgnoreCase("/quit")) {
                        break;
                    }

                    if (!message.trim().isEmpty()) {
                        String formatted =
                                "Client " + id + ": " + message;

                        System.out.println(formatted);
                        broadcast(formatted, -1);
                    }
                }

            } catch (IOException e) {
                System.out.println("Client " + id + " disconnected.");

            } finally {
                clients.remove(id);
                closeConnection();

                if (running) {
                    broadcast("Client " + id + " left the chat.", -1);
                }

                System.out.println("Client " + id + " connection closed.");
            }
        }

        synchronized void send(String message) {
            if (out != null) {
                out.println(message);
            }
        }

        void closeConnection() {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }
}