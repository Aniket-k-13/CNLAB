import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Scanner;

public class DNS {

    private static String extractHost(String input) {
        String s = input.trim();
        int scheme = s.indexOf("://");
        if (scheme != -1) s = s.substring(scheme + 3);
        int slash = s.indexOf('/');
        if (slash != -1) s = s.substring(0, slash);
        int query = s.indexOf('?');
        if (query != -1) s = s.substring(0, query);
        int at = s.lastIndexOf('@');
        if (at != -1) s = s.substring(at + 1);
        if (s.startsWith("[") && s.contains("]")) {
            return s.substring(1, s.indexOf(']'));
        }
        int firstColon = s.indexOf(':');
        int lastColon = s.lastIndexOf(':');
        if (firstColon != -1 && firstColon == lastColon) {
            s = s.substring(0, firstColon);
        }
        return s;
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int choice = 0;

        System.out.println("==============================================");
        System.out.println("         DNS LOOKUP PROGRAM (JAVA)");
        System.out.println("==============================================");

        do {
            System.out.println("\nMENU:");
            System.out.println("1. Forward DNS Lookup (URL/Hostname -> IP Address)");
            System.out.println("2. Reverse DNS Lookup (IP Address -> URL/Hostname)");
            System.out.println("3. Exit");
            System.out.print("Enter your choice (1-3): ");

            if (!sc.hasNextInt()) {
                System.out.println("Invalid input! Please enter a number.");
                sc.next();
                continue;
            }
            choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1:
                    System.out.print("\nEnter Hostname/URL (e.g., https://www.google.com): ");
                    String rawUrl = sc.nextLine().trim();
                    String host = extractHost(rawUrl);
                    try {
                        InetAddress[] addresses = InetAddress.getAllByName(host);
                        System.out.println("--- FORWARD LOOKUP RESULTS ---");
                        System.out.println("Host: " + host);
                        System.out.println("Canonical Host Name: " + addresses[0].getCanonicalHostName());
                        System.out.println("IP Addresses associated with host:");
                        for (int i = 0; i < addresses.length; i++) {
                            System.out.println("  [" + (i + 1) + "] " + addresses[i].getHostAddress());
                        }
                    } catch (UnknownHostException e) {
                        System.out.println("Error: Could not resolve hostname '" + host + "'. " + e.getMessage());
                    }
                    break;

                case 2:
                    System.out.print("\nEnter IP Address (e.g., 8.8.8.8): ");
                    String ipStr = sc.nextLine().trim();
                    try {
                        InetAddress address = InetAddress.getByName(ipStr);
                        System.out.println("--- REVERSE LOOKUP RESULTS ---");
                        System.out.println("IP Address        : " + address.getHostAddress());
                        System.out.println("Resolved Hostname : " + address.getHostName());
                        System.out.println("Canonical Name    : " + address.getCanonicalHostName());
                    } catch (UnknownHostException e) {
                        System.out.println("Error: Could not resolve IP '" + ipStr + "'. " + e.getMessage());
                    }
                    break;

                case 3:
                    System.out.println("\nExiting DNS Lookup Program. Goodbye!");
                    break;

                default:
                    System.out.println("Invalid choice! Please select 1, 2, or 3.");
            }
        } while (choice != 3);

        sc.close();
    }
}
