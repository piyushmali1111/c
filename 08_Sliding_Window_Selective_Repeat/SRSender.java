import java.net.*;
import java.util.Scanner;

/**
 * Selective Repeat (SR) Sliding Window Protocol Sender
 * Peer-to-Peer implementation over UDP (Port 9002)
 * Allows unacknowledged frames within window size W = 2^(i-1) (or formula 2^i - 1).
 * Features individual frame timers and selective retransmission of lost frames only.
 */
public class SRSender {
    private static final int RECEIVER_PORT = 9002;
    private static final int TIMEOUT_MS = 2500;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("==========================================================");
        System.out.println("     SELECTIVE REPEAT (SR) SLIDING WINDOW SENDER          ");
        System.out.println("==========================================================");
        System.out.println("Formula: Window Size W = 2^(i-1)  (or max 2^i - 1)\n");

        // 1. Bit parameter i
        System.out.print("Enter bit parameter (i) for sequence/window calculation [e.g., 3]: ");
        int iBit = 3;
        try {
            iBit = Integer.parseInt(scanner.nextLine().trim());
            if (iBit < 1) iBit = 1;
        } catch (Exception e) {
            System.out.println("Defaulting to i = 3.");
            iBit = 3;
        }
        int windowSize = (int) Math.pow(2, iBit - 1);
        if (windowSize < 1) windowSize = 1;
        System.out.println("--> Calculated SR Window Size (W) = 2^(" + iBit + "-1) = " + windowSize);

        // 2. Total frames
        System.out.print("\nEnter total number of frames to send [e.g., 8 or 10 or 50]: ");
        int totalFrames = 8;
        try {
            totalFrames = Integer.parseInt(scanner.nextLine().trim());
            if (totalFrames < 1) totalFrames = 1;
        } catch (Exception e) {
            System.out.println("Defaulting to 8 frames.");
            totalFrames = 8;
        }

        // 3. Frame payloads
        String[] framePayloads = new String[totalFrames];
        System.out.println("\n--- Enter Payload for Each Frame ---");
        System.out.print("Do you want to enter custom data for each frame? (y/n, default n): ");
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
        System.out.println("  Bit parameter (i): " + iBit + " => SR Window Size (W): " + windowSize);
        System.out.println("  Timeout per frame: " + TIMEOUT_MS + " ms");
        System.out.println("  Target Receiver: 127.0.0.1:" + RECEIVER_PORT);
        System.out.println("----------------------------------------------------------\n");

        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(200); // Poll every 200ms to check individual frame timers
            InetAddress receiverIP = InetAddress.getByName("127.0.0.1");
            byte[] receiveBuffer = new byte[1024];

            boolean[] acked = new boolean[totalFrames];
            boolean[] sent = new boolean[totalFrames];
            long[] sendTimestamps = new long[totalFrames];

            int base = 0;
            int nextSeq = 0;

            while (base < totalFrames) {
                // Send new frames within current window [base, base + windowSize - 1]
                while (nextSeq < base + windowSize && nextSeq < totalFrames) {
                    if (!sent[nextSeq]) {
                        String packetData = "SEQ:" + nextSeq + "|DATA:" + framePayloads[nextSeq];
                        byte[] sendBytes = packetData.getBytes();
                        DatagramPacket packet = new DatagramPacket(sendBytes, sendBytes.length, receiverIP, RECEIVER_PORT);
                        socket.send(packet);

                        sent[nextSeq] = true;
                        sendTimestamps[nextSeq] = System.currentTimeMillis();

                        System.out.println("[Sender] --> Sent Frame " + nextSeq + " [Data: \"" + framePayloads[nextSeq] + 
                                           "\"] | Window: [" + base + " .. " + Math.min(base + windowSize - 1, totalFrames - 1) + "]");
                    }
                    nextSeq++;
                }

                // Check for incoming Selective ACKs
                try {
                    DatagramPacket ackPacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                    socket.receive(ackPacket);

                    String ackStr = new String(ackPacket.getData(), 0, ackPacket.getLength()).trim();
                    if (ackStr.startsWith("ACK:")) {
                        int ackSeq = Integer.parseInt(ackStr.substring(4));
                        System.out.println("[Sender] <-- Received Selective ACK: " + ackSeq);

                        if (ackSeq >= 0 && ackSeq < totalFrames) {
                            acked[ackSeq] = true;
                        }

                        // Slide window base past all contiguous acknowledged frames
                        int oldBase = base;
                        while (base < totalFrames && acked[base]) {
                            base++;
                        }
                        if (base > oldBase) {
                            System.out.println("  [Window Slide] Window slid forward from Base " + oldBase + " -> Base " + base);
                        }
                    }
                } catch (SocketTimeoutException ignored) {
                    // Handled by timer check below
                }

                // Time-bound check: Check individual timers for unacknowledged frames in current window
                long now = System.currentTimeMillis();
                for (int f = base; f < Math.min(base + windowSize, totalFrames); f++) {
                    if (sent[f] && !acked[f] && (now - sendTimestamps[f] > TIMEOUT_MS)) {
                        System.out.println("\n[Sender] *** [FRAME TIMEOUT] Timer expired for Frame " + f + " (" + TIMEOUT_MS + " ms)! ***");
                        System.out.println("[Sender] >>> Time-bound Selective Retransmission: Resending ONLY Frame " + f + "...");

                        String packetData = "SEQ:" + f + "|DATA:" + framePayloads[f];
                        byte[] sendBytes = packetData.getBytes();
                        DatagramPacket packet = new DatagramPacket(sendBytes, sendBytes.length, receiverIP, RECEIVER_PORT);
                        socket.send(packet);

                        sendTimestamps[f] = System.currentTimeMillis(); // Reset timer for this frame
                    }
                }
            }

            // Signal End of Stream
            byte[] endData = "END".getBytes();
            socket.send(new DatagramPacket(endData, endData.length, receiverIP, RECEIVER_PORT));

            try {
                DatagramPacket endAck = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                socket.setSoTimeout(1000);
                socket.receive(endAck);
            } catch (Exception ignored) {}

            System.out.println("\n==========================================================");
            System.out.println(" [Sender] All " + totalFrames + " frames acknowledged successfully via Selective Repeat!");
            System.out.println("==========================================================");

        } catch (Exception e) {
            System.err.println("[Sender Error] " + e.getMessage());
            e.printStackTrace();
        }
    }
}