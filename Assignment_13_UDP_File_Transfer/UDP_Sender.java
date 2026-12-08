import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class UDP_Sender {

    private static final int PORT = 5000;
    private static final int BUFFER_SIZE = 1024;
    private static final int TIMEOUT = 2000;

    public static void main(String[] args) {

        if (args.length < 2) {
            System.out.println("Usage:");
            System.out.println("java UDPSender <Receiver-IP> <File-Path>");
            System.out.println();
            System.out.println("Example:");
            System.out.println("java UDPSender 192.168.1.10 sample.txt");
            return;
        }

        String receiverIP = args[0];
        String filePath = args[1];

        File file = new File(filePath);

        if (!file.exists()) {
            System.out.println("File not found: " + filePath);
            return;
        }

        try (DatagramSocket socket = new DatagramSocket();
             FileInputStream fis = new FileInputStream(file)) {

            socket.setSoTimeout(TIMEOUT);

            InetAddress receiverAddress =
                    InetAddress.getByName(receiverIP);

            System.out.println("=================================");
            System.out.println("UDP FILE SENDER");
            System.out.println("=================================");
            System.out.println("Receiver : " + receiverIP);
            System.out.println("File     : " + file.getName());
            System.out.println("Size     : " + file.length() + " bytes");
            System.out.println();

            sendControlPacket(
                    socket,
                    receiverAddress,
                    "NAME:" + file.getName()
            );

            sendControlPacket(
                    socket,
                    receiverAddress,
                    "SIZE:" + file.length()
            );

            byte[] buffer = new byte[BUFFER_SIZE];

            int bytesRead;
            int sequenceNumber = 0;
            long totalSent = 0;

            while ((bytesRead = fis.read(buffer)) != -1) {

                boolean acknowledged = false;

                while (!acknowledged) {

                    ByteBuffer packetBuffer =
                            ByteBuffer.allocate(4 + bytesRead);

                    packetBuffer.putInt(sequenceNumber);
                    packetBuffer.put(buffer, 0, bytesRead);

                    byte[] packetData =
                            packetBuffer.array();

                    DatagramPacket packet =
                            new DatagramPacket(
                                    packetData,
                                    packetData.length,
                                    receiverAddress,
                                    PORT
                            );

                    socket.send(packet);

                    try {

                        byte[] ackBuffer = new byte[8];

                        DatagramPacket ackPacket =
                                new DatagramPacket(
                                        ackBuffer,
                                        ackBuffer.length
                                );

                        socket.receive(ackPacket);

                        ByteBuffer ackByteBuffer =
                                ByteBuffer.wrap(
                                        ackPacket.getData()
                                );

                        int ack =
                                ackByteBuffer.getInt();

                        if (ack == sequenceNumber) {
                            acknowledged = true;
                        }

                    } catch (SocketTimeoutException e) {

                        System.out.println(
                                "Timeout. Resending packet "
                                        + sequenceNumber
                        );
                    }
                }

                totalSent += bytesRead;

                System.out.println(
                        "Sent packet: " + sequenceNumber
                                + " | " + bytesRead
                                + " bytes | Total: "
                                + totalSent
                );

                sequenceNumber++;
            }

            sendControlPacket(
                    socket,
                    receiverAddress,
                    "END"
            );

            System.out.println();
            System.out.println("File transfer completed.");
            System.out.println("Total bytes sent: " + totalSent);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void sendControlPacket(
            DatagramSocket socket,
            InetAddress address,
            String message)
            throws IOException {

        byte[] data =
                message.getBytes(StandardCharsets.UTF_8);

        DatagramPacket packet =
                new DatagramPacket(
                        data,
                        data.length,
                        address,
                        PORT
                );

        socket.send(packet);

        System.out.println(
                "Control message sent: " + message
        );
    }
}