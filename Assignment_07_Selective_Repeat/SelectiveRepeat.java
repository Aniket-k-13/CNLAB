import java.util.Scanner;

public class SelectiveRepeat {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        System.out.print("Enter number of frames: ");
        int n = sc.nextInt();

        System.out.print("Enter window size: ");
        int windowSize = sc.nextInt();

        System.out.print("Enter frame number to simulate loss: ");
        int lostFrame = sc.nextInt();

        int base = 0;

        System.out.println("\n--- Selective Repeat Simulation ---");

        while (base < n) {

            int end = Math.min(base + windowSize, n);

            System.out.println("\nSending window:");

            for (int i = base; i < end; i++) {

                System.out.println("Sending Frame " + i);

                if (i == lostFrame) {

                    System.out.println("Frame " + i + " LOST!");

                } 
                else {

                    System.out.println(
                        "Frame " + i + " received and buffered"
                    );

                    System.out.println("ACK " + i + " received");

                }
            }

            if (lostFrame >= base && lostFrame < end) {

                System.out.println("\nTimeout for Frame " + lostFrame);

                System.out.println(
                    "Selective Repeat: Retransmitting ONLY Frame "
                    + lostFrame
                );

                System.out.println(
                    "Retransmitting Frame " + lostFrame
                );

                System.out.println(
                    "ACK " + lostFrame + " received"
                );

                lostFrame = -1;
            }

            base = end;
        }

        System.out.println("\nAll frames transmitted successfully.");

        sc.close();
    }
}