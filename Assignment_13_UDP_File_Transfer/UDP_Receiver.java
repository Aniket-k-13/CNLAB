import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class UDP_Receiver {

    private static final int PORT = 5000;
    private static final int BUFFER_SIZE = 1024;

    public static void main(String[] args) {
        boolean once = args.length > 0 && args[0].equals("--once");
        String outputDirectory = "received";
        File directory = new File(outputDirectory);
        if (!directory.exists()) {
            directory.mkdirs();
        }

        try (DatagramSocket socket = new DatagramSocket(PORT)) {
            System.out.println("=================================");
            System.out.println("UDP FILE RECEIVER");
            System.out.println("=================================");
            System.out.println("Listening on UDP port " + PORT);
            System.out.println("Waiting for sender...");

            String fileName = null;
            long fileSize = 0;
            FileOutputStream fos = null;
            int expectedSequence = 0;
            long totalReceived = 0;

            while (true) {
                byte[] receiveBuffer = new byte[BUFFER_SIZE + 4];
                DatagramPacket packet = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                socket.receive(packet);

                int packetLength = packet.getLength();
                String message = new String(
                        packet.getData(), packet.getOffset(), packetLength, StandardCharsets.UTF_8);

                if (message.startsWith("NAME:")) {
                    if (fos != null) {
                        fos.close();
                        fos = null;
                    }
                    fileName = new File(message.substring(5)).getName();
                    expectedSequence = 0;
                    totalReceived = 0;
                    System.out.println("\nIncoming file: " + fileName);
                    continue;
                }

                if (message.startsWith("SIZE:")) {
                    fileSize = Long.parseLong(message.substring(5).trim());
                    System.out.println("File size: " + fileSize + " bytes");
                    if (fileName != null) {
                        File outputFile = new File(directory, fileName);
                        fos = new FileOutputStream(outputFile);
                    }
                    continue;
                }

                if (message.equals("END")) {
                    if (fos != null) {
                        fos.close();
                        fos = null;
                    }
                    System.out.println("=================================");
                    System.out.println("FILE TRANSFER COMPLETED: " + fileName + " (" + totalReceived + " bytes)");
                    System.out.println("=================================");
                    if (once) break;
                    fileName = null;
                    fileSize = 0;
                    expectedSequence = 0;
                    totalReceived = 0;
                    continue;
                }

                if (packetLength < 4) continue;
                ByteBuffer byteBuffer = ByteBuffer.wrap(
                        packet.getData(), packet.getOffset(), packetLength);
                int sequenceNumber = byteBuffer.getInt();
                int dataLength = packetLength - 4;
                byte[] fileData = new byte[dataLength];
                byteBuffer.get(fileData);

                if (sequenceNumber == expectedSequence) {
                    if (fos != null) {
                        fos.write(fileData);
                    }
                    totalReceived += dataLength;
                    sendAcknowledgement(socket, packet.getAddress(), packet.getPort(), sequenceNumber);
                    expectedSequence++;
                } else {
                    sendAcknowledgement(socket, packet.getAddress(), packet.getPort(), expectedSequence - 1);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void sendAcknowledgement(
            DatagramSocket socket, InetAddress address, int port, int sequenceNumber) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(4);
        buffer.putInt(sequenceNumber);
        byte[] ackData = buffer.array();
        DatagramPacket ackPacket = new DatagramPacket(ackData, ackData.length, address, port);
        socket.send(ackPacket);
    }
}
