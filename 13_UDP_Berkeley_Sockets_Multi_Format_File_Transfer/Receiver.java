import java.io.*;
import java.net.*;

public class Receiver {
    private static final int PORT = 5000;
    private static final int CHUNK_SIZE = 1024;

    public static void main(String[] args) throws Exception {
        try (DatagramSocket socket = new DatagramSocket(PORT)) {
            byte[] buffer = new byte[4096];
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
            int lastCompletedSeq = 0;

            System.out.println("Receiver ready on port " + PORT);
            System.out.println("Waiting for incoming file...");

            while (true) {
                FileOutputStream fileOut = null;
                int expectedSeq = 1;
                String outFileName = "";

                try {
                    while (true) {
                        packet.setLength(buffer.length);
                        socket.receive(packet);

                        String fileName;
                        int seq;
                        boolean isLast;
                        byte[] content;

                        try (DataInputStream in = new DataInputStream(
                                new ByteArrayInputStream(packet.getData(), packet.getOffset(), packet.getLength()))) {
                            fileName = in.readUTF();
                            seq = in.readInt();
                            isLast = in.readBoolean();
                            int len = in.readInt();
                            if (len < 0 || len > CHUNK_SIZE) {
                                continue;
                            }
                            content = new byte[len];
                            in.readFully(content);
                        }

                        if (seq == expectedSeq) {
                            if (seq == 1) {
                                String safeName = new File(fileName).getName();
                                outFileName = "received_" + safeName;
                                fileOut = new FileOutputStream(outFileName);
                                System.out.println("\nReceiving: " + safeName + " -> Saving as: " + outFileName);
                            }

                            if (content.length > 0 && fileOut != null) {
                                fileOut.write(content);
                            }
                            System.out.println("Received packet " + seq + " (" + content.length + " bytes)");
                            sendAck(socket, packet.getAddress(), packet.getPort(), seq);
                            expectedSeq++;

                            if (isLast) {
                                if (fileOut != null) {
                                    fileOut.close();
                                    fileOut = null;
                                }
                                lastCompletedSeq = seq;
                                System.out.println("File transfer completed: " + outFileName);
                                System.out.println("\nWaiting for next file...");
                                break;
                            }
                        } else if (seq < expectedSeq || (expectedSeq == 1 && isLast && seq == lastCompletedSeq)) {
                            sendAck(socket, packet.getAddress(), packet.getPort(), seq);
                        }
                    }
                } finally {
                    if (fileOut != null) {
                        fileOut.close();
                    }
                }
            }
        }
    }

    private static void sendAck(DatagramSocket socket, InetAddress address, int port, int seq) throws IOException {
        ByteArrayOutputStream ackBytes = new ByteArrayOutputStream(4);
        try (DataOutputStream ackOut = new DataOutputStream(ackBytes)) {
            ackOut.writeInt(seq);
        }
        byte[] ackData = ackBytes.toByteArray();
        socket.send(new DatagramPacket(ackData, ackData.length, address, port));
    }
}
