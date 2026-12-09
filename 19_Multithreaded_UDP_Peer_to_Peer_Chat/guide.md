# Experiment 19: Multithreaded UDP Peer-to-Peer Chat Application

## Objective
Implement a serverless, full-duplex multithreaded UDP peer-to-peer chat application (`UDPChat.java`) using `DatagramSocket` and a background receiver thread, and inspect the UDP datagrams in Wireshark.

## Java Code
- [UDPChat.java](UDPChat.java) — Binds a local UDP port (e.g., `5001` or `5002`), starts a background receiver thread that prints incoming UTF-8 messages directly (`<name>: <msg>`), and sends outgoing messages from the main thread until `exit` is entered.

### Run in VS Code Terminal

#### Option A: Interactive Prompts
```powershell
javac UDPChat.java

# Terminal 1 (Peer 1):
java UDPChat
# Name: Alice | Your port: 5001 | Peer IP: (Enter for 127.0.0.1) | Peer port: 5002

# Terminal 2 (Peer 2):
java UDPChat
# Name: Bob   | Your port: 5002 | Peer IP: (Enter for 127.0.0.1) | Peer port: 5001
```

#### Option B: Command-Line Arguments
```powershell
# Syntax: java UDPChat <name> <myPort> <peerPort> [peerIP]
java UDPChat Alice 5001 5002
java UDPChat Bob 5002 5001
```

Type `exit` (case-insensitive) to close the socket and quit cleanly.

---

## Connections, Required Components & Setup

| Peer | Local Port | Target Peer IP : Port | Protocol | Interface |
| :--- | :---: | :--- | :--- | :--- |
| **Peer 1 (`UDPChat`)** | `5001` | `127.0.0.1:5002` | `UDP` (`DatagramSocket`) | Npcap Loopback / LAN |
| **Peer 2 (`UDPChat`)** | `5002` | `127.0.0.1:5001` | `UDP` (`DatagramSocket`) | Npcap Loopback / LAN |
| **Wireshark + Npcap** | — | Filter: `udp.port == 5001 \|\| udp.port == 5002` | — | Adapter for loopback traffic |

---

## Wireshark Analysis
- **Display Filter:** `udp.port == 5001 || udp.port == 5002`
- **Observed Traffic:** Direct bidirectional UDP datagrams between ports `5001` and `5002` carrying `"<name>: <msg>"` payloads with zero connection handshake overhead.

![Wireshark Capture - Multithreaded UDP Chat (Course PDF)](udp_chat_pdf_wireshark.png)

![Wireshark Capture - UDP Chat Datagram Payload](udp_chat_wireshark.png)

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Java/Wireshark Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Think of `UDPChat` as a **two-way walkie-talkie radio channel**:
- Unlike Experiment 18 (where a central `ChatServer` moderated a conference call), here **there is NO central server**. Alice and Bob run the exact same `UDPChat.java` program—each acts as an equal **peer**.
- Both peers run **two things at the exact same time (full-duplex)**:
  1. **One ear always listening (`"UDP-Receiver"` background `Thread`):** Continuously waits for incoming radio messages on `myPort` (e.g., `5001`) and prints them to the screen.
  2. **One mouth ready to talk (`main` thread):** Reads lines from your keyboard and beams each message as an independent UDP datagram directly to the peer's `peerIP:peerPort` (e.g., `127.0.0.1:5002`).

---

### 2. Beginner's Glossary (Every Term & Keyword Decoded)

| Term / Keyword | Plain-English Meaning |
| :--- | :--- |
| **Peer-to-Peer (P2P)** | Architecture where both participants are equals—no dedicated server is needed; each peer sends and receives directly. |
| **Full-Duplex** | Data can flow in **both directions simultaneously** (sending from `main` while receiving on `"UDP-Receiver"`). |
| **`DatagramSocket(myPort)`** | A UDP endpoint bound to your local port (`myPort`) that can both send and receive independent datagrams. |
| **`DatagramPacket`** | A self-contained message envelope holding `byte[]` data, length, target IP (`InetAddress`), and target port (`peerPort`). |
| **`volatile boolean running`** | `volatile` tells Java threads never to cache `running` privately in a CPU core—when `main` sets `running = false`, `"UDP-Receiver"` sees it immediately. |
| **`StandardCharsets.UTF_8`** | Explicit character encoding used both when turning `"Alice: hi"` into `byte[]` and turning received `byte[]` back into a `String`. |
| **`packet.getOffset()` & `getLength()`** | Exact slice boundaries inside the `2048`-byte receive `buffer` containing the real received message. |
| **Connectionless Protocol** | UDP sends packets without any `SYN`/`ACK` handshake; you can even start Peer 1 before Peer 2 exists! |

---

### 3. Java & Networking Crash Course for This Lab

1. **Can two threads safely share one `DatagramSocket` in Java?**
   - **Yes!** In Java, `UDPChat` binds **one** `DatagramSocket(myPort)` and shares it between `"UDP-Receiver"` (calling `socket.receive(packet)`) and `main` (calling `socket.send(packet)`). Sending and receiving UDP datagrams on separate threads works concurrently without needing a `synchronized` lock.

2. **Why is `running` marked `volatile`, AND why must `finally` call `socket.close()` *before* `receiver.join(1000)`?**
   - Inside `"UDP-Receiver"`, `socket.receive(packet)` is a **blocking call**—it sleeps waiting for a packet and does **not** check the `while (running && !socket.isClosed())` condition until `receive()` finishes!
   - When the user types `exit` in `main`, the `finally` block runs in this exact order:
     1. `running = false;` (visible immediately across threads because of `volatile`).
     2. `socket.close();` (forces the blocked `socket.receive(packet)` to wake up immediately by throwing an `IOException`).
     3. Inside `catch (IOException e)`, the check `if (running && !socket.isClosed())` is `false`, so it skips printing `"Receive error: ..."` and breaks cleanly out of the loop!
     4. `receiver.join(1000);` waits briefly for the `"UDP-Receiver"` thread to finish before the program exits.

