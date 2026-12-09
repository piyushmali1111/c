import java.net.*;
import java.util.*;

/**
 * Selective Repeat (SR) Sliding Window Protocol Receiver
 * Peer-to-Peer implementation over UDP (Port 9002)
 * Selectively acknowledges individual frames and buffers out-of-order frames
 * within the receiver window before delivering them in-order to the application.
 */
public class SRReceiver {
    private static final int PORT = 9002;
    private static final int WINDOW_SIZE = 4; // Receiver window capacity

    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("   SELECTIVE REPEAT (SR) RECEIVER (Port " + PORT + ")    ");
        System.out.println("==========================================================");

        try (DatagramSocket socket = new DatagramSocket(PORT)) {
            byte[] receiveBuffer = new byte[1024];
            int rcvBase = 0;
            Map<Integer, String> packetBuffer = new HashMap<>();
            boolean simulatedLossDone = false;

            System.out.println("[Receiver] Listening on UDP port " + PORT + " with Window Size = " + WINDOW_SIZE + "...\n");

            while (true) {
                DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                socket.receive(receivePacket);

                String rawMessage = new String(receivePacket.getData(), 0, receivePacket.getLength()).trim();
                InetAddress senderIP = receivePacket.getAddress();
                int senderPort = receivePacket.getPort();

                // Termination signal
                if (rawMessage.equals("END")) {
                    System.out.println("\n[Receiver] Received END signal. Total frames delivered to application: " + rcvBase);
                    byte[] endAck = "ACK:END".getBytes();
                    socket.send(new DatagramPacket(endAck, endAck.length, senderIP, senderPort));
                    break;
                }

                // Parse packet: SEQ:<seqNum>|DATA:<payload>
                if (rawMessage.startsWith("SEQ:")) {
                    int pipeIndex = rawMessage.indexOf("|DATA:");
                    if (pipeIndex == -1) continue;

                    int seqNum = Integer.parseInt(rawMessage.substring(4, pipeIndex));
                    String data = rawMessage.substring(pipeIndex + 6);

                    // Simulated drop of Frame 2 once for demonstration
                    if (seqNum == 2 && !simulatedLossDone) {
                        System.out.println("[Receiver] *** [SIMULATED PACKET DROP] Dropped Frame " + seqNum + " [Data: \"" + data + "\"] ***");
                        simulatedLossDone = true;
                        continue; // Drop packet without sending ACK
                    }

                    // Always send Selective ACK for any frame received in or before current window
                    String ackMsg = "ACK:" + seqNum;
                    byte[] sendData = ackMsg.getBytes();
                    DatagramPacket ackPacket = new DatagramPacket(sendData, sendData.length, senderIP, senderPort);
                    socket.send(ackPacket);
                    System.out.println("[Receiver] Sent Selective ACK: " + seqNum);

                    // Check if frame falls within the receiver window [rcvBase, rcvBase + WINDOW_SIZE - 1]
                    if (seqNum >= rcvBase && seqNum < rcvBase + WINDOW_SIZE) {
                        if (!packetBuffer.containsKey(seqNum)) {
                            packetBuffer.put(seqNum, data);
                            System.out.println("[Receiver] --> BUFFERED Frame " + seqNum + " [Data: \"" + data + 
                                               "\"] | Current Window: [" + rcvBase + " .. " + (rcvBase + WINDOW_SIZE - 1) + "]");
                        }

                        // Deliver contiguous frames from rcvBase to application
                        while (packetBuffer.containsKey(rcvBase)) {
                            String deliveredData = packetBuffer.remove(rcvBase);
                            System.out.println("  [Application Delivery] Delivered In-Order Frame " + rcvBase + " -> \"" + deliveredData + "\"");
                            rcvBase++;
                        }
                    } else if (seqNum < rcvBase) {
                        System.out.println("[Receiver] Duplicate/Already Delivered Frame " + seqNum + " received. Re-ACK sent.");
                    } else {
                        System.out.println("[Receiver] Frame " + seqNum + " is beyond receiver window. Ignored.");
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[Receiver Error] " + e.getMessage());
            e.printStackTrace();
        }
    }
}