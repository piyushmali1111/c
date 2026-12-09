import java.net.*;
import java.util.Scanner;

/**
 * Go-Back-N (GBN) Sliding Window Protocol Sender
 * Peer-to-Peer implementation over UDP (Port 9001)
 * Window size is dynamically determined by the formula: N = 2^i - 1
 * where i is the sequence bit count / window exponent.
 */
public class GBNSender {
    private static final int RECEIVER_PORT = 9001;
    private static final int TIMEOUT_MS = 2500;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);


        System.out.println("       GO-BACK-N (GBN) SLIDING WINDOW SENDER             ");


        // 1. User inputs sequence bit parameter i
        System.out.print("Enter bit parameter (i) for window formula 2^i - 1 [e.g., 2 for N=3, 3 for N=7]: ");
        int iBit = 2;
        try {
            iBit = Integer.parseInt(scanner.nextLine().trim());
            if (iBit < 1) iBit = 1;
        } catch (Exception e) {
            System.out.println("Defaulting to i = 2.");
            iBit = 2;
        }
        int windowSize = (int) Math.pow(2, iBit) - 1;
        System.out.println("-->  Window Size (N) = 2^" + iBit + " - 1 = " + windowSize);

        // 2. User inputs total number of frames
        System.out.print("\nEnter total number of frames to send : ");
        int totalFrames = 8;
        try {
            totalFrames = Integer.parseInt(scanner.nextLine().trim());
            if (totalFrames < 1) totalFrames = 1;
        } catch (Exception e) {
            System.out.println("Defaulting to 8 frames.");
            totalFrames = 8;
        }

        // 3. User inputs frame payloads
        String[] framePayloads = new String[totalFrames];
        System.out.println("\n--- Enter  for Each Frame ---");
        System.out.print("Do you want to enter custom data for each frame? : ");
        String customChoice = scanner.nextLine().trim();

        if (customChoice.equalsIgnoreCase("y")) {
            for (int idx = 0; idx < totalFrames; idx++) {
                System.out.print("Enter data for Frame " + idx + ": ");
                String input = scanner.nextLine().trim();
                framePayloads[idx] = input.isEmpty() ? "frame" + (idx + 1) : input;
            }
        } else {
            for (int idx = 0; idx < totalFrames; idx++) {
                framePayloads[idx] = "frame" + (idx + 1);
            }
            System.out.println("Auto-generated payloads: frame1, frame2, ... frame" + totalFrames);
        }
        scanner.close();

        System.out.println("\n[Sender Config Summary]");
        System.out.println("  Total Frames: " + totalFrames);
        System.out.println("  Bit parameter (i): " + iBit + " => Window Size (N = 2^i - 1): " + windowSize);
        System.out.println("  Max unacknowledged frames in transit: " + windowSize);
        System.out.println("  Timeout: " + TIMEOUT_MS + " ms");
        System.out.println("  Target Receiver: 127.0.0.1:" + RECEIVER_PORT);
        System.out.println("----------------------------------------------------------\n");

        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(TIMEOUT_MS);
            InetAddress receiverIP = InetAddress.getByName("127.0.0.1");
            byte[] receiveBuffer = new byte[1024];

            int base = 0;
            int nextSeqNum = 0;

            while (base < totalFrames) {
                // Send all frames within the sliding window [base, base + windowSize - 1]
                while (nextSeqNum < base + windowSize && nextSeqNum < totalFrames) {
                    String packetData = "SEQ:" + nextSeqNum + "|DATA:" + framePayloads[nextSeqNum];
                    byte[] sendBytes = packetData.getBytes();
                    DatagramPacket packet = new DatagramPacket(sendBytes, sendBytes.length, receiverIP, RECEIVER_PORT);
                    socket.send(packet);

                    System.out.println("[Sender] --> Sent Frame " + nextSeqNum + " [Data: \"" + framePayloads[nextSeqNum] + 
                                       "\"] | Window: [" + base + " .. " + Math.min(base + windowSize - 1, totalFrames - 1) + "]");
                    nextSeqNum++;
                }

                // Await ACKs from receiver
                try {
                    DatagramPacket ackPacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                    socket.receive(ackPacket);

                    String ackStr = new String(ackPacket.getData(), 0, ackPacket.getLength()).trim();
                    if (ackStr.startsWith("ACK:")) {
                        int ackSeq = Integer.parseInt(ackStr.substring(4));
                        System.out.println("[Sender] <-- Received Cumulative ACK: " + ackSeq);

                        if (ackSeq >= base) {
                            int oldBase = base;
                            base = ackSeq + 1;
                            System.out.println("  [Window Slide] Window slid forward from Base " + oldBase + " -> Base " + base);
                        } else {
                            System.out.println("  [Duplicate ACK] ACK " + ackSeq + " is behind base " + base + ". Ignored.");
                        }
                    }
                } catch (SocketTimeoutException e) {
                    // Time-bound operation: Retransmit full window from base
                    System.out.println("\n[Sender] *** [TIMEOUT EXPIRED] Timer (" + TIMEOUT_MS + " ms) elapsed! ***");
                    System.out.println("[Sender] >>> Time-bound GBN Go-Back: Retransmitting window from Base " + base + 
                                       " to " + (nextSeqNum - 1) + "...\n");
                    nextSeqNum = base; // Reset sequence to base to re-send window
                }
            }

            // Signal End of Stream
            byte[] endData = "END".getBytes();
            socket.send(new DatagramPacket(endData, endData.length, receiverIP, RECEIVER_PORT));

            try {
                DatagramPacket endAck = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                socket.receive(endAck);
            } catch (Exception ignored) {}


            System.out.println(" [Sender] All " + totalFrames + " frames acknowledged successfully via GBN!");


        } catch (Exception e) {
            System.err.println("[Sender Error] " + e.getMessage());
            e.printStackTrace();
        }
    }
}