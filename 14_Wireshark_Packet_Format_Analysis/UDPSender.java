import java.net.*;

public class UDPSender {
    public static void main(String[] args) throws Exception {
        try (DatagramSocket socket = new DatagramSocket()) {
            byte[] data = "Hello from UDP Client".getBytes();
            DatagramPacket packet = new DatagramPacket(
                data, data.length, InetAddress.getByName("localhost"), 5001);
            socket.send(packet);
            System.out.println("UDP message sent");
        }
    }
}
