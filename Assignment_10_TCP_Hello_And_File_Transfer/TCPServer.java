import java.io.*;
import java.net.*;
import java.util.Scanner;

public class TCPServer {

    static final int PORT = 3333;

    public static void main(String[] args) {

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println("======================================");
            System.out.println("        TCP SERVER STARTED");
            System.out.println("======================================");
            System.out.println("Port: " + PORT);
            System.out.println("Waiting for client...");
            System.out.println();

            Socket socket = serverSocket.accept();

            System.out.println("Client connected!");
            System.out.println("Client IP: " + socket.getInetAddress());
            System.out.println();

            DataInputStream in =
                    new DataInputStream(socket.getInputStream());

            DataOutputStream out =
                    new DataOutputStream(socket.getOutputStream());

            Scanner scanner = new Scanner(System.in);

            boolean running = true;

            while (running) {

                System.out.println("--------------------------------------");
                System.out.println("Waiting for client request...");
                System.out.println("--------------------------------------");

                int choice = in.readInt();

                switch (choice) {

                    case 1:

                        String clientMessage = in.readUTF();

                        System.out.println(
                                "Client says: " + clientMessage);

                        System.out.print("Enter your reply: ");
                        String serverReply = scanner.nextLine();

                        out.writeUTF(serverReply);
                        out.flush();

                        break;

                    case 2:

                        receiveFile(in, out);

                        break;

                    case 3:

                        double num1 = in.readDouble();
                        double num2 = in.readDouble();

                        String operator = in.readUTF();

                        double result = 0;
                        boolean valid = true;

                        switch (operator) {

                            case "+":
                                result = num1 + num2;
                                break;

                            case "-":
                                result = num1 - num2;
                                break;

                            case "*":
                                result = num1 * num2;
                                break;

                            case "/":

                                if (num2 == 0) {
                                    out.writeUTF(
                                            "Error: Division by zero!");
                                    out.flush();
                                    valid = false;
                                } else {
                                    result = num1 / num2;
                                }

                                break;

                            case "%":

                                if (num2 == 0) {
                                    out.writeUTF(
                                            "Error: Modulo by zero!");
                                    out.flush();
                                    valid = false;
                                } else {
                                    result = num1 % num2;
                                }

                                break;

                            default:

                                out.writeUTF(
                                        "Error: Invalid operator!");
                                out.flush();
                                valid = false;
                        }

                        if (valid) {

                            out.writeUTF(
                                    "Result = " + result);
                            out.flush();

                        }

                        break;

                    case 4:

                        String trigFunction = in.readUTF();
                        double angle = in.readDouble();

                        double radians =
                                Math.toRadians(angle);

                        double trigResult = 0;
                        boolean trigValid = true;

                        switch (trigFunction.toLowerCase()) {

                            case "sin":
                                trigResult = Math.sin(radians);
                                break;

                            case "cos":
                                trigResult = Math.cos(radians);
                                break;

                            case "tan":
                                trigResult = Math.tan(radians);
                                break;

                            default:

                                out.writeUTF(
                                        "Error: Invalid trigonometric function!");
                                out.flush();

                                trigValid = false;
                        }

                        if (trigValid) {

                            out.writeUTF(
                                    "Result = " + trigResult);
                            out.flush();

                        }

                        break;

                    case 5:

                        System.out.println(
                                "Client requested to disconnect.");

                        out.writeUTF(
                                "Connection closed.");
                        out.flush();

                        running = false;

                        break;


                    default:

                        out.writeUTF(
                                "Invalid option!");
                        out.flush();
                }
            }

            socket.close();

            System.out.println();
            System.out.println("Server stopped.");

        } catch (IOException e) {

            System.out.println("Server Error: "
                    + e.getMessage());
        }
    }

    static void receiveFile(
            DataInputStream in,
            DataOutputStream out) throws IOException {

        String fileName = in.readUTF();

        long fileSize = in.readLong();

        System.out.println();
        System.out.println("Receiving file...");
        System.out.println("File Name: " + fileName);
        System.out.println("File Size: " + fileSize + " bytes");

        File folder = new File("received_files");

        if (!folder.exists()) {
            folder.mkdir();
        }

        File outputFile =
                new File(folder, "received_" + fileName);

        FileOutputStream fileOut =
                new FileOutputStream(outputFile);

        byte[] buffer = new byte[4096];

        long remaining = fileSize;

        while (remaining > 0) {

            int bytesToRead =
                    (int) Math.min(buffer.length, remaining);

            int bytesRead =
                    in.read(buffer, 0, bytesToRead);

            if (bytesRead == -1) {
                throw new EOFException(
                        "Connection closed during file transfer.");
            }

            fileOut.write(buffer, 0, bytesRead);

            remaining -= bytesRead;
        }

        fileOut.close();

        System.out.println(
                "File received successfully!");

        System.out.println(
                "Saved at: " + outputFile.getAbsolutePath());

        out.writeUTF(
                "File received successfully by server.");
        out.flush();
    }
}