import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class HelloServer {
    public static void main(String[] args) throws Exception {
        try (ServerSocket ss = new ServerSocket(5000)) {
            System.out.println("HelloServer listening on port 5000...");
            try (Socket s = ss.accept();
                 BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                 PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
                System.out.println("Client connected: " + s.getInetAddress().getHostAddress());
                String query;
                while ((query = in.readLine()) != null) {
                    String q = query.trim();
                    if (q.equalsIgnoreCase("exit")) {
                        System.out.println("Client exited.");
                        break;
                    }
                    System.out.println("Client asked: " + q);
                    out.println(buildResponse(q));
                }
            }
        }
    }

    private static String buildResponse(String q) {
        String lower = q.toLowerCase();
        if (lower.equals("what is dns?")) {
            return "DNS (Domain Name System) translates domain names like example.com into IP addresses.";
        }
        if (lower.equals("what is tcp?")) {
            return "TCP (Transmission Control Protocol) is a reliable, connection-oriented transport protocol.";
        }
        if (lower.equals("what is udp?")) {
            return "UDP (User Datagram Protocol) is a fast, connectionless transport protocol without guaranteed delivery.";
        }
        if (lower.equals("who are you?")) {
            return "I am the TCP P2P Question-and-Answer Server on port 5000.";
        }
        if (lower.startsWith("calculate ")) {
            return evaluateExpression(q);
        }
        if (lower.contains("hello") || lower.matches(".*\\bhi\\b.*")) {
            return "Hello! Ask me about DNS, TCP, UDP, or 'Calculate <a> <op> <b>'.";
        }
        return "Server received: " + q;
    }

    private static String evaluateExpression(String q) {
        String[] parts = q.split("\\s+");
        if (parts.length != 4) {
            return "Usage: Calculate <a> <op> <b> (operators: + - * /)";
        }
        try {
            double a = Double.parseDouble(parts[1]);
            String op = parts[2];
            double b = Double.parseDouble(parts[3]);
            switch (op) {
                case "+": return "Result = " + (a + b);
                case "-": return "Result = " + (a - b);
                case "*": return "Result = " + (a * b);
                case "/":
                    if (b == 0) {
                        return "Error: Cannot divide by zero.";
                    }
                    return "Result = " + (a / b);
                default:
                    return "Unsupported operator. Use +, -, *, or /.";
            }
        } catch (NumberFormatException e) {
            return "Invalid numbers. Usage: Calculate <a> <op> <b>";
        }
    }
}
