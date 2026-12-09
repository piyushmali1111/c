import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.net.Socket;

public class FileSender {
    public static void main(String[] args) throws Exception {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(System.in))) {
            System.out.print("Enter Server IP (press Enter for 127.0.0.1): ");
            String ipInput = br.readLine();
            String ip = (ipInput == null || ipInput.trim().isEmpty()) ? "127.0.0.1" : ipInput.trim();

            System.out.print("Enter file path: ");
            String pathInput = br.readLine();
            if (pathInput == null || pathInput.trim().isEmpty()) {
                System.out.println("File path cannot be empty!");
                return;
            }
            File file = new File(pathInput.trim());
            if (!file.isFile()) {
                System.out.println("File not found!");
                return;
            }

            try (Socket s = new Socket(ip, 5000);
                 DataOutputStream out = new DataOutputStream(s.getOutputStream());
                 DataInputStream in = new DataInputStream(s.getInputStream());
                 FileInputStream fis = new FileInputStream(file)) {
                String name = file.getName();
                String type = name.toLowerCase().endsWith(".txt") ? "text" : "binary";
                out.writeUTF(type);
                out.writeUTF(name);
                out.writeLong(file.length());
                out.flush();

                String ack = in.readUTF();
                if (!"OK".equals(ack)) {
                    System.out.println("Receiver did not accept transfer: " + ack);
                    return;
                }

                byte[] buffer = new byte[4096];
                int n;
                while ((n = fis.read(buffer)) != -1) {
                    out.write(buffer, 0, n);
                }
                out.flush();

                String reply = in.readUTF();
                System.out.println("Receiver: " + reply);
            }
        }
    }
}
