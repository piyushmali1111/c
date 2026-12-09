import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.MessageDigest;

public class Receiver {
    public static void main(String[] args) throws Exception {
        try (ServerSocket server = new ServerSocket(5000)) {
            System.out.println("Waiting for media file (audio/video) on port 5000...");
            try (Socket socket = server.accept();
                 DataInputStream in = new DataInputStream(socket.getInputStream());
                 DataOutputStream out = new DataOutputStream(socket.getOutputStream())) {
                String rawName = in.readUTF();
                String fileName = new File(rawName).getName();
                long fileSize = in.readLong();

                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                try (FileOutputStream file = new FileOutputStream("received_" + fileName)) {
                    out.writeUTF("READY");
                    out.flush();

                    byte[] buffer = new byte[4096];
                    long remaining = fileSize;
                    while (remaining > 0) {
                        int n = in.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                        if (n == -1) {
                            throw new EOFException("Transfer interrupted");
                        }
                        file.write(buffer, 0, n);
                        digest.update(buffer, 0, n);
                        remaining -= n;
                    }
                }

                String checksum = toHex(digest.digest());
                System.out.println("Media received: received_" + fileName);
                System.out.println("SHA-256 Checksum: " + checksum);
                out.writeUTF("COMPLETED");
                out.flush();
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
