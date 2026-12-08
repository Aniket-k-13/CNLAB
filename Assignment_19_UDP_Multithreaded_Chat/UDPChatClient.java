import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class UDPChatClient {

    private static final int SERVER_PORT = 5001;
    private static final int BUFFER_SIZE = 2048;

    public static void main(String[] args) {
        String serverHost = args.length > 0 ? args[0] : "localhost";

        try (DatagramSocket socket = new DatagramSocket()) {
            InetAddress serverAddress =
                    InetAddress.getByName(serverHost);

            System.out.println("Connected to UDP chat server at "
                    + serverHost + ":" + SERVER_PORT);
            System.out.println("Type messages to chat.");
            System.out.println("Type /quit to leave.");

            Thread receiver = new Thread(() -> {
                byte[] buffer = new byte[BUFFER_SIZE];

                while (!socket.isClosed()) {
                    try {
                        DatagramPacket packet =
                                new DatagramPacket(buffer, buffer.length);

                        socket.receive(packet);

                        String message = new String(
                                packet.getData(), packet.getOffset(),
                                packet.getLength(), StandardCharsets.UTF_8);

                        System.out.println("\n" + message);
                        System.out.print("You: ");

                    } catch (SocketException e) {
                        break;
                    } catch (IOException e) {
                        if (!socket.isClosed()) {
                            System.out.println(
                                    "Receive error: " + e.getMessage());
                        }
                    }
                }
            });

            receiver.setDaemon(true);
            receiver.start();

            BufferedReader keyboard = new BufferedReader(
                    new InputStreamReader(System.in));

            String message;

            while ((message = keyboard.readLine()) != null) {
                byte[] data = message.getBytes(StandardCharsets.UTF_8);

                DatagramPacket packet = new DatagramPacket(
                        data, data.length, serverAddress, SERVER_PORT);

                socket.send(packet);

                if (message.equalsIgnoreCase("/quit")) {
                    break;
                }

                System.out.print("You: ");
            }

        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }
}
