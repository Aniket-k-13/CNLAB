import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Random;

public class Server {
    private static final int PORT = 5002;
    private static final int BUFFER_SIZE = 4096;

    public static void main(String[] args) {
        try (DatagramSocket socket = new DatagramSocket(PORT)) {
            socket.setSoTimeout(0);

            byte[] buffer = new byte[BUFFER_SIZE];
            DatagramPacket packet =
                    new DatagramPacket(buffer, buffer.length);

            System.out.println("Go-Back-N Receiver started on UDP port " + PORT);

            int totalFrames = -1;
            int expectedFrame = 0;
            int lossPercent = 0;
            InetAddress clientAddress = null;
            int clientPort = -1;

            Random random = new Random();

            while (true) {
                packet.setLength(buffer.length);
                socket.receive(packet);

                String message = new String(
                        packet.getData(), packet.getOffset(),
                        packet.getLength(), StandardCharsets.UTF_8);

                String[] parts = message.split("\\|", 3);
                clientAddress = packet.getAddress();
                clientPort = packet.getPort();

                if (parts.length >= 3 && parts[0].equals("META")) {
                    try {
                        int receivedTotal = Integer.parseInt(parts[1]);
                        int receivedLoss = Integer.parseInt(parts[2]);

                        if (receivedTotal > 0 &&
                                receivedLoss >= 0 && receivedLoss <= 100) {
                            totalFrames = receivedTotal;
                            lossPercent = receivedLoss;
                            expectedFrame = 0;

                            System.out.println("\nTransfer initialized.");
                            System.out.println("Total frames: " + totalFrames);
                            System.out.println("Simulated data loss: "
                                    + lossPercent + "%");

                            send(socket, "META_ACK", clientAddress, clientPort);
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid metadata received.");
                    }
                    continue;
                }

                if (totalFrames < 0 || parts.length < 3
                        || !parts[0].equals("DATA")) {
                    continue;
                }

                int sequence;
                try {
                    sequence = Integer.parseInt(parts[1]);
                } catch (NumberFormatException e) {
                    continue;
                }

                if (random.nextInt(100) < lossPercent) {
                    System.out.println("SIMULATED LOSS: Frame " + sequence
                            + " was dropped.");
                    continue; 
                }

                String data = parts[2];

                if (sequence == expectedFrame) {
                    System.out.println("Accepted frame " + sequence
                            + " | Data: " + data);
                    expectedFrame++;
                } else {
                    System.out.println("Discarded frame " + sequence
                            + " | Expected frame: " + expectedFrame);
                }

                send(socket, "ACK|" + expectedFrame,
                        clientAddress, clientPort);

                System.out.println("Sent cumulative ACK: " + expectedFrame);

                if (expectedFrame == totalFrames) {
                    System.out.println("\nAll frames received successfully.");
                    System.out.println("Receiver completed.");
                    break;
                }
            }
        } catch (Exception e) {
            System.out.println("Receiver error: " + e.getMessage());
        }
    }

    private static void send(DatagramSocket socket, String message,
                             InetAddress address, int port)
            throws Exception {
        byte[] data = message.getBytes(StandardCharsets.UTF_8);
        DatagramPacket packet =
                new DatagramPacket(data, data.length, address, port);
        socket.send(packet);
    }
}