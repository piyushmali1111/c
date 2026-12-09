import java.net.*;

/**
 * Go-Back-N (GBN) Sliding Window Protocol Receiver
 * Peer-to-Peer implementation over UDP (Port 9001)
 * Accepts only in-order frames and sends cumulative ACKs.
 * Discards out-of-order frames.
 */
public class GBNReceiver {
    private static final int PORT = 9001;

    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("      GO-BACK-N (GBN) RECEIVER (Port " + PORT + ")       ");
        System.out.println("==========================================================");

        try (DatagramSocket socket = new DatagramSocket(PORT)) {
            byte[] receiveBuffer = new byte[1024];
            int expectedSeq = 0;
            boolean simulatedLossDone = false;

            System.out.println("[Receiver] Listening on UDP port " + PORT + "...\n");

            while (true) {
                DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);
                socket.receive(receivePacket);

                String rawMessage = new String(receivePacket.getData(), 0, receivePacket.getLength()).trim();
                InetAddress senderIP = receivePacket.getAddress();
                int senderPort = receivePacket.getPort();

                // Termination signal
                if (rawMessage.equals("END")) {
                    System.out.println("\n[Receiver] Received END signal. Total in-order frames accepted: " + expectedSeq);
                    byte[] endAck = "ACK:END".getBytes();
                    socket.send(new DatagramPacket(endAck, endAck.length, senderIP, senderPort));
                    break;
                }

                // Process data frame
                if (rawMessage.startsWith("SEQ:")) {
                    int pipeIndex = rawMessage.indexOf("|DATA:");
                    if (pipeIndex == -1) continue;

                    int seqNum = Integer.parseInt(rawMessage.substring(4, pipeIndex));
                    String data = rawMessage.substring(pipeIndex + 6);

                    // Simulate single packet loss at frame 2 for demonstration
                    if (seqNum == 2 && !simulatedLossDone) {
                        System.out.println("[Receiver] *** [SIMULATED PACKET DROP] Dropped Frame " + seqNum + " [Data: \"" + data + "\"] to trigger timeout ***");
                        simulatedLossDone = true;
                        continue; // Do not send ACK, causing timeout at Sender
                    }

                    if (seqNum == expectedSeq) {
                        System.out.println("[Receiver] ACCEPTED IN-ORDER -> Frame " + seqNum + " | Data: \"" + data + "\"");
                        
                        // Send cumulative ACK for this frame
                        String ackMsg = "ACK:" + expectedSeq;
                        byte[] sendData = ackMsg.getBytes();
                        DatagramPacket ackPacket = new DatagramPacket(sendData, sendData.length, senderIP, senderPort);
                        socket.send(ackPacket);
                        System.out.println("[Receiver] Sent Cumulative ACK: " + expectedSeq);

                        expectedSeq++;
                    } else {
                        System.out.println("[Receiver] OUT-OF-ORDER -> Received Frame " + seqNum + 
                                           " (Expected " + expectedSeq + ") -> DISCARDED.");
                        
                        // Resend cumulative ACK for the highest consecutively received frame
                        if (expectedSeq > 0) {
                            int lastGoodAck = expectedSeq - 1;
                            String ackMsg = "ACK:" + lastGoodAck;
                            byte[] sendData = ackMsg.getBytes();
                            DatagramPacket ackPacket = new DatagramPacket(sendData, sendData.length, senderIP, senderPort);
                            socket.send(ackPacket);
                            System.out.println("[Receiver] Re-sent Cumulative ACK for last good frame: " + lastGoodAck);
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[Receiver Error] " + e.getMessage());
            e.printStackTrace();
        }
    }
}