import java.net.*;
import java.util.Scanner;

public class OneBitARQSender {
    public static void main(String[] args) throws Exception {
        try (Scanner sc = new Scanner(System.in);
             DatagramSocket socket = new DatagramSocket()) {
            System.out.println("--- 1-Bit ARQ Sender (W = 2^1 - 1 = 1) ---");
            System.out.print("Enter number of frames: ");
            int n = sc.nextInt();
            sc.nextLine();

            String[] frames = new String[n];
            for (int i = 0; i < n; i++) {
                System.out.print("Enter frame " + (i + 1) + ": ");
                frames[i] = sc.nextLine();
            }

            socket.setSoTimeout(10000);
            InetAddress ip = InetAddress.getByName("localhost");
            byte[] buffer = new byte[1024];
            int seq = 0;

            for (int i = 0; i < n; i++) {
                String msg = seq + " " + frames[i];
                byte[] data = msg.getBytes();
                DatagramPacket sendPacket = new DatagramPacket(data, data.length, ip, 9000);

                boolean acked = false;
                while (!acked) {
                    System.out.println("\nSending: Frame " + (i + 1) + " [Seq: " + seq + ", Data: " + frames[i] + "]");
                    System.out.println("Waiting for Receiver to acknowledge (10s timeout)...");
                    socket.send(sendPacket);

                    try {
                        DatagramPacket ackPacket = new DatagramPacket(buffer, buffer.length);
                        socket.receive(ackPacket);

                        String ack = new String(ackPacket.getData(), 0, ackPacket.getLength()).trim();
                        System.out.println("Received: " + ack);

                        if (ack.equals("ACK " + seq)) {
                            System.out.println("-> Frame " + (i + 1) + " acknowledged successfully.");
                            acked = true;
                            seq = 1 - seq;
                        } else {
                            System.out.println("-> Received unexpected or duplicate: " + ack);
                        }
                    } catch (SocketTimeoutException e) {
                        System.out.println("-> [TIMEOUT] No response within 10 seconds! Retransmitting Frame " + (i + 1) + "...");
                    }
                }
            }

            byte[] end = "END".getBytes();
            socket.send(new DatagramPacket(end, end.length, ip, 9000));
            System.out.println("\nAll frames sent successfully!");
        }
    }
}
