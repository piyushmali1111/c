import java.net.*;
import java.util.Scanner;

public class OneBitARQReceiver {
    public static void main(String[] args) throws Exception {
        try (Scanner sc = new Scanner(System.in);
             DatagramSocket socket = new DatagramSocket(9000)) {
            byte[] buffer = new byte[1024];
            int expectedSeq = 0;
            int count = 0;

            System.out.println("Receiver running on port 9000...");
            System.out.println("Waiting for frames from sender...\n");

            while (true) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                String msg = new String(packet.getData(), 0, packet.getLength()).trim();
                InetAddress senderIp = packet.getAddress();
                int senderPort = packet.getPort();

                if (msg.equals("END")) {
                    System.out.println("\nReceived END signal. Total frames delivered: " + count);
                    break;
                }

                String[] parts = msg.split(" ", 2);
                int seq = Integer.parseInt(parts[0]);
                String data = parts[1];

                if (seq == expectedSeq) {
                    System.out.println("\n[New Frame Received] Frame " + seq + " [Data: " + data + "]");
                    System.out.print("Enter ACK seq to send (0 or 1, or press Enter to drop): ");
                    String input = sc.nextLine().trim();

                    if (input.equals("0") || input.equals("1") || input.equalsIgnoreCase("ACK 0") || input.equalsIgnoreCase("ACK 1")) {
                        int ackSeq = input.endsWith("1") ? 1 : 0;
                        String ack = "ACK " + ackSeq;
                        byte[] ackBytes = ack.getBytes();
                        socket.send(new DatagramPacket(ackBytes, ackBytes.length, senderIp, senderPort));
                        System.out.println("-> Sent: " + ack);

                        if (ackSeq == expectedSeq) {
                            count++;
                            expectedSeq = 1 - expectedSeq;
                        } else {
                            System.out.println("-> Mismatched ACK sent (" + ackSeq + " instead of expected " + expectedSeq + ").");
                        }
                    } else {
                        System.out.println("-> ACK not sent (Simulating silence/drop. Sender will timeout and retransmit).");
                    }
                } else {
                    System.out.println("\n[Duplicate Frame " + seq + " received from retransmission -> Auto-ACK sent]");
                    String ack = "ACK " + seq;
                    byte[] ackBytes = ack.getBytes();
                    socket.send(new DatagramPacket(ackBytes, ackBytes.length, senderIp, senderPort));
                }
            }
        }
    }
}