3. **Why does `UDPChat` accept both interactive prompts and CLI arguments (`args.length >= 3`)?**
   - Passing `java UDPChat Alice 5001 5002` lets you launch peers in one line without typing 4 prompts every time, while `java UDPChat` with no arguments falls back to `Scanner` prompts (defaulting `peerIP` to `"127.0.0.1"` and empty name to `"Peer"`).

4. **Why does `new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8)` matter?**
   - `buffer` is allocated once as `new byte[2048]`. If Bob sends `"Bob: Hi"` (`7` bytes), `packet.getLength()` is `7`, so we only decode those `7` bytes instead of printing `2041` trailing garbage/null characters.

---

### 4. Step-by-Step Code Walkthrough (`UDPChat.java`)

1. **Configuration (Lines 18–43):**
   - If `args.length >= 3`, reads `name`, `myPort`, `peerPort`, and optional `peerIP` (default `"127.0.0.1"`). Otherwise prompts interactively via `Scanner`.
2. **Socket Setup (Lines 45–46):**
   - Resolves `InetAddress peerAddr = InetAddress.getByName(peerIP)` and binds `new DatagramSocket(myPort)`.
3. **Receiver Thread Startup (Lines 48–66):**
   - Launches `"UDP-Receiver"`, allocates `byte[2048]`, loops on `socket.receive(packet)`, decodes UTF-8 bytes using `getOffset()`/`getLength()`, and prints `msg`.
4. **Sender Loop on `main` (Lines 71–83):**
   - Prints `"Peer '<name>' listening on port <myPort>, sending to <peerIP>:<peerPort>. Type 'exit' to quit."`.
   - Reads each typed line: exits on `"exit"`, skips blank lines, formats `name + ": " + msg`, converts to UTF-8 bytes, and calls `socket.send(new DatagramPacket(data, data.length, peerAddr, peerPort))`.
5. **Clean Shutdown (Lines 84–88):**
   - `finally` sets `running = false`, closes `socket` (waking `receive()`), and calls `receiver.join(1000)`.

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Modification Recipes
1. **Show the sender's IP and port alongside every received message:**
   - Inside `"UDP-Receiver"` after `socket.receive(packet)`, print `"[" + packet.getAddress().getHostAddress() + ":" + packet.getPort() + "] " + msg`.
2. **Send a `"<name> joined"` / `"<name> left"` notice automatically:**
   - Extract a helper `sendText(socket, peerAddr, peerPort, text)` and call it once right after `receiver.start()` (`name + " joined the chat"`) and once right before `finally` (`name + " left the chat"`).
3. **Support LAN Broadcast (`255.255.255.255`) so everyone on the subnet hears you:**
   - Call `socket.setBroadcast(true);` right after creating `DatagramSocket`, and pass `255.255.255.255` (or your subnet broadcast IP) as `peerIP`, with all peers listening on the same port.
4. **Increase maximum message buffer size (e.g., `2048` -> `4096` bytes):**
   - Change `byte[] buffer = new byte[4096];` in the `"UDP-Receiver"` thread, and optionally check `if (data.length > 4096)` before `socket.send(packet)`.

#### Viva Q&A
1. **Q: Why can you start `UDPChat` Peer 1 before Peer 2 is even running, whereas `ChatClient` in Exp 18 crashes if `ChatServer` isn't running?**
   **A:** UDP is connectionless—creating a `DatagramSocket` only reserves a local port (`myPort`) and doesn't perform a TCP handshake. If Peer 2 isn't listening yet, sent datagrams are simply dropped by the OS with no connection refusal crash on `send()`.
2. **Q: What happens if you accidentally give both Peer 1 and Peer 2 the same `myPort` (`5001`) on the same machine?**
   **A:** The second instance throws `BindException: Address already in use`, because two sockets on the same IP cannot bind the same UDP port simultaneously.
3. **Q: Why is `running` declared `volatile` in `UDPChat.java`?**
   **A:** Without `volatile`, the `"UDP-Receiver"` thread could cache `running == true` in a CPU register and ignore `running = false` written by the `main` thread.
4. **Q: Why does `UDPChat` close `socket` inside `finally` before calling `receiver.join(1000)`?**
   **A:** Because `socket.receive(packet)` blocks indefinitely until data arrives or the socket closes. Closing `socket` unblocks `receive()`, allowing `"UDP-Receiver"` to exit cleanly.
5. **Q: Why is `UDPChat` called "full-duplex" and "multithreaded"?**
   **A:** It uses two threads (`main` for sending and `"UDP-Receiver"` for receiving), so both peers can send and receive messages simultaneously without waiting for turns.
6. **Q: In Wireshark (`udp.port == 5001 || udp.port == 5002`), what is inside the UDP payload?**
   **A:** The exact UTF-8 bytes of `"<name>: <msg>"` (for example, `"Alice: Hello"`), wrapped directly inside an 8-byte UDP header (Src Port, Dst Port, Length, Checksum).
7. **Q: What is the key difference between Experiment 18 (TCP Chat) and Experiment 19 (UDP Chat)?**
   **A:** Exp 18 is **client-server**, **connection-oriented** (TCP), and **turn-synchronized** (`Client 1 -> 2 -> 3` via `ChatServer` + `synchronized (LOCK)`). Exp 19 is **peer-to-peer** (serverless), **connectionless** (UDP), and **free-flowing full-duplex**.
