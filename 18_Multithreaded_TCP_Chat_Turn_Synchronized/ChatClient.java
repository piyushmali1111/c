import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class ChatClient {
    private static final int PORT = 5000;

    public static void main(String[] args) throws IOException {
        try (Scanner sc = new Scanner(System.in, StandardCharsets.UTF_8)) {
            System.out.print("Enter server IP (press Enter for 127.0.0.1): ");
            String ip = sc.hasNextLine() ? sc.nextLine().trim() : "";
            if (ip.isEmpty()) {
                ip = "127.0.0.1";
            }

            Thread receiver = null;
            try (Socket socket = new Socket(ip, PORT);
                 BufferedReader in = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {

                receiver = new Thread(() -> {
                    try {
                        String msg;
                        while ((msg = in.readLine()) != null) {
                            System.out.println(msg);
                        }
                    } catch (IOException e) {
                        if (!socket.isClosed()) {
                            System.out.println("Disconnected from server.");
                        }
                    }
                }, "Server-Receiver");
                receiver.start();

                while (sc.hasNextLine()) {
                    String msg = sc.nextLine();
                    out.println(msg);
                    if (msg.trim().equalsIgnoreCase("exit")) {
                        break;
                    }
                }
            } finally {
                if (receiver != null) {
                    try {
                        receiver.join(1000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }
    }
}
