import java.io.*;
import java.net.*;
import java.util.Scanner;

public class TCPClient {

    static final int PORT = 3333;

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        try {

            System.out.print("Enter Server IP Address: ");

            String serverIP = scanner.nextLine();

            Socket socket =
                    new Socket(serverIP, PORT);

            System.out.println();
            System.out.println("======================================");
            System.out.println("       CONNECTED TO TCP SERVER");
            System.out.println("======================================");
            System.out.println("Server IP: " + serverIP);
            System.out.println("Port: " + PORT);

            DataInputStream in =
                    new DataInputStream(socket.getInputStream());

            DataOutputStream out =
                    new DataOutputStream(socket.getOutputStream());

            boolean running = true;

            while (running) {

                System.out.println();
                System.out.println("======================================");
                System.out.println("           TCP CLIENT MENU");
                System.out.println("======================================");
                System.out.println("1. Say Hello");
                System.out.println("2. File Transfer");
                System.out.println("3. Arithmetic Calculator");
                System.out.println("4. Trigonometric Calculator");
                System.out.println("5. Exit");
                System.out.println("======================================");

                System.out.print("Enter your choice: ");

                int choice =
                        Integer.parseInt(scanner.nextLine());

                out.writeInt(choice);
                out.flush();

                if (choice == 1) {

                    System.out.print(
                            "Enter your message: ");

                    String message =
                            scanner.nextLine();

                    out.writeUTF(message);
                    out.flush();

                    String reply =
                            in.readUTF();

                    System.out.println();
                    System.out.println(
                            "Server replied: " + reply);
                }

                else if (choice == 2) {

                    System.out.print(
                            "Enter complete file path: ");

                    String filePath =
                            scanner.nextLine();

                    File file =
                            new File(filePath);

                    if (!file.exists()
                            || !file.isFile()) {

                        System.out.println(
                                "File does not exist!");

                        continue;
                    }

                    sendFile(
                            file,
                            out,
                            in);
                }

                else if (choice == 3) {

                    System.out.print(
                            "Enter first number: ");

                    double num1 =
                            Double.parseDouble(
                                    scanner.nextLine());

                    System.out.print(
                            "Enter operator (+ - * / %): ");

                    String operator =
                            scanner.nextLine();

                    System.out.print(
                            "Enter second number: ");

                    double num2 =
                            Double.parseDouble(
                                    scanner.nextLine());

                    out.writeDouble(num1);
                    out.writeDouble(num2);
                    out.writeUTF(operator);
                    out.flush();

                    String result =
                            in.readUTF();

                    System.out.println();
                    System.out.println(
                            "Server: " + result);
                }

                else if (choice == 4) {

                    System.out.println();
                    System.out.println(
                            "Trigonometric Functions:");
                    System.out.println("sin");
                    System.out.println("cos");
                    System.out.println("tan");

                    System.out.print(
                            "Enter function: ");

                    String function =
                            scanner.nextLine();

                    System.out.print(
                            "Enter angle in degrees: ");

                    double angle =
                            Double.parseDouble(
                                    scanner.nextLine());

                    out.writeUTF(function);
                    out.writeDouble(angle);
                    out.flush();

                    String result =
                            in.readUTF();

                    System.out.println();
                    System.out.println(
                            "Server: " + result);
                }


                else if (choice == 5) {

                    String message =
                            in.readUTF();

                    System.out.println(
                            "Server: " + message);

                    running = false;
                }


                else {

                    String message =
                            in.readUTF();

                    System.out.println(
                            "Server: " + message);
                }
            }

            socket.close();

            System.out.println();
            System.out.println(
                    "Disconnected from server.");

        } catch (IOException e) {

            System.out.println(
                    "Connection Error: "
                            + e.getMessage());

        } catch (NumberFormatException e) {

            System.out.println(
                    "Invalid number entered.");

        }
    }

    static void sendFile(
            File file,
            DataOutputStream out,
            DataInputStream in)
            throws IOException {

        System.out.println();
        System.out.println("Sending file...");
        System.out.println("File Name: "
                + file.getName());

        System.out.println("File Size: "
                + file.length() + " bytes");

        out.writeUTF(file.getName());

        out.writeLong(file.length());

        out.flush();

        FileInputStream fileIn =
                new FileInputStream(file);

        byte[] buffer = new byte[4096];

        int bytesRead;

        long totalSent = 0;

        while ((bytesRead =
                fileIn.read(buffer)) != -1) {

            out.write(buffer, 0, bytesRead);

            totalSent += bytesRead;

            System.out.println(
                    "Sent: " + totalSent
                            + " / " + file.length()
                            + " bytes");
        }

        out.flush();

        fileIn.close();

        String response =
                in.readUTF();

        System.out.println();
        System.out.println(
                "Server: " + response);
    }
}