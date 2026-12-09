import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class UDPChat {
    private static volatile boolean running = true;

    public static void main(String[] args) throws IOException, InterruptedException {
        try (Scanner sc = new Scanner(System.in, StandardCharsets.UTF_8)) {
            String name;
            int myPort;
            int peerPort;
            String peerIP = "127.0.0.1";

            if (args.length >= 3) {
                name = args[0].trim().isEmpty() ? "Peer" : args[0].trim();
                myPort = Integer.parseInt(args[1]);
                peerPort = Integer.parseInt(args[2]);
                if (args.length >= 4 && !args[3].trim().isEmpty()) {
                    peerIP = args[3].trim();
                }
            } else {
                System.out.print("Enter your name: ");
                name = sc.hasNextLine() ? sc.nextLine().trim() : "";
                if (name.isEmpty()) {
                    name = "Peer";
                }

                System.out.print("Enter your port (e.g. 5001): ");
                myPort = Integer.parseInt(sc.nextLine().trim());

                System.out.print("Enter peer IP (press Enter for 127.0.0.1): ");
                String ipInput = sc.hasNextLine() ? sc.nextLine().trim() : "";
                if (!ipInput.isEmpty()) {
                    peerIP = ipInput;
                }

                System.out.print("Enter peer port (e.g. 5002): ");
                peerPort = Integer.parseInt(sc.nextLine().trim());
            }

            InetAddress peerAddr = InetAddress.getByName(peerIP);
            DatagramSocket socket = new DatagramSocket(myPort);

            Thread receiver = new Thread(() -> {
                byte[] buffer = new byte[2048];
                while (running && !socket.isClosed()) {
                    try {
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                        socket.receive(packet);
                        String msg = new String(
                                packet.getData(), packet.getOffset(),
                                packet.getLength(), StandardCharsets.UTF_8);
                        System.out.println(msg);
                    } catch (IOException e) {
                        if (running && !socket.isClosed()) {
                            System.out.println("Receive error: " + e.getMessage());
                        }
                        break;
                    }
                }
            }, "UDP-Receiver");
            receiver.start();

            System.out.println("Peer '" + name + "' listening on port " + myPort
                    + ", sending to " + peerIP + ":" + peerPort + ". Type 'exit' to quit.");

            try {
                while (sc.hasNextLine()) {
                    String msg = sc.nextLine();
                    if (msg.trim().equalsIgnoreCase("exit")) {
                        break;
                    }
                    if (!msg.trim().isEmpty()) {
                        String formatted = name + ": " + msg;
                        byte[] data = formatted.getBytes(StandardCharsets.UTF_8);
                        DatagramPacket packet = new DatagramPacket(data, data.length, peerAddr, peerPort);
                        socket.send(packet);
                    }
                }
            } finally {
                running = false;
                socket.close();
                receiver.join(1000);
            }
        }
    }
}
