import java.io.*;
import java.net.*;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

public class TCPClient {
    private static final int PORT = 5000;

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";

        try (Socket socket = new Socket(host, PORT);
             Scanner keyboard = new Scanner(System.in);
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream()), true)) {

            AtomicBoolean running = new AtomicBoolean(true);

            String welcome = in.readLine();
            if (welcome == null || welcome.equals("SERVER_FULL")) {
                System.out.println("Server is full or closed. Try again later.");
                return;
            }

            System.out.println(welcome);
            System.out.println("Connected to TCP chat server at " + host);
            System.out.println("Type messages to chat.");
            System.out.println("Type /quit to disconnect.");

            Thread receiver = new Thread(() -> {
                try {
                    String message;
                    while ((message = in.readLine()) != null) {
                        System.out.println("\n" + message);
                        System.out.print("You: ");
                    }
                } catch (IOException e) {
                    if (running.get()) {
                        System.out.println("\nConnection lost.");
                    }
                } finally {
                    running.set(false);
                }
            });

            receiver.setDaemon(true);
            receiver.start();

            while (running.get()) {
                System.out.print("You: ");
                if (!keyboard.hasNextLine()) {
                    break;
                }

                String message = keyboard.nextLine();

                if (message.equalsIgnoreCase("/quit")) {
                    out.println("/quit");
                    break;
                }

                out.println(message);

                if (out.checkError()) {
                    System.out.println("Failed to send message.");
                    break;
                }
            }

            running.set(false);
            socket.shutdownOutput();

            System.out.println("Disconnected from chat.");

        } catch (ConnectException e) {
            System.out.println("Cannot connect. Start the server first.");
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }
}
