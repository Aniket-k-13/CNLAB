
import java.io.*;
import java.net.*;

public class TCPFileServer {
    private static final int PORT = 3334;
    private static final int BUFFER_SIZE = 8192;

    public static void main(String[] args) {
        File folder = new File("received_files");

        if (!folder.exists() && !folder.mkdirs()) {
            System.out.println("Could not create received_files folder.");
            return;
        }

        try (ServerSocket server = new ServerSocket(PORT)) {
            System.out.println("==================================");
            System.out.println(" TCP FILE RECEIVER STARTED");
            System.out.println(" Port: " + PORT);
            System.out.println(" Waiting for sender...");
            System.out.println("==================================");

            try (Socket socket = server.accept();
                 DataInputStream in = new DataInputStream(
                         new BufferedInputStream(socket.getInputStream()));
                 DataOutputStream out = new DataOutputStream(
                         new BufferedOutputStream(socket.getOutputStream()))) {

                System.out.println("Connected to: "
                        + socket.getInetAddress().getHostAddress());

                while (true) {
                    String command = in.readUTF();

                    if (command.equals("EXIT")) {
                        out.writeUTF("Connection closed.");
                        out.flush();
                        System.out.println("Sender disconnected.");
                        break;
                    }

                    if (!command.equals("FILE")) {
                        out.writeUTF("ERROR: Invalid command.");
                        out.flush();
                        continue;
                    }

                    String fileName = new File(in.readUTF()).getName();
                    long fileSize = in.readLong();

                    if (fileSize < 0) {
                        out.writeUTF("ERROR: Invalid file size.");
                        out.flush();
                        break;
                    }

                    File outputFile = new File(folder, "received_" + fileName);

                    System.out.println("\nReceiving: " + fileName);
                    System.out.println("Size: " + fileSize + " bytes");

                    boolean success = true;

                    try (FileOutputStream fileOut =
                                 new FileOutputStream(outputFile)) {

                        byte[] buffer = new byte[BUFFER_SIZE];
                        long remaining = fileSize;

                        while (remaining > 0) {
                            int bytesToRead = (int) Math.min(
                                    buffer.length, remaining);

                            int bytesRead = in.read(buffer, 0, bytesToRead);

                            if (bytesRead == -1) {
                                throw new EOFException(
                                        "Connection ended before file completed.");
                            }

                            fileOut.write(buffer, 0, bytesRead);
                            remaining -= bytesRead;
                        }
                    } catch (IOException e) {
                        success = false;
                        System.out.println("File transfer failed: "
                                + e.getMessage());
                    }

                    if (success) {
                        String response = "SUCCESS: Saved as "
                                + outputFile.getAbsolutePath();

                        System.out.println(response);
                        out.writeUTF(response);
                    } else {
                        out.writeUTF("ERROR: File transfer incomplete.");
                    }

                    out.flush();
                }
            }
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }
}
