import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class UDPChatServer {

    private static final int PORT = 5001;
    private static final int BUFFER_SIZE = 2048;

    private static final Set<SocketAddress> clients =
            ConcurrentHashMap.newKeySet();

    private static volatile boolean running = true;
    private static DatagramSocket socket;

    public static void main(String[] args) {
        try {
            socket = new DatagramSocket(PORT);

            System.out.println("UDP Chat Server started on port " + PORT);
            System.out.println("Waiting for clients...");
            System.out.println("Type /shutdown to stop the server.");

            Thread receiver = new Thread(() -> {
                byte[] buffer = new byte[BUFFER_SIZE];

                while (running) {
                    try {
                        DatagramPacket packet =
                                new DatagramPacket(buffer, buffer.length);

                        socket.receive(packet);

                        String message = new String(
                                packet.getData(), packet.getOffset(),
                                packet.getLength(),
                                java.nio.charset.StandardCharsets.UTF_8);

                        SocketAddress address = packet.getSocketAddress();

                        boolean newClient = clients.add(address);

                        if (newClient) {
                            System.out.println("Client joined: " + address);
                            sendMessage("Welcome to UDP Chat!", address);
                        }

                        if (message.equalsIgnoreCase("/quit")) {
                            clients.remove(address);
                            System.out.println("Client left: " + address);
                            broadcast("A client has left the chat.");
                            continue;
                        }

                        if (!message.trim().isEmpty()) {
                            String formatted =
                                    address + ": " + message;

                            System.out.println(formatted);
                            broadcast(formatted);
                        }

                    } catch (SocketException e) {
                        if (running) {
                            System.out.println("Socket error: " + e.getMessage());
                        }
                        break;
                    } catch (IOException e) {
                        if (running) {
                            System.out.println("Receive error: " + e.getMessage());
                        }
                    }
                }
            });

            receiver.start();

            BufferedReader keyboard = new BufferedReader(
                    new InputStreamReader(System.in));

            String message;
            while (running && (message = keyboard.readLine()) != null) {
                if (message.equalsIgnoreCase("/shutdown")) {
                    running = false;
                    socket.close();
                    break;
                }

                if (!message.trim().isEmpty()) {
                    broadcast("SERVER: " + message);
                }
            }

        } catch (SocketException e) {
            System.out.println("Could not start server: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        } finally {
            running = false;
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            System.out.println("UDP Chat Server stopped.");
        }
    }

    private static void sendMessage(String message, SocketAddress address) {
        try {
            byte[] data = message.getBytes(
                    java.nio.charset.StandardCharsets.UTF_8);

            DatagramPacket packet =
                    new DatagramPacket(data, data.length, address);

            socket.send(packet);
        } catch (IOException e) {
            System.out.println("Send error: " + e.getMessage());
        }
    }

    private static void broadcast(String message) {
        for (SocketAddress client : clients) {
            sendMessage(message, client);
        }
    }
}
