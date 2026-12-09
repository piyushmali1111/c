import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class TrigServer {
    public static void main(String[] args) throws Exception {
        try (ServerSocket ss = new ServerSocket(5000)) {
            System.out.println("TrigServer listening on port 5000...");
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
                    out.println(evaluateTrig(trimmed));
                }
            }
        }
    }

    private static String evaluateTrig(String input) {
        String[] p = input.split("\\s+");
        if (p.length != 3) {
            return "Invalid format. Use: <func> <value> <deg|rad>";
        }
        String fn = p[0].toLowerCase();
        String unit = p[2].toLowerCase();
        if (!unit.equals("deg") && !unit.equals("rad")) {
            return "Invalid unit. Use 'deg' or 'rad'.";
        }
        double val;
        try {
            val = Double.parseDouble(p[1]);
        } catch (NumberFormatException e) {
            return "Invalid number. Please enter a valid numeric value.";
        }

        double rad = unit.equals("deg") ? Math.toRadians(val) : val;
        double result;
        switch (fn) {
            case "sin":
                result = Math.sin(rad);
                break;
            case "cos":
                result = Math.cos(rad);
                break;
            case "tan":
                if (Math.abs(Math.cos(rad)) < 1e-10) {
                    return "Undefined (tan at odd multiple of 90 deg)";
                }
                result = Math.tan(rad);
                break;
            case "asin":
                if (val < -1.0 || val > 1.0) {
                    return "Domain error: asin input must be in [-1, 1].";
                }
                result = unit.equals("deg") ? Math.toDegrees(Math.asin(val)) : Math.asin(val);
                break;
            case "acos":
                if (val < -1.0 || val > 1.0) {
                    return "Domain error: acos input must be in [-1, 1].";
                }
                result = unit.equals("deg") ? Math.toDegrees(Math.acos(val)) : Math.acos(val);
                break;
            case "atan":
                result = unit.equals("deg") ? Math.toDegrees(Math.atan(val)) : Math.atan(val);
                break;
            default:
                return "Invalid function. Supported: sin, cos, tan, asin, acos, atan";
        }
        return "Result = " + result;
    }
}
