import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class Client {
    private static final int PORT = 5002;
    private static final int TIMEOUT_MS = 2000;
    private static final int MAX_RETRIES = 10;
    private static final int BUFFER_SIZE = 4096;

    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in);
             DatagramSocket socket = new DatagramSocket()) {

            System.out.print("Enter receiver IP (localhost = 127.0.0.1): ");
            String ip = sc.nextLine().trim();

            InetAddress receiverAddress = InetAddress.getByName(ip);

            System.out.print("Enter number of frames: ");
            int totalFrames = Integer.parseInt(sc.nextLine().trim());

            System.out.print("Enter window size: ");
            int windowSize = Integer.parseInt(sc.nextLine().trim());

            System.out.print("Enter simulated data loss percentage (0-100): ");
            int lossPercent = Integer.parseInt(sc.nextLine().trim());

            if (totalFrames < 1 || windowSize < 1
                    || lossPercent < 0 || lossPercent > 100) {
                System.out.println("Invalid input.");
                return;
            }

            String[] frames = new String[totalFrames];

            for (int i = 0; i < totalFrames; i++) {
                System.out.print("Enter data for frame " + i + ": ");
                frames[i] = sc.nextLine().replace("|", "/");
            }

            socket.setSoTimeout(TIMEOUT_MS);

            boolean metadataAcknowledged = false;

            for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
                send(socket, "META|" + totalFrames + "|" + lossPercent,
                        receiverAddress);

                System.out.println("Sent metadata (attempt " + attempt + ")");

                try {
                    String reply = receive(socket, receiverAddress);

                    if (reply.equals("META_ACK")) {
                        metadataAcknowledged = true;
                        System.out.println("Receiver acknowledged metadata.");
                        break;
                    }
                } catch (SocketTimeoutException e) {
                    System.out.println("Metadata ACK timeout.");
                }
            }

            if (!metadataAcknowledged) {
                System.out.println("Failed to initialize transfer.");
                return;
            }

            int base = 0;     
            int nextSeq = 0;  
            int retries = 0;

            while (base < totalFrames) {

                while (nextSeq < totalFrames
                        && nextSeq < base + windowSize) {

                    sendFrame(socket, receiverAddress, nextSeq, frames[nextSeq]);
                    nextSeq++;
                }

                try {
                    String reply = receive(socket, receiverAddress);
                    String[] ackParts = reply.split("\\|", 2);

                    if (ackParts.length == 2
                            && ackParts[0].equals("ACK")) {
                        int ackExpected;

                        try {
                            ackExpected = Integer.parseInt(ackParts[1]);
                        } catch (NumberFormatException e) {
                            continue;
                        }

                        if (ackExpected > base && ackExpected <= nextSeq) {
                            System.out.println("Received cumulative ACK: "
                                    + ackExpected);

                            base = ackExpected;
                            retries = 0;
                        } else {
                            System.out.println("Duplicate or invalid ACK: "
                                    + ackExpected);
                        }
                    }
                } catch (SocketTimeoutException e) {
                    retries++;

                    if (retries > MAX_RETRIES) {
                        System.out.println(
                                "Transfer stopped: retry limit exceeded.");
                        return;
                    }

                    System.out.println("\nTIMEOUT! Go-Back-N retransmission "
                            + retries);

                    for (int i = base; i < nextSeq; i++) {
                        sendFrame(socket, receiverAddress, i, frames[i]);
                    }
                }
            }

            System.out.println("\nAll frames acknowledged successfully.");
            System.out.println("Go-Back-N transfer completed.");

        } catch (Exception e) {
            System.out.println("Sender error: " + e.getMessage());
        }
    }

    private static void sendFrame(DatagramSocket socket,
                                  InetAddress address,
                                  int sequence,
                                  String data) throws Exception {
        send(socket, "DATA|" + sequence + "|" + data, address);
        System.out.println("Sent frame " + sequence + " | Data: " + data);
    }

    private static void send(DatagramSocket socket, String message,
                             InetAddress address) throws Exception {
        byte[] data = message.getBytes(StandardCharsets.UTF_8);
        DatagramPacket packet =
                new DatagramPacket(data, data.length, address, PORT);
        socket.send(packet);
    }

    private static String receive(DatagramSocket socket,
                                  InetAddress expectedAddress)
            throws Exception {
        byte[] buffer = new byte[BUFFER_SIZE];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
        socket.receive(packet);

        if (!packet.getAddress().equals(expectedAddress)
                || packet.getPort() != PORT) {
            return "";
        }

        return new String(packet.getData(), packet.getOffset(),
                packet.getLength(), StandardCharsets.UTF_8);
    }
}