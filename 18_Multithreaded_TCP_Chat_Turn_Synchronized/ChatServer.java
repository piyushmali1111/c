import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class ChatServer {
    private static final int PORT = 5000;
    private static final int TOTAL_CLIENTS = 3;

    private static final Object LOCK = new Object();
    private static final Socket[] sockets = new Socket[TOTAL_CLIENTS];
    private static final PrintWriter[] writers = new PrintWriter[TOTAL_CLIENTS];
    private static final String[] roundMessages = new String[TOTAL_CLIENTS];
    private static int currentTurn = 1;
    private static int currentRound = 1;

    private static void sendToClient(int id, String message) {
        PrintWriter out = writers[id - 1];
        if (out != null) {
            out.println(message);
        }
    }

    private static void broadcastAll(String message) {
        for (int i = 1; i <= TOTAL_CLIENTS; i++) {
            sendToClient(i, message);
        }
    }

    private static void handleClient(int id, Socket socket, BufferedReader in) {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                String text = line.trim();
                if (text.isEmpty()) {
                    continue;
                }
                if (text.equalsIgnoreCase("exit")) {
                    System.out.println("Client " + id + " exited.");
                    break;
                }

                synchronized (LOCK) {
                    if (id != currentTurn) {
                        System.out.println("[TURN VIOLATION] Client " + id
                                + " tried to reply during Client " + currentTurn + "'s turn.");
                        sendToClient(id, "[Server Error]: Cannot reply! Client "
                                + currentTurn + " must reply first.");
                        continue;
                    }

                    roundMessages[id - 1] = text;
                    String msgLine = "[Round " + currentRound + "] Client " + id + ": " + text;
                    System.out.println(msgLine);
                    broadcastAll(msgLine);

                    if (id < TOTAL_CLIENTS) {
                        currentTurn++;
                        for (int i = 1; i <= TOTAL_CLIENTS; i++) {
                            if (i == currentTurn) {
                                sendToClient(i, "[Action]: It is your turn! Enter your message:");
                            } else {
                                sendToClient(i, "[Wait]: Waiting for Client " + currentTurn + "...");
                            }
                        }
                    } else {
                        StringBuilder summary = new StringBuilder();
                        summary.append("=== Round ").append(currentRound).append(" Complete ===");
                        for (int i = 0; i < TOTAL_CLIENTS; i++) {
                            summary.append("\nClient ").append(i + 1).append(": ").append(roundMessages[i]);
                        }
                        System.out.println(summary);
                        broadcastAll(summary.toString());

                        currentRound++;
                        currentTurn = 1;
                        System.out.println("Starting Round " + currentRound + ".");
                        sendToClient(1, "[Action]: It is your turn! Enter your message:");
                        for (int i = 2; i <= TOTAL_CLIENTS; i++) {
                            sendToClient(i, "[Wait]: Waiting for Client 1...");
                        }
                    }
                }
            }
        } catch (IOException e) {
            System.out.println("Client " + id + " disconnected.");
        } finally {
            synchronized (LOCK) {
                writers[id - 1] = null;
                sockets[id - 1] = null;
                broadcastAll("[Server]: Client " + id + " left the session. Closing chat.");
                for (int i = 0; i < TOTAL_CLIENTS; i++) {
                    if (sockets[i] != null) {
                        try {
                            sockets[i].close();
                        } catch (IOException ignored) {
                        }
                        sockets[i] = null;
                        writers[i] = null;
                    }
                }
            }
            try {
                socket.close();
            } catch (IOException ignored) {
            }
            System.out.println("Client " + id + " connection closed.");
        }
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        try (ServerSocket server = new ServerSocket()) {
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(PORT));
            System.out.println("Turn-Synchronized TCP Chat Server started on port " + PORT);
            System.out.println("Waiting for " + TOTAL_CLIENTS + " clients to connect...");

            BufferedReader[] readers = new BufferedReader[TOTAL_CLIENTS];
            for (int i = 0; i < TOTAL_CLIENTS; i++) {
                int clientId = i + 1;
                Socket socket = server.accept();
                sockets[i] = socket;
                readers[i] = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                writers[i] = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);

                System.out.println("Client " + clientId + " connected from " + socket.getInetAddress());
                sendToClient(clientId, "[Server]: You are connected as Client "
                        + clientId + ". (" + clientId + "/" + TOTAL_CLIENTS + " connected)");
            }

            System.out.println("All 3 clients connected. Starting Round 1.");
            synchronized (LOCK) {
                sendToClient(1, "[Action]: It is your turn! Enter your message:");
                sendToClient(2, "[Wait]: Please wait for Client 1 to reply...");
                sendToClient(3, "[Wait]: Please wait for Client 1 to reply...");
            }

            Thread[] threads = new Thread[TOTAL_CLIENTS];
            for (int i = 0; i < TOTAL_CLIENTS; i++) {
                final int id = i + 1;
                final Socket sock = sockets[i];
                final BufferedReader in = readers[i];
                threads[i] = new Thread(() -> handleClient(id, sock, in), "Client-" + id);
                threads[i].start();
            }

            for (Thread t : threads) {
                t.join();
            }
            System.out.println("All clients disconnected. Server shutting down.");
        }
    }
}
