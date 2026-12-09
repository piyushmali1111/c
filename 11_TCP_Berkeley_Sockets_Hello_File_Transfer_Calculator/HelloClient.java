import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class HelloClient {
    public static void main(String[] args) throws Exception {
        try (BufferedReader keyboard = new BufferedReader(new InputStreamReader(System.in))) {
            System.out.print("Enter Server IP (press Enter for 127.0.0.1): ");
            String ipInput = keyboard.readLine();
            String ip = (ipInput == null || ipInput.trim().isEmpty()) ? "127.0.0.1" : ipInput.trim();

            try (Socket s = new Socket(ip, 5000);
                 BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                 PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
                System.out.println("Connected to HelloServer at " + ip + ":5000");
                while (true) {
                    System.out.print("Client: Enter question or greeting (or exit): ");
                    String query = keyboard.readLine();
                    if (query == null || query.trim().equalsIgnoreCase("exit")) {
                        out.println("exit");
                        System.out.println("Closing connection.");
                        break;
                    }
                    out.println(query);
                    String response = in.readLine();
                    if (response == null) {
                        System.out.println("Server disconnected.");
                        break;
                    }
                    System.out.println("Server: " + response);
                }
            }
        }
    }
}
