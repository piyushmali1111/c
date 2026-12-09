import java.io.*;
import java.net.*;
import java.util.Scanner;

public class Sender {
    private static final int PORT = 5000;
    private static final int CHUNK_SIZE = 1024;
    private static final int TIMEOUT_MS = 2000;
    private static final int MAX_RETRIES = 10;

    public static void main(String[] args) throws Exception {
        String ipStr;
        String filePath;

        if (args.length >= 2) {
            ipStr = args[0].trim();
            filePath = args[1];
        } else {
            try (Scanner sc = new Scanner(System.in)) {
                System.out.print("Receiver IP (Enter for 127.0.0.1): ");
                ipStr = sc.nextLine().trim();
                if (ipStr.isEmpty()) {
                    ipStr = "127.0.0.1";
                }
                System.out.print("File path: ");
                filePath = sc.nextLine().trim();
            }
        }

        File file = new File(filePath);
        if (!file.isFile()) {
            System.out.println("Error opening file: " + filePath);
            return;
        }

        long fileSize = file.length();
        String fileName = file.getName();
        InetAddress ip = InetAddress.getByName(ipStr);

        try (DatagramSocket socket = new DatagramSocket();
             FileInputStream input = new FileInputStream(file)) {
            socket.setSoTimeout(TIMEOUT_MS);
            System.out.println("Sending " + fileName + " (" + fileSize + " bytes) to " + ipStr + ":" + PORT);

            byte[] buffer = new byte[CHUNK_SIZE];
            byte[] ackBuffer = new byte[16];
            DatagramPacket ackPacket = new DatagramPacket(ackBuffer, ackBuffer.length);
            int seq = 1;
            long totalSent = 0;

            while (totalSent < fileSize || (fileSize == 0 && seq == 1)) {
                int count = (fileSize == 0) ? 0 : input.read(buffer);
                if (count < 0) {
                    break;
                }
                totalSent += count;
                boolean isLast = totalSent >= fileSize;

                ByteArrayOutputStream packetBytes = new ByteArrayOutputStream();
                try (DataOutputStream out = new DataOutputStream(packetBytes)) {
                    out.writeUTF(fileName);
                    out.writeInt(seq);
                    out.writeBoolean(isLast);
                    out.writeInt(count);
                    if (count > 0) {
                        out.write(buffer, 0, count);
                    }
                }

                byte[] packetData = packetBytes.toByteArray();
                DatagramPacket packet = new DatagramPacket(packetData, packetData.length, ip, PORT);

                boolean acked = false;
                int retries = 0;
                while (!acked && retries < MAX_RETRIES) {
                    socket.send(packet);
                    System.out.println("Sent packet " + seq + " (" + count + " bytes)");
                    try {
                        while (true) {
                            ackPacket.setLength(ackBuffer.length);
                            socket.receive(ackPacket);
                            try (DataInputStream ackIn = new DataInputStream(
                                    new ByteArrayInputStream(ackPacket.getData(), ackPacket.getOffset(), ackPacket.getLength()))) {
                                int ack = ackIn.readInt();
                                if (ack == seq) {
                                    System.out.println("Received ACK " + ack);
                                    acked = true;
                                    break;
                                }
                            }
                        }
                    } catch (SocketTimeoutException e) {
                        retries++;
                        System.out.println("Timeout or lost packet. Retrying packet " + seq + " (" + retries + "/" + MAX_RETRIES + ")...");
                    }
                }

                if (!acked) {
                    System.out.println("Failed to receive ACK for packet " + seq + " after " + MAX_RETRIES + " retries.");
                    return;
                }

                if (isLast) {
                    break;
                }
                seq++;
            }

            System.out.println("File transfer completed successfully.");
        }
    }
}
