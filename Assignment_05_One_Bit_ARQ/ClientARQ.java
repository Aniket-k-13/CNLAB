import java.io.*;
import java.net.*;
import java.util.Scanner;

public class ClientARQ {

    private static final int PORT = 3333;

    // Sender waits maximum 20 seconds for ACK
    private static final int ACK_TIMEOUT = 20000;

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        try {

            System.out.println("=================================");
            System.out.println("       1-BIT ARQ CLIENT");
            System.out.println("=================================");

            System.out.print("Enter Server IP: ");

            String serverIP =
                    scanner.nextLine();

            Socket socket =
                    new Socket(serverIP, PORT);

            System.out.println(
                    "\nConnected to server!"
            );

            DataInputStream din =
                    new DataInputStream(
                            socket.getInputStream()
                    );

            DataOutputStream dout =
                    new DataOutputStream(
                            socket.getOutputStream()
                    );

            /*
             * Sequence number alternates:
             *
             * 0 -> 1 -> 0 -> 1 ...
             */
            int sequenceNumber = 0;

            while (true) {

                System.out.println("\n---------------------------------");
                System.out.println(
                        "Current Sequence Number: "
                        + sequenceNumber
                );

                System.out.print(
                        "Enter message (type stop to exit): "
                );

                String message =
                        scanner.nextLine();

                if (message.equalsIgnoreCase("stop")) {

                    System.out.println(
                            "\nClosing connection..."
                    );

                    break;
                }

                boolean acknowledged = false;

                /*
                 * Keep retransmitting until
                 * correct ACK is received.
                 */
                while (!acknowledged) {

                    try {

                        System.out.println(
                                "\nSending Frame..."
                        );

                        System.out.println(
                                "Sequence Number: "
                                + sequenceNumber
                        );

                        System.out.println(
                                "Data: " + message
                        );

                        // Send sequence number
                        dout.writeInt(sequenceNumber);

                        // Send data
                        dout.writeUTF(message);

                        // Make sure data is sent
                        dout.flush();

                        System.out.println(
                                "Frame sent."
                        );

                        /*
                         * Wait for ACK.
                         *
                         * Set timeout to 20 seconds.
                         */
                        socket.setSoTimeout(
                                ACK_TIMEOUT
                        );

                        int ack =
                                din.readInt();

                        System.out.println(
                                "ACK received: "
                                + ack
                        );

                        if (ack == sequenceNumber) {

                            System.out.println(
                                    "Correct ACK received."
                            );

                            acknowledged = true;

                            /*
                             * Alternate sequence bit
                             *
                             * 0 -> 1
                             * 1 -> 0
                             */
                            sequenceNumber =
                                    1 - sequenceNumber;

                        }
                        else {

                            System.out.println(
                                    "Wrong ACK received."
                            );

                            System.out.println(
                                    "Expected ACK: "
                                    + sequenceNumber
                            );

                            System.out.println(
                                    "Retransmitting..."
                            );
                        }

                    }
                    catch (SocketTimeoutException e) {

                        System.out.println(
                                "\n*** ACK TIMEOUT ***"
                        );

                        System.out.println(
                                "No ACK received within 20 seconds."
                        );

                        System.out.println(
                                "Retransmitting frame..."
                        );
                    }
                }
            }

            din.close();
            dout.close();
            socket.close();

            scanner.close();

            System.out.println(
                    "\nClient disconnected."
            );

        }
        catch (IOException e) {

            System.out.println(
                    "Client error: " +
                    e.getMessage()
            );
        }
    }
}