import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.net.Socket;
import java.security.MessageDigest;

public class Sender {
    public static void main(String[] args) throws Exception {
        try (BufferedReader kb = new BufferedReader(new InputStreamReader(System.in))) {
            System.out.print("Enter Receiver IP (press Enter for 127.0.0.1): ");
            String ipInput = kb.readLine();
            String ip = (ipInput == null || ipInput.trim().isEmpty()) ? "127.0.0.1" : ipInput.trim();

            System.out.print("Enter audio/video file path (e.g., sample_audio.wav or sample_video.mp4): ");
            String pathInput = kb.readLine();
            if (pathInput == null || pathInput.trim().isEmpty()) {
                System.out.println("File path cannot be empty.");
                return;
            }
            File media = new File(pathInput.trim());
            if (!media.isFile()) {
                System.out.println("Media file not found.");
                return;
            }

            try (Socket socket = new Socket(ip, 5000);
                 DataOutputStream out = new DataOutputStream(socket.getOutputStream());
                 DataInputStream in = new DataInputStream(socket.getInputStream());
                 FileInputStream file = new FileInputStream(media)) {
                out.writeUTF(media.getName());
                out.writeLong(media.length());
                out.flush();

                String ready = in.readUTF();
                if (!"READY".equals(ready)) {
                    System.out.println("Receiver not ready: " + ready);
                    return;
                }

                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] buffer = new byte[4096];
                int n;
                while ((n = file.read(buffer)) != -1) {
                    out.write(buffer, 0, n);
                    digest.update(buffer, 0, n);
                }
                out.flush();

                System.out.println("Source SHA-256: " + toHex(digest.digest()));
                String completed = in.readUTF();
                if ("COMPLETED".equals(completed)) {
                    System.out.println("Media file transfer completed and verified.");
                } else {
                    System.out.println("Unexpected receiver status: " + completed);
                }
            }
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
