
import java.io.*;
import java.net.*;
import java.util.Scanner;

public class TCPFileClient {
    private static final int PORT = 3334;
    private static final int BUFFER_SIZE = 8192;

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.print("Enter receiver IP (localhost = 127.0.0.1): ");
            String host = scanner.nextLine().trim();

            try (Socket socket = new Socket(host, PORT);
                 DataInputStream in = new DataInputStream(
                         new BufferedInputStream(socket.getInputStream()));
                 DataOutputStream out = new DataOutputStream(
                         new BufferedOutputStream(socket.getOutputStream()))) {

                System.out.println("Connected to receiver: " + host);

                while (true) {
                    System.out.println("\n===== TCP FILE TRANSFER =====");
                    System.out.println("1. Transfer audio file");
                    System.out.println("2. Transfer video file");
                    System.out.println("3. Transfer any file");
                    System.out.println("4. Exit");
                    System.out.print("Enter choice: ");

                    String choice = scanner.nextLine().trim();

                    if (choice.equals("4")) {
                        out.writeUTF("EXIT");
                        out.flush();
                        System.out.println("Server: " + in.readUTF());
                        break;
                    }

                    if (!choice.equals("1") && !choice.equals("2")
                            && !choice.equals("3")) {
                        System.out.println("Invalid choice.");
                        continue;
                    }

                    System.out.print("Enter complete file path: ");
                    File file = new File(scanner.nextLine().trim());

                    if (!file.isFile() || !file.canRead()) {
                        System.out.println("File does not exist or cannot be read.");
                        continue;
                    }

                    String name = file.getName().toLowerCase();

                    if (choice.equals("1")
                            && !(name.endsWith(".mp3")
                            || name.endsWith(".wav")
                            || name.endsWith(".aac")
                            || name.endsWith(".m4a")
                            || name.endsWith(".flac")
                            || name.endsWith(".ogg"))) {
                        System.out.println("Choose a supported audio file.");
                        continue;
                    }

                    if (choice.equals("2")
                            && !(name.endsWith(".mp4")
                            || name.endsWith(".avi")
                            || name.endsWith(".mkv")
                            || name.endsWith(".mov")
                            || name.endsWith(".wmv")
                            || name.endsWith(".webm"))) {
                        System.out.println("Choose a supported video file.");
                        continue;
                    }

                    sendFile(file, out);

                    String response = in.readUTF();
                    System.out.println("Receiver: " + response);
                }
            }
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }

    private static void sendFile(File file, DataOutputStream out)
            throws IOException {

        System.out.println("\nSending: " + file.getName());
        System.out.println("File size: " + file.length() + " bytes");

        out.writeUTF("FILE");
        out.writeUTF(file.getName());
        out.writeLong(file.length());

        try (FileInputStream fileIn = new FileInputStream(file)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            long totalSent = 0;

            while ((bytesRead = fileIn.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
                totalSent += bytesRead;

                System.out.printf("\rSent %d / %d bytes",
                        totalSent, file.length());
            }
        }

        out.flush();
        System.out.println("\nFile data sent.");
    }
}
