import java.io.*;
import java.net.*;
import java.util.*;

public class SrReceiver {
    private static final int DEFAULT_PORT = 6003;
    private static final int MAX_FRAMES = 10000;

    public static void main(String[] args) {
        int port = args.length > 0
                ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        double frameLoss = args.length > 1
                ? Double.parseDouble(args[1]) : 0.0;
        double ackLoss = args.length > 2
                ? Double.parseDouble(args[2]) : 0.0;

        if (port < 1 || port > 65535 ||
                frameLoss < 0 || frameLoss > 1 ||
                ackLoss < 0 || ackLoss > 1) {
            System.out.println(
                    "Usage: java SrReceiver [port] [frameLoss 0-1] [ackLoss 0-1]");
            return;
        }

        Random random = new Random();

        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("[RX] Selective Repeat Receiver");
            System.out.println("[RX] Listening on port " + port);
            System.out.println("[RX] Frame loss = " + (frameLoss * 100) + "%");
            System.out.println("[RX] ACK loss = " + (ackLoss * 100) + "%");

            try (Socket socket = server.accept();
                 DataInputStream in =
                         new DataInputStream(socket.getInputStream());
                 DataOutputStream out =
                         new DataOutputStream(socket.getOutputStream())) {

                System.out.println("[RX] Sender connected.");

                int modulus = in.readInt();

                if (modulus < 2 || (modulus & (modulus - 1)) != 0) {
                    throw new IOException(
                            "Invalid sequence space received.");
                }

                int windowSize = modulus / 2;
                int receiveBase = 0;
                Map<Integer, String> buffer = new HashMap<>();

                System.out.println("[RX] Sequence space: " + modulus);
                System.out.println("[RX] Window size: " + windowSize);

                while (true) {
                    int sequence = in.readInt();
                    int absoluteFrame = in.readInt();
                    String data = in.readUTF();

                    if (absoluteFrame == -1 && sequence == -1
                            && data.equals("END")) {
                        System.out.println(
                                "[RX] Transfer finished. Frames delivered: "
                                        + receiveBase);

                        out.writeInt(-2);
                        out.flush();
                        break;
                    }

                    if (absoluteFrame < 0 ||
                            absoluteFrame >= MAX_FRAMES ||
                            sequence != absoluteFrame % modulus) {
                        System.out.println("[RX] Invalid frame discarded.");
                        continue;
                    }

                    System.out.println("\n[RX] Frame #" + absoluteFrame
                            + ", sequence=" + sequence);

                    if (random.nextDouble() < frameLoss) {
                        System.out.println(
                                "[RX] Simulated frame loss. No ACK sent.");
                        continue;
                    }

                    boolean shouldAck = false;

                    if (absoluteFrame >= receiveBase &&
                            absoluteFrame < receiveBase + windowSize) {

                        if (!buffer.containsKey(absoluteFrame)) {
                            buffer.put(absoluteFrame, data);
                            System.out.println(
                                    "[RX] Frame buffered successfully.");
                        } else {
                            System.out.println(
                                    "[RX] Duplicate frame; already buffered.");
                        }

                        shouldAck = true;

                    } else if (absoluteFrame < receiveBase) {
                        
                        System.out.println(
                                "[RX] Old duplicate received; re-ACKing.");
                        shouldAck = true;

                    } else {
                        System.out.println(
                                "[RX] Frame is outside receive window.");
                    }

                    if (shouldAck) {
                        if (random.nextDouble() < ackLoss) {
                            System.out.println(
                                    "[RX] Simulated ACK loss for frame #"
                                            + absoluteFrame);
                        } else {
                            out.writeInt(absoluteFrame);
                            out.flush();
                            System.out.println(
                                    "[RX] ACK sent for frame #"
                                            + absoluteFrame);
                        }
                    }

                    while (buffer.containsKey(receiveBase)) {
                        String delivered = buffer.remove(receiveBase);

                        System.out.println(
                                "[RX] Delivered to application: "
                                        + delivered);

                        receiveBase++;
                    }

                    System.out.println(
                            "[RX] Current receive base: " + receiveBase);
                }
            }
        } catch (Exception e) {
            System.out.println("[RX] Error: " + e.getMessage());
        }
    }
}