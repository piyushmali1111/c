import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ArithClient {
    public static void main(String[] args) throws Exception {
        try (BufferedReader kb = new BufferedReader(new InputStreamReader(System.in))) {
            System.out.print("Enter Server IP (press Enter for 127.0.0.1): ");
            String ipInput = kb.readLine();
            String ip = (ipInput == null || ipInput.trim().isEmpty()) ? "127.0.0.1" : ipInput.trim();

            try (Socket s = new Socket(ip, 5000);
                 BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                 PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
                System.out.println("Connected to ArithServer at " + ip + ":5000");
                while (true) {
                    System.out.print("Enter expression (<num1> <op> <num2>, ops: + - * / % ^) or exit: ");
                    String line = kb.readLine();
                    if (line == null || line.trim().equalsIgnoreCase("exit")) {
                        out.println("exit");
                        System.out.println("Closing connection.");
                        break;
                    }
                    if (line.trim().isEmpty()) {
                        System.out.println("Please enter an expression or 'exit'.");
                        continue;
                    }
                    out.println(line.trim());
                    String response = in.readLine();
                    if (response == null) {
                        System.out.println("Server disconnected.");
                        break;
                    }
                    System.out.println(response);
                }
            }
        }
    }
}
