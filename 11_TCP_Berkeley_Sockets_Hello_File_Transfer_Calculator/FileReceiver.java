import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileOutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class FileReceiver {
    public static void main(String[] args) throws Exception {
        try (ServerSocket ss = new ServerSocket(5000)) {
            System.out.println("FileReceiver listening on port 5000...");
            try (Socket s = ss.accept();
                 DataInputStream in = new DataInputStream(s.getInputStream());
                 DataOutputStream out = new DataOutputStream(s.getOutputStream())) {
                String type = in.readUTF();
                String rawName = in.readUTF();
                String safeName = new File(rawName).getName();
                long size = in.readLong();

                out.writeUTF("OK");
                out.flush();

                long received = 0;
                try (FileOutputStream fos = new FileOutputStream("received_" + safeName)) {
                    byte[] buffer = new byte[4096];
                    long remaining = size;
                    while (remaining > 0) {
                        int n = in.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                        if (n == -1) {
                            throw new EOFException("Transfer interrupted before completion.");
                        }
                        fos.write(buffer, 0, n);
                        remaining -= n;
                        received += n;
                    }
                }

                String status = "File transfer complete! Received " + received + " bytes.";
                out.writeUTF(status);
                out.flush();
                System.out.println("Saved (" + type + "): received_" + safeName + " (" + received + " bytes)");
            }
        }
    }
}
