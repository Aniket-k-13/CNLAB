import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;

public class packet_analyzer {

    public static byte[] hexStringToByteArray(String s) {
        s = s.replaceAll("\\s+", "").replaceAll(":", "");
        int len = s.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i + 1), 16));
        }
        return data;
    }

    public static String formatMac(byte[] b, int offset) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append(String.format("%02X", b[offset + i]));
            if (i < 5) sb.append(":");
        }
        return sb.toString();
    }

    public static String formatIp(byte[] b, int offset) {
        return (b[offset] & 0xFF) + "." + (b[offset + 1] & 0xFF) + "."
                + (b[offset + 2] & 0xFF) + "." + (b[offset + 3] & 0xFF);
    }

    public static void analyzePacket(byte[] packet, int linkType) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("              WIRESHARK PACKET ANALYZER");
        System.out.println("=".repeat(60));
        System.out.println("Total Captured Packet Length: " + packet.length + " bytes\n");

        int ipOffset = 0;
        if (linkType == 1) {
            if (packet.length < 14) {
                System.out.println("Error: Packet too short to contain Ethernet frame header (< 14 bytes).");
                return;
            }
            System.out.println("------------------------------------------------------------");
            System.out.println("1. ETHERNET FRAME HEADER (Layer 2 - Data Link Layer)");
            System.out.println("------------------------------------------------------------");
            String destMac = formatMac(packet, 0);
            String srcMac = formatMac(packet, 6);
            int etherType = ((packet[12] & 0xFF) << 8) | (packet[13] & 0xFF);

            System.out.println("Destination MAC Address : " + destMac);
            System.out.println("Source MAC Address      : " + srcMac);
            System.out.printf("EtherType               : 0x%04X ", etherType);
            if (etherType == 0x0800) {
                System.out.println("(IPv4)");
            } else if (etherType == 0x0806) {
                System.out.println("(ARP)");
                return;
            } else if (etherType == 0x86DD) {
                System.out.println("(IPv6)");
                return;
            } else {
                System.out.println("(Other)");
                return;
            }
            ipOffset = 14;
        } else if (linkType == 0 && packet.length >= 4) {
            ipOffset = 4; // Loopback AF header
        }

        if (packet.length < ipOffset + 20) {
            System.out.println("Error: Packet truncated inside IPv4 header.");
            return;
        }

        System.out.println("\n------------------------------------------------------------");
        System.out.println("2. INTERNET PROTOCOL HEADER (Layer 3 - Network Layer)");
        System.out.println("------------------------------------------------------------");
        int version = (packet[ipOffset] >> 4) & 0x0F;
        if (version != 4) {
            System.out.println("Non-IPv4 packet (Version=" + version + ").");
            return;
        }
        int ihl = (packet[ipOffset] & 0x0F) * 4;
        int tos = packet[ipOffset + 1] & 0xFF;
        int totalLength = ((packet[ipOffset + 2] & 0xFF) << 8) | (packet[ipOffset + 3] & 0xFF);
        int identification = ((packet[ipOffset + 4] & 0xFF) << 8) | (packet[ipOffset + 5] & 0xFF);
        int flagsAndFrag = ((packet[ipOffset + 6] & 0xFF) << 8) | (packet[ipOffset + 7] & 0xFF);
        int flags = (flagsAndFrag >> 13) & 0x07;
        int fragOffset = (flagsAndFrag & 0x1FFF) * 8;
        int ttl = packet[ipOffset + 8] & 0xFF;
        int protocol = packet[ipOffset + 9] & 0xFF;
        int checksum = ((packet[ipOffset + 10] & 0xFF) << 8) | (packet[ipOffset + 11] & 0xFF);
        String srcIp = formatIp(packet, ipOffset + 12);
        String destIp = formatIp(packet, ipOffset + 16);

        System.out.println("IP Version              : IPv" + version);
        System.out.println("Internet Header Length  : " + ihl + " bytes");
        System.out.printf("Type of Service / DSCP  : 0x%02X\n", tos);
        System.out.println("Total Length            : " + totalLength + " bytes");
        System.out.printf("Identification          : 0x%04X (%d)\n", identification, identification);
        System.out.printf("Flags                   : 0x%02X [DF=%d, MF=%d]\n", flags, (flags >> 1) & 1, flags & 1);
        System.out.println("Fragment Offset         : " + fragOffset);
        System.out.println("Time to Live (TTL)      : " + ttl + " hops");
        String protoName = (protocol == 6) ? "TCP" : (protocol == 17) ? "UDP" : (protocol == 1) ? "ICMP" : "Other";
        System.out.println("Protocol                : " + protocol + " (" + protoName + ")");
        System.out.printf("Header Checksum         : 0x%04X\n", checksum);
        System.out.println("Source IP Address       : " + srcIp);
        System.out.println("Destination IP Address  : " + destIp);

        int transportOffset = ipOffset + ihl;
        if (protocol == 6) {
            System.out.println("\n------------------------------------------------------------");
            System.out.println("3. TCP SEGMENT HEADER (Layer 4 - Transport Layer)");
            System.out.println("------------------------------------------------------------");
            if (packet.length < transportOffset + 20) return;
            int srcPort = ((packet[transportOffset] & 0xFF) << 8) | (packet[transportOffset + 1] & 0xFF);
            int destPort = ((packet[transportOffset + 2] & 0xFF) << 8) | (packet[transportOffset + 3] & 0xFF);
            long seqNum = (((long)(packet[transportOffset + 4] & 0xFF) << 24) |
                    ((long)(packet[transportOffset + 5] & 0xFF) << 16) |
                    ((long)(packet[transportOffset + 6] & 0xFF) << 8) |
                    ((long)(packet[transportOffset + 7] & 0xFF))) & 0xFFFFFFFFL;
            long ackNum = (((long)(packet[transportOffset + 8] & 0xFF) << 24) |
                    ((long)(packet[transportOffset + 9] & 0xFF) << 16) |
                    ((long)(packet[transportOffset + 10] & 0xFF) << 8) |
                    ((long)(packet[transportOffset + 11] & 0xFF))) & 0xFFFFFFFFL;
            int dataOffset = ((packet[transportOffset + 12] >> 4) & 0x0F) * 4;
            int flagsVal = packet[transportOffset + 13] & 0xFF;
            int windowSize = ((packet[transportOffset + 14] & 0xFF) << 8) | (packet[transportOffset + 15] & 0xFF);
            int tcpChecksum = ((packet[transportOffset + 16] & 0xFF) << 8) | (packet[transportOffset + 17] & 0xFF);
            int urgentPointer = ((packet[transportOffset + 18] & 0xFF) << 8) | (packet[transportOffset + 19] & 0xFF);

            System.out.println("Source Port             : " + srcPort);
            System.out.println("Destination Port        : " + destPort);
            System.out.println("Sequence Number         : " + seqNum);
            System.out.println("Acknowledgment Number   : " + ackNum);
            System.out.println("Data Offset / Header Len: " + dataOffset + " bytes");
            System.out.printf("TCP Flags               : 0x%02X [URG=%d, ACK=%d, PSH=%d, RST=%d, SYN=%d, FIN=%d]\n",
                    flagsVal, (flagsVal >> 5) & 1, (flagsVal >> 4) & 1, (flagsVal >> 3) & 1,
                    (flagsVal >> 2) & 1, (flagsVal >> 1) & 1, flagsVal & 1);
            System.out.println("Window Size             : " + windowSize + " bytes");
            System.out.printf("Checksum                : 0x%04X\n", tcpChecksum);
            System.out.println("Urgent Pointer          : " + urgentPointer);
        } else if (protocol == 17) {
            System.out.println("\n------------------------------------------------------------");
            System.out.println("4. UDP DATAGRAM HEADER (Layer 4 - Transport Layer)");
            System.out.println("------------------------------------------------------------");
            if (packet.length < transportOffset + 8) return;
            int srcPort = ((packet[transportOffset] & 0xFF) << 8) | (packet[transportOffset + 1] & 0xFF);
            int destPort = ((packet[transportOffset + 2] & 0xFF) << 8) | (packet[transportOffset + 3] & 0xFF);
            int udpLength = ((packet[transportOffset + 4] & 0xFF) << 8) | (packet[transportOffset + 5] & 0xFF);
            int udpChecksum = ((packet[transportOffset + 6] & 0xFF) << 8) | (packet[transportOffset + 7] & 0xFF);

            System.out.println("Source Port             : " + srcPort);
            System.out.println("Destination Port        : " + destPort);
            System.out.println("UDP Length (Hdr+Data)   : " + udpLength + " bytes");
            System.out.printf("UDP Checksum            : 0x%04X\n", udpChecksum);
        }
    }

    public static void analyzeCaptureFile(String filePath, int maxPackets) throws IOException {
        byte[] data;
        try (FileInputStream fis = new FileInputStream(filePath)) {
            data = fis.readAllBytes();
        }
        if (data.length < 24) {
            System.out.println("File too small to be a capture file.");
            return;
        }
        ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int magic = bb.getInt(0);
        int count = 0;

        if (magic == 0x0A0D0D0A) {
            // PCAPNG
            int pos = 0;
            List<Integer> linkTypes = new ArrayList<>();
            while (pos + 12 <= data.length) {
                int btype = bb.getInt(pos);
                int blen = bb.getInt(pos + 4);
                if (blen < 12 || pos + blen > data.length) break;
                if (btype == 0x00000001 && blen >= 20) {
                    int lt = bb.getShort(pos + 8) & 0xFFFF;
                    linkTypes.add(lt);
                } else if (btype == 0x00000006 && blen >= 32) {
                    int ifId = bb.getInt(pos + 8);
                    int capLen = bb.getInt(pos + 20);
                    int lt = (ifId < linkTypes.size()) ? linkTypes.get(ifId) : 1;
                    if (capLen >= 0 && pos + 28 + capLen <= pos + blen - 4) {
                        byte[] pkt = Arrays.copyOfRange(data, pos + 28, pos + 28 + capLen);
                        if (count < maxPackets) analyzePacket(pkt, lt);
                        count++;
                    }
                }
                pos += blen;
            }
            System.out.println("\nParsed " + count + " packets from PCAPNG file (displayed first " + Math.min(count, maxPackets) + ").");
        } else if (magic == 0xA1B2C3D4 || magic == 0xD4C3B2A1) {
            if (magic == 0xD4C3B2A1) bb.order(ByteOrder.BIG_ENDIAN);
            int linkType = bb.getInt(20);
            int pos = 24;
            while (pos + 16 <= data.length) {
                int inclLen = bb.getInt(pos + 8);
                pos += 16;
                if (inclLen < 0 || pos + inclLen > data.length) break;
                byte[] pkt = Arrays.copyOfRange(data, pos, pos + inclLen);
                if (count < maxPackets) analyzePacket(pkt, linkType);
                count++;
                pos += inclLen;
            }
            System.out.println("\nParsed " + count + " packets from PCAP file (displayed first " + Math.min(count, maxPackets) + ").");
        } else {
            System.out.println("Unsupported capture format.");
        }
    }

    public static void main(String[] args) {
        if (args.length >= 1) {
            try {
                analyzeCaptureFile(args[0], 10);
            } catch (Exception e) {
                System.out.println("Error reading file: " + e.getMessage());
            }
            return;
        }

        Scanner sc = new Scanner(System.in);
        System.out.println("==========================================================");
        System.out.println("  WIRESHARK PACKET HEADER ANALYZER (ETHERNET/IP/TCP/UDP)");
        System.out.println("==========================================================");

        String sampleTcpHex = "000c292f759d005056c0000808004500003c1c46400040062c3fc0a80105c0a80101a1820050"
                + "381b194f00000000a00272106a770000020405b40402080a002492570000000001030307";
        String sampleUdpHex = "000c292f759d005056c0000808004500003c2a11400040111e74c0a8010508080808c4590035"
                + "00287a911a2b0100000100000000000006676f6f676c6503636f6d0000010001";

        System.out.println("Choose Input Option:");
        System.out.println("1. Analyze built-in TCP Packet trace");
        System.out.println("2. Analyze built-in UDP Packet trace");
        System.out.println("3. Enter custom Packet Hex Stream from Wireshark");
        System.out.println("4. Analyze a Wireshark .pcap / .pcapng file");
        System.out.print("Enter choice (1-4): ");

        int choice = sc.hasNextInt() ? sc.nextInt() : 1;
        sc.nextLine();

        if (choice == 1) {
            analyzePacket(hexStringToByteArray(sampleTcpHex), 1);
        } else if (choice == 2) {
            analyzePacket(hexStringToByteArray(sampleUdpHex), 1);
        } else if (choice == 3) {
            System.out.println("Paste Packet Hex Stream:");
            analyzePacket(hexStringToByteArray(sc.nextLine().trim()), 1);
        } else if (choice == 4) {
            System.out.print("Enter .pcap / .pcapng file path: ");
            try {
                analyzeCaptureFile(sc.nextLine().trim(), 10);
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        sc.close();
    }
}
