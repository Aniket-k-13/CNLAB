import java.io.*;
import java.net.*;
import java.util.Scanner;
import java.util.concurrent.*;

public class SrSender {
    private static final int DEFAULT_PORT = 6003;
    private static final int TIMEOUT_MS = 1500;
    private static final int POLL_MS = 100;
    private static final int MAX_RETRIES = 10;
    private static final int MAX_FRAMES = 10000;

    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in)) {

            int m = args.length > 0
                    ? Integer.parseInt(args[0]) : 3;
            int totalFrames = args.length > 1
                    ? Integer.parseInt(args[1]) : 12;
            String host = args.length > 2
                    ? args[2] : "localhost";
            int port = args.length > 3
                    ? Integer.parseInt(args[3]) : DEFAULT_PORT;

            if (m < 1 || m > 10 ||
                    totalFrames < 1 || totalFrames > MAX_FRAMES ||
                    port < 1 || port > 65535) {
                System.out.println(
                        "Invalid input. Use m=1..10, frames=1..10000, "
                                + "and port=1..65535.");
                return;
            }

            int modulus = 1 << m;
            int windowSize = modulus / 2;

            System.out.println("=== Selective Repeat Sender ===");
            System.out.println("Sequence space: " + modulus);
            System.out.println("Sequence numbers: 0 to "
                    + (modulus - 1));
            System.out.println("Window size: " + windowSize);
            System.out.println("Total frames: " + totalFrames);

            String[] frames = new String[totalFrames];

            for (int i = 0; i < totalFrames; i++) {
                System.out.print("Enter data for frame " + i + ": ");
                frames[i] = sc.nextLine();
            }

            try (Socket socket = new Socket(host, port);
                 DataOutputStream out =
                         new DataOutputStream(socket.getOutputStream());
                 DataInputStream in =
                         new DataInputStream(socket.getInputStream())) {

                socket.setTcpNoDelay(true);

                out.writeInt(modulus);
                out.flush();

                BlockingQueue<Integer> acknowledgements =
                        new LinkedBlockingQueue<>();

                Thread ackReader = new Thread(() -> {
                    try {
                        while (true) {
                            acknowledgements.put(in.readInt());
                        }
                    } catch (Exception e) {
                        
                    }
                });

                ackReader.setDaemon(true);
                ackReader.start();

                boolean[] acked = new boolean[totalFrames];
                long[] sentAt = new long[totalFrames];
                int[] retries = new int[totalFrames];

                int base = 0;
                int next = 0;
                int transmissions = 0;
                boolean failed = false;

                while (base < totalFrames) {

                    while (next < totalFrames &&
                            next < base + windowSize) {

                        sendFrame(out, next, modulus, frames[next],
                                "Sending");

                        sentAt[next] = System.currentTimeMillis();
                        retries[next] = 0;
                        transmissions++;
                        next++;
                    }

                    Integer ack;
                    while ((ack = acknowledgements.poll()) != null) {
                        int absoluteFrame = ack;

                        if (absoluteFrame >= base &&
                                absoluteFrame < next &&
                                !acked[absoluteFrame]) {

                            acked[absoluteFrame] = true;

                            System.out.println("[TX] ACK received for frame #"
                                    + absoluteFrame + " (seq "
                                    + (absoluteFrame % modulus) + ")");

                            while (base < totalFrames && acked[base]) {
                                base++;
                            }

                            System.out.println(
                                    "[TX] Window base = " + base);
                        }
                    }

                    long now = System.currentTimeMillis();

                    for (int i = base; i < next; i++) {
                        if (!acked[i] &&
                                now - sentAt[i] >= TIMEOUT_MS) {

                            if (retries[i] >= MAX_RETRIES) {
                                System.out.println(
                                        "[TX] Retry limit exceeded for frame #"
                                                + i);
                                failed = true;
                                break;
                            }

                            retries[i]++;

                            System.out.println(
                                    "[TX] TIMEOUT for frame #" + i
                                            + "; retransmitting only this frame.");

                            sendFrame(out, i, modulus, frames[i],
                                    "Retransmitting");

                            sentAt[i] = System.currentTimeMillis();
                            transmissions++;
                        }
                    }

                    if (failed) {
                        System.out.println(
                                "[TX] Transfer failed. Restart both programs "
                                        + "before trying again.");
                        return;
                    }

                    Thread.sleep(POLL_MS);
                }

                out.writeInt(-1);
                out.writeInt(-1);
                out.writeUTF("END");
                out.flush();

                Integer completionAck = acknowledgements.poll(3, TimeUnit.SECONDS);

                if (completionAck != null && completionAck == -2) {
                    System.out.println("\n=== Transfer Successful ===");
                    System.out.println("Frames acknowledged: " + totalFrames);
                    System.out.println("Total transmissions: " + transmissions);
                    System.out.println("Retransmissions: "
                            + (transmissions - totalFrames));
                } else {
                    System.out.println(
                            "All data frames were ACKed, but the final "
                                    + "completion acknowledgement was not received.");
                }
            }

        } catch (Exception e) {
            System.out.println("[TX] Error: " + e.getMessage());
        }
    }

    private static void sendFrame(DataOutputStream out,
                                  int absoluteFrame,
                                  int modulus,
                                  String data,
                                  String action) throws IOException {

        int sequence = absoluteFrame % modulus;

        System.out.println("[TX] " + action + " frame #"
                + absoluteFrame + ", seq=" + sequence
                + ", data=" + data);

        out.writeInt(sequence);
        out.writeInt(absoluteFrame);
        out.writeUTF(data);
        out.flush();
    }
}