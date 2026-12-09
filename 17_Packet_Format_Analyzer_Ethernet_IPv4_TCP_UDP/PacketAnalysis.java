import java.util.Scanner;

public class PacketAnalysis {
    private static int u8(byte[] pkt, int i) {
        return pkt[i] & 0xFF;
    }

    private static int u16(byte[] pkt, int i) {
        return ((pkt[i] & 0xFF) << 8) | (pkt[i + 1] & 0xFF);
    }

    private static long u32(byte[] pkt, int i) {
        return ((pkt[i] & 0xFFL) << 24)
             | ((pkt[i + 1] & 0xFFL) << 16)
             | ((pkt[i + 2] & 0xFFL) << 8)
             | (pkt[i + 3] & 0xFFL);
    }

    private static String formatMac(byte[] pkt, int offset) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append(String.format("%02X", u8(pkt, offset + i)));
            if (i < 5) sb.append(':');
        }
        return sb.toString();
    }

    private static String formatIp(byte[] pkt, int offset) {
        return u8(pkt, offset) + "." + u8(pkt, offset + 1) + "."
             + u8(pkt, offset + 2) + "." + u8(pkt, offset + 3);
    }

    private static void analyzePacket(byte[] packet) {
        if (packet.length < 14) {
            System.out.println("Error: Packet frame too small for Ethernet header.");
            return;
        }

        System.out.println("\n=== ETHERNET FRAME HEADER ===");
        System.out.println("Destination MAC : " + formatMac(packet, 0));
        System.out.println("Source MAC      : " + formatMac(packet, 6));

        int etherType = u16(packet, 12);
        String etherName = "";
        if (etherType == 0x0800) etherName = " (IPv4)";
        else if (etherType == 0x0806) etherName = " (ARP)";
        else if (etherType == 0x86DD) etherName = " (IPv6)";
        System.out.printf("EtherType       : 0x%04X%s%n", etherType, etherName);

        if (etherType != 0x0800) {
            System.out.println("Non-IPv4 frame analysis not supported.");
            return;
        }

        int ipOffset = 14;
        if (packet.length < ipOffset + 20) {
            System.out.println("Error: Packet frame too small for IPv4 header.");
            return;
        }

        int verIhl = u8(packet, ipOffset);
        int version = (verIhl >> 4) & 0x0F;
        int ihl = verIhl & 0x0F;
        int ipHeaderLen = ihl * 4;
        int tos = u8(packet, ipOffset + 1);
        int totalLen = u16(packet, ipOffset + 2);
        int identification = u16(packet, ipOffset + 4);
        int flagsFrag = u16(packet, ipOffset + 6);
        boolean df = (flagsFrag & 0x4000) != 0;
        boolean mf = (flagsFrag & 0x2000) != 0;
        int fragOffset = flagsFrag & 0x1FFF;
        int ttl = u8(packet, ipOffset + 8);
        int protocol = u8(packet, ipOffset + 9);
        int checksum = u16(packet, ipOffset + 10);

        String protoName = "";
        if (protocol == 6) protoName = " (TCP)";
        else if (protocol == 17) protoName = " (UDP)";
        else if (protocol == 1) protoName = " (ICMP)";

        System.out.println("\n=== IPV4 HEADER ===");
        System.out.println("Version         : " + version);
        System.out.println("Header Length   : " + ipHeaderLen + " bytes (IHL=" + ihl + ")");
        System.out.printf("Type of Service : 0x%02X%n", tos);
        System.out.println("Total Length    : " + totalLen + " bytes");
        System.out.printf("Identification  : 0x%04X%n", identification);
        System.out.println("Flags           : DF=" + (df ? "1" : "0") + ", MF=" + (mf ? "1" : "0"));
        System.out.println("Fragment Offset : " + fragOffset);
        System.out.println("Time to Live    : " + ttl);
        System.out.println("Protocol        : " + protocol + protoName);
        System.out.printf("Header Checksum : 0x%04X%n", checksum);
        System.out.println("Source IP       : " + formatIp(packet, ipOffset + 12));
        System.out.println("Destination IP  : " + formatIp(packet, ipOffset + 16));

        int transportOffset = ipOffset + ipHeaderLen;

        if (protocol == 6) {
            if (packet.length < transportOffset + 20) {
                System.out.println("Error: Packet frame too small for TCP header.");
                return;
            }

            int srcPort = u16(packet, transportOffset);
            int dstPort = u16(packet, transportOffset + 2);
            long seqNum = u32(packet, transportOffset + 4);
            long ackNum = u32(packet, transportOffset + 8);
            int dataOffset = (u8(packet, transportOffset + 12) >> 4) & 0x0F;
            int tcpHeaderLen = dataOffset * 4;
            int flags = u8(packet, transportOffset + 13);
            int window = u16(packet, transportOffset + 14);
            int tcpChecksum = u16(packet, transportOffset + 16);
            int urgentPtr = u16(packet, transportOffset + 18);
            int payloadSize = Math.max(0, totalLen - ipHeaderLen - tcpHeaderLen);

            StringBuilder flagStr = new StringBuilder("[ ");
            if ((flags & 0x20) != 0) flagStr.append("URG ");
            if ((flags & 0x10) != 0) flagStr.append("ACK ");
            if ((flags & 0x08) != 0) flagStr.append("PSH ");
            if ((flags & 0x04) != 0) flagStr.append("RST ");
            if ((flags & 0x02) != 0) flagStr.append("SYN ");
            if ((flags & 0x01) != 0) flagStr.append("FIN ");
            flagStr.append("]");

            System.out.println("\n=== TCP HEADER ===");
            System.out.println("Source Port     : " + srcPort);
            System.out.println("Destination Port: " + dstPort);
            System.out.println("Sequence Number : " + seqNum);
            System.out.println("Acknowledge Num : " + ackNum);
            System.out.println("Header Length   : " + tcpHeaderLen + " bytes (Offset=" + dataOffset + ")");
            System.out.println("Flags           : " + flagStr);
            System.out.println("Window Size     : " + window);
            System.out.printf("Checksum        : 0x%04X%n", tcpChecksum);
            System.out.println("Urgent Pointer  : " + urgentPtr);
            System.out.println("Payload Length  : " + payloadSize + " bytes");
        } else if (protocol == 17) {
            if (packet.length < transportOffset + 8) {
                System.out.println("Error: Packet frame too small for UDP header.");
                return;
            }

            int srcPort = u16(packet, transportOffset);
            int dstPort = u16(packet, transportOffset + 2);
            int udpLen = u16(packet, transportOffset + 4);
            int udpChecksum = u16(packet, transportOffset + 6);
            int payloadSize = Math.max(0, udpLen - 8);

            System.out.println("\n=== UDP HEADER ===");
            System.out.println("Source Port     : " + srcPort);
            System.out.println("Destination Port: " + dstPort);
            System.out.println("Length          : " + udpLen + " bytes");
            System.out.printf("Checksum        : 0x%04X%n", udpChecksum);
            System.out.println("Payload Length  : " + payloadSize + " bytes");
        }
    }

    public static void main(String[] args) {
        byte[] tcpFrame = {
            (byte) 0x00, (byte) 0x0C, (byte) 0x29, (byte) 0x4F, (byte) 0x8E, (byte) 0x35,
            (byte) 0x00, (byte) 0x50, (byte) 0x56, (byte) 0xC0, (byte) 0x00, (byte) 0x08,
            (byte) 0x08, (byte) 0x00,
            (byte) 0x45, (byte) 0x00, (byte) 0x00, (byte) 0x3C,
            (byte) 0x1C, (byte) 0x6B, (byte) 0x40, (byte) 0x00,
            (byte) 0x40, (byte) 0x06, (byte) 0x72, (byte) 0xC2,
            (byte) 0xC0, (byte) 0xA8, (byte) 0x01, (byte) 0x69,
            (byte) 0x5D, (byte) 0xB8, (byte) 0xD8, (byte) 0x22,
            (byte) 0xC3, (byte) 0x50, (byte) 0x00, (byte) 0x50,
            (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x01,
            (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00,
            (byte) 0x70, (byte) 0x02, (byte) 0xFA, (byte) 0xF0,
            (byte) 0x27, (byte) 0x94, (byte) 0x00, (byte) 0x00,
            (byte) 0x02, (byte) 0x04, (byte) 0x05, (byte) 0xB4,
            (byte) 0x01, (byte) 0x03, (byte) 0x03, (byte) 0x08
        };

        byte[] udpFrame = {
            (byte) 0x00, (byte) 0x0C, (byte) 0x29, (byte) 0x4F, (byte) 0x8E, (byte) 0x35,
            (byte) 0x00, (byte) 0x50, (byte) 0x56, (byte) 0xC0, (byte) 0x00, (byte) 0x08,
            (byte) 0x08, (byte) 0x00,
            (byte) 0x45, (byte) 0x00, (byte) 0x00, (byte) 0x2E,
            (byte) 0x2D, (byte) 0x4E, (byte) 0x00, (byte) 0x00,
            (byte) 0x40, (byte) 0x11, (byte) 0x8E, (byte) 0x14,
            (byte) 0xC0, (byte) 0xA8, (byte) 0x01, (byte) 0x69,
            (byte) 0x08, (byte) 0x08, (byte) 0x08, (byte) 0x08,
            (byte) 0xC4, (byte) 0x00, (byte) 0x00, (byte) 0x35,
            (byte) 0x00, (byte) 0x1A, (byte) 0xE2, (byte) 0xC8,
            (byte) 0x12, (byte) 0x34, (byte) 0x01, (byte) 0x00,
            (byte) 0x00, (byte) 0x01, (byte) 0x00, (byte) 0x00,
            (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x00,
            (byte) 0x03, (byte) 0x77, (byte) 0x77, (byte) 0x77,
            (byte) 0x00, (byte) 0x00, (byte) 0x01, (byte) 0x00
        };

        try (Scanner sc = new Scanner(System.in)) {
            while (true) {
                System.out.println("\n1. Analyze TCP Packet Frame");
                System.out.println("2. Analyze UDP Packet Frame");
                System.out.println("3. Analyze Both Packet Frames");
                System.out.println("4. Exit");
                System.out.print("Enter choice: ");
                if (!sc.hasNextLine()) break;

                int choice;
                try {
                    choice = Integer.parseInt(sc.nextLine().trim());
                } catch (NumberFormatException e) {
                    System.out.println("Invalid choice.");
                    continue;
                }

                if (choice == 1) {
                    analyzePacket(tcpFrame);
                } else if (choice == 2) {
                    analyzePacket(udpFrame);
                } else if (choice == 3) {
                    System.out.println("\n>>> Frame 1: TCP Packet Frame <<<");
                    analyzePacket(tcpFrame);
                    System.out.println("\n>>> Frame 2: UDP Packet Frame <<<");
                    analyzePacket(udpFrame);
                } else if (choice == 4) {
                    break;
                } else {
                    System.out.println("Invalid choice.");
                }
            }
        }
    }
}
