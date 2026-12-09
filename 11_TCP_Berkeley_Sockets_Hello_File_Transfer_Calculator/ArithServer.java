import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class ArithServer {
    public static void main(String[] args) throws Exception {
        try (ServerSocket ss = new ServerSocket(5000)) {
            System.out.println("ArithServer listening on port 5000...");
            try (Socket s = ss.accept();
                 BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                 PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {
                System.out.println("Client connected.");
                String msg;
                while ((msg = in.readLine()) != null) {
                    String trimmed = msg.trim();
                    if (trimmed.equalsIgnoreCase("exit")) {
                        System.out.println("Client disconnected.");
                        break;
                    }
                    out.println(compute(trimmed));
                }
            }
        }
    }

    private static String compute(String input) {
        String[] p = input.split("\\s+");
        if (p.length != 3) {
            return "Invalid format. Use: <num1> <op> <num2> (operators: + - * / % ^)";
        }
        try {
            double a = Double.parseDouble(p[0]);
            String op = p[1];
            double b = Double.parseDouble(p[2]);
            double result;
            switch (op) {
                case "+":
                    result = a + b;
                    break;
                case "-":
                    result = a - b;
                    break;
                case "*":
                    result = a * b;
                    break;
                case "/":
                    if (b == 0) {
                        return "Error: Cannot divide by zero.";
                    }
                    result = a / b;
                    break;
                case "%":
                    if (b == 0) {
                        return "Error: Cannot modulo by zero.";
                    }
                    result = a % b;
                    break;
                case "^":
                    result = Math.pow(a, b);
                    break;
                default:
                    return "Invalid operator. Supported: + - * / % ^";
            }
            return "Result = " + result;
        } catch (NumberFormatException e) {
            return "Invalid number. Please enter valid numeric operands.";
        }
    }
}
