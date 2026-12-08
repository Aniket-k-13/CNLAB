import java.io.*;
import java.net.*;

public class ServerARQ {

    private static final int PORT = 3333;

    private static final int TIMEOUT = 20000;

    public static void main(String[] args) {

        try {

            // Create server socket
            ServerSocket serverSocket =
                    new ServerSocket(PORT);

            System.out.println("=================================");
            System.out.println("       1-BIT ARQ SERVER");
            System.out.println("=================================");
            System.out.println("Port: " + PORT);
            System.out.println("Waiting for client...");

            // Accept ONE client only
            Socket socket = serverSocket.accept();

            System.out.println("\nClient connected!");
            System.out.println(
                    "Receiver will wait for data for 20 seconds."
            );

            // IMPORTANT:
            // If no data arrives within 20 seconds,
            // readUTF() throws SocketTimeoutException.
            socket.setSoTimeout(TIMEOUT);

            DataInputStream din =
                    new DataInputStream(
                            socket.getInputStream()
                    );

            DataOutputStream dout =
                    new DataOutputStream(
                            socket.getOutputStream()
                    );

            // First expected sequence number
            int expectedSequence = 0;

            while (true) {

                try {

                    // Receive sequence number
                    int sequence =
                            din.readInt();

                    // Receive actual data
                    String data =
                            din.readUTF();

                    System.out.println("\n---------------------------------");
                    System.out.println("Frame received");
                    System.out.println("Sequence Number: " + sequence);
                    System.out.println("Data: " + data);

                    // Check sequence number
                    if (sequence == expectedSequence) {

                        System.out.println(
                                "Correct frame received."
                        );

                        System.out.println(
                                "Delivering data to receiver."
                        );

                        // Send ACK
                        dout.writeInt(sequence);

                        dout.flush();

                        System.out.println(
                                "ACK " + sequence +
                                " sent."
                        );

                        // Change 0 -> 1 or 1 -> 0
                        expectedSequence =
                                1 - expectedSequence;

                    }
                    else {

                        // Duplicate frame
                        System.out.println(
                                "Duplicate frame received."
                        );

                        System.out.println(
                                "Expected sequence: "
                                + expectedSequence
                        );

                        System.out.println(
                                "Received sequence: "
                                + sequence
                        );

                        // Send ACK again for previous
                        int previousSequence =
                                1 - expectedSequence;

                        dout.writeInt(previousSequence);

                        dout.flush();

                        System.out.println(
                                "ACK " +
                                previousSequence +
                                " sent again."
                        );
                    }

                }
                catch (SocketTimeoutException e) {

                    System.out.println("\n=================================");
                    System.out.println(
                            "TIMEOUT: No data received for 20 seconds."
                    );
                    System.out.println(
                            "Closing connection."
                    );
                    System.out.println(
                            "=================================");

                    break;
                }
                catch (EOFException e) {

                    System.out.println(
                            "\nClient closed the connection."
                    );

                    break;
                }
            }

            din.close();
            dout.close();
            socket.close();
            serverSocket.close();

            System.out.println("\nServer stopped.");

        }
        catch (IOException e) {

            System.out.println(
                    "Server error: " + e.getMessage()
            );
        }
    }
}