# Experiment 13: UDP Berkeley Sockets — Multi-Format File Transfer

## Objective
Transfer multiple file formats (Script `.py`, Text `.txt`, Audio `.wav`, Video `.mp4`) reliably over connectionless UDP sockets in Java on port `5000` using Stop-and-Wait ACKs and packet sequence numbers, and observe the datagrams in Wireshark.

## Java Code
- [Receiver.java](Receiver.java) — Listens on UDP port `5000` in a continuous loop (`Waiting for next file...`). Opens `received_<filename>` on packet `1`, writes chunks in order (`seq == expectedSeq`), resends ACKs for duplicate packets, closes the file on `isLast`, and resets `expectedSeq = 1` for the next file.
- [Sender.java](Sender.java) — Reads a file in `1024`-byte chunks (`seq` starting at `1`, handles `0`-byte files too). Every packet carries `[filename, seq, isLast, len, data]` and waits up to `10` retries (`2000 ms` timeout) for a matching ACK. Accepts CLI arguments (`java Sender <ip> <file>`) or interactive prompts.
- Sample file: [sample_script.py](sample_script.py)

### Run in VS Code Terminal
```powershell
javac Receiver.java Sender.java

# Terminal 1 (Receiver):
java Receiver

# Terminal 2 (Sender — interactive):
java Sender
# Receiver IP (Enter for 127.0.0.1): 127.0.0.1
# File path: sample_script.py

# Or pass IP and file directly as arguments:
java Sender 127.0.0.1 sample_script.py
```

---

## Connections, Required Components & Setup

| Component / Node | Role | Protocol | Address : Port | Interface |
| :--- | :--- | :--- | :--- | :--- |
| **JDK 8+** | Compiles & runs `Receiver` / `Sender` | — | — | VS Code Terminal |
| `Receiver` | `DatagramSocket(5000)` loop | `UDP` | `0.0.0.0:5000` | Npcap Loopback / LAN |
| `Sender` | `DatagramSocket()` with `2s` timeout | `UDP` | Ephemeral $\rightarrow$ `5000` | Npcap Loopback / LAN |
| **Wireshark + Npcap** | Captures UDP datagrams & ACKs | — | Filter: `udp.port == 5000` | Loopback / Wi-Fi / Ethernet |

---

## Wireshark Analysis
- **Display Filter:** `udp.port == 5000` (or `udp.port == 5001` in reference capture)
- **Observation:** Connectionless `UDP` datagrams transmit immediately without a handshake, carrying `1024`-byte data chunks with sequence headers and returning `4`-byte ACK datagrams.

![Wireshark Capture - UDP Multi-Format File Transfer](udp_file_wireshark.png)

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Java Socket Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)

Think of **TCP** (Experiments 11 & 12) as a **phone call**: you dial, wait for the other person to answer, and speak in a continuous stream. By contrast, **UDP (User Datagram Protocol)** is like **sending numbered postcards through the mail**:
- You do **not** call ahead to establish a connection (`no 3-way handshake`, `no accept()`).
- Each postcard (`DatagramPacket`) must carry the **destination address (`IP + Port`)** and fit within one self-contained packet.
- Because the postal service (IP/UDP) can **drop, delay, or reorder** postcards without telling you, our Java code implements **Stop-and-Wait ARQ** on top of UDP: `Sender` puts a sequence number (`seq = 1, 2, 3...`) on each postcard, sends it, and **waits for a `"got it!"` ACK postcard** before sending the next one.

**Berkeley Sockets API mapped to Java (UDP):**

| Berkeley Sockets Step (C) | Purpose in UDP | Java Equivalent in Exp 13 |
| :--- | :--- | :--- |
| `socket(AF_INET, SOCK_DGRAM)` + `bind()` | Open UDP socket bound to port `5000` | `new DatagramSocket(5000)` (`Receiver`) |
| `socket(AF_INET, SOCK_DGRAM)` | Open UDP socket on an ephemeral port | `new DatagramSocket()` (`Sender`) |
| `sendto()` | Send one self-addressed datagram packet | `socket.send(datagramPacket)` |
| `recvfrom()` | Wait for one incoming datagram packet | `socket.receive(datagramPacket)` |
| `setsockopt(SO_RCVTIMEO)` | Set max wait time before retrying | `socket.setSoTimeout(2000)` |
| `close()` | Release the UDP socket | Auto-closed by `try-with-resources` |

**TCP Byte-Stream vs. UDP Independent Datagrams:**
- **TCP:** Continuous ordered byte stream; OS handles ACKs, retries, and ordering.
- **UDP:** Independent packet messages (`DatagramPacket`); zero connection overhead, low latency, and **100% of reliability (sequence numbers, ACKs, timeouts, retries) must be written by your application** if you want lossless file transfer.

---

### 2. Beginner's Glossary (Every Term & Keyword Decoded)

- **Port (`5000`) & Ephemeral Port:** `Receiver` binds to `5000`. `Sender` creates `new DatagramSocket()` with no argument, so the OS picks a free **ephemeral port** (e.g., `55123`). When `Receiver` calls `packet.getAddress()` and `packet.getPort()`, it learns `Sender`'s IP and ephemeral port so it knows where to send the 4-byte ACK back!
- **`127.0.0.1` (Loopback) vs. `0.0.0.0`:** Pressing Enter uses `127.0.0.1` (same PC). `new DatagramSocket(5000)` listens on `0.0.0.0:5000` (all interfaces).
- **3-Way Handshake (`SYN`, `SYN-ACK`, `ACK`), `PSH/ACK`, `FIN`:** **None of these exist in UDP!** In Wireshark with `udp.port == 5000`, packet #1 is immediately `Sender`'s first data datagram—there is no connection setup or teardown.
- **Application-Level Handshake vs. Self-Contained Packets:** Unlike Exp 11/12 (which send metadata first and wait for `"OK"`/`"READY"`), Exp 13 packs the metadata (`fileName`, `seq`, `isLast`, `len`) inside **every** data datagram so `Receiver` doesn't need prior session state.
- **Chunking / Framing (`1024` bytes):** `Sender` splits files into `CHUNK_SIZE = 1024`-byte payloads (small enough to safely stay well below Ethernet's ~1500-byte MTU and avoid IP fragmentation).
- **Stop-and-Wait ARQ (Automatic Repeat Request):** A reliability protocol where the sender transmits **1 packet** (`seq`), starts a timer (`2000 ms`), and waits for `ACK seq` before advancing to `seq + 1`. If the timer expires (`SocketTimeoutException`), it retransmits the same packet (up to `MAX_RETRIES = 10`).
- **`DatagramSocket`:** The Java UDP mailbox/socket used to send and receive datagrams (`send()`, `receive()`).
- **`DatagramPacket`:** The envelope holding a `byte[]` payload, its length, and (for outgoing packets or received packets) the peer's `InetAddress` and `port`.
- **`InetAddress`:** Java's representation of an IP address, created from a string like `"127.0.0.1"` via `InetAddress.getByName(ipStr)`.
- **`SocketTimeoutException`:** Thrown by `socket.receive(ackPacket)` when `TIMEOUT_MS` (`2000` ms) passes with no matching ACK arriving—our cue to retransmit!
- **`ByteArrayOutputStream` / `ByteArrayInputStream`:** In-memory byte buffers dressed up as streams. Because UDP sends a single `byte[]` per datagram, we serialize fields into a `ByteArrayOutputStream` to build a packet, and wrap the received `byte[]` in a `ByteArrayInputStream` to parse fields back out.
- **`DataInputStream` / `DataOutputStream`:** Binary primitive encoders/decoders wrapped around those byte-array streams (`writeUTF`, `writeInt`, `writeBoolean`, `readFully`) so `seq`, `isLast`, `len`, and `fileName` pack tightly in big-endian binary order.
- **Serialization vs. Raw Binary (`byte[]`):** Every UDP packet mixes serialized header fields (`writeUTF`, `writeInt`, `writeBoolean`) with raw binary file bytes (`out.write(buffer, 0, count)`).
- **EOF (`input.read(buffer)` returns `-1`):** Signals end of the local file being read on `Sender`. (Unlike Exp 12, Exp 13 uses `isLast` boolean inside the packet instead of a file-size header or TCP EOF, and does **not** compute SHA-256.)

---

### 3. Java Syntax & Networking API Crash Course for This Lab

1. **`Sender.java` CLI Args + `Scanner(System.in)`**
   `if (args.length >= 2)` lets you run `java Sender 127.0.0.1 sample_script.py` in one line; otherwise it uses `Scanner` to prompt interactively.
2. **`InetAddress.getByName(ipStr)`**
   Resolves an IP string (or hostname) into an `InetAddress` object required by `new DatagramPacket(data, len, ip, PORT)`.
3. **`socket.setSoTimeout(TIMEOUT_MS)` (`2000` ms)**
   Configures `socket.receive(ackPacket)` on `Sender` to block for at most `2000` milliseconds before throwing `SocketTimeoutException`. (`Receiver` does *not* set a timeout because it waits indefinitely for the next incoming file.)
4. **Building a Packet with `ByteArrayOutputStream` + `DataOutputStream`**
   ```java
   ByteArrayOutputStream packetBytes = new ByteArrayOutputStream();
   try (DataOutputStream out = new DataOutputStream(packetBytes)) {
       out.writeUTF(fileName);
       out.writeInt(seq);
       out.writeBoolean(isLast);
       out.writeInt(count);
       if (count > 0) out.write(buffer, 0, count);
   }
   byte[] packetData = packetBytes.toByteArray();
   ```
   `toByteArray()` extracts the exact assembled byte array for `DatagramPacket`.
5. **Why `packet.setLength(buffer.length)` is REQUIRED before every `socket.receive(packet)`!**
   In Java, `socket.receive(packet)` **mutates** `packet.length` down to the size of the datagram it just received (say, `300` bytes). If you reuse `packet` in a loop without calling `packet.setLength(buffer.length)` first, the next `1050`-byte datagram would be **silently truncated** to `300` bytes! Both `Sender.java` (`ackPacket.setLength(ackBuffer.length)`) and `Receiver.java` (`packet.setLength(buffer.length)`) do this properly.
6. **`new ByteArrayInputStream(packet.getData(), packet.getOffset(), packet.getLength())`**
   Reads *only* the valid received slice of `buffer` (from `offset` for `getLength()` bytes), ignoring leftover garbage bytes in the `4096`-byte receive buffer.
7. **`in.readFully(content)` vs. `in.read(buf, 0, len)`**
   In `Receiver.java`, the entire UDP datagram is already in memory inside `ByteArrayInputStream`. Calling `in.readFully(content)` ensures all `len` bytes are copied into `content` (or throws `EOFException` if the packet was malformed/truncated).
8. **`Arrays` / Validation Guards in `Receiver.java`**
   `if (len < 0 || len > CHUNK_SIZE) continue;` discards corrupted or oversized chunk headers before allocating `new byte[len]`, preventing out-of-memory errors from malformed packets.

---

### 4. Code Logic & Message Sequence Flow Walkthrough

#### Exact UDP Packet Layout (Every Data Datagram)
```
+------------------+-----------+---------------+-----------+--------------------+
| fileName (UTF-8) | seq (int) | isLast (bool) | len (int) | payload (len bytes)|
| 2B len + chars   |  4 bytes  |    1 byte     |  4 bytes  |   0 .. 1024 bytes  |
+------------------+-----------+---------------+-----------+--------------------+
```
And every ACK datagram sent back by `Receiver.sendAck(...)` is simply **4 bytes**: `[seq (int)]`.

#### Step-by-Step Sequence Flow & Edge Cases
```
Sender (ephemeral port)                                  Receiver (port 5000)
  |                                                        | (waiting with expectedSeq = 1)
  | --- Packet [name, seq=1, isLast=false, len=1024, data] ---> | seq == expectedSeq (1):
  |                                                        |   opens "received_<name>", writes 1024 B
  | <--- ACK [seq=1] (4 bytes) --------------------------- |   sends ACK 1, expectedSeq -> 2
  |                                                        |
  | --- Packet [name, seq=2, isLast=true, len=200, data] -X (Suppose ACK 2 is lost!)
  |     (Receiver DID get pkt 2, wrote it, closed file, set lastCompletedSeq = 2, reset expectedSeq = 1)
  |                                                        |
  | [2000 ms SocketTimeoutException on Sender]             |
  | --- Retry Packet [name, seq=2, isLast=true, ...] ----> | Hits duplicate/final-ACK check:
  |                                                        | (expectedSeq == 1 && isLast && seq == lastCompletedSeq)
  | <--- Resends ACK [seq=2] ----------------------------- |   does NOT rewrite file!
  | receives ACK 2 -> "File transfer completed successfully."
```

**Why each design detail in `Sender.java` & `Receiver.java` matters:**
1. **Why `seq` starts at `1` (`int seq = 1`):** `seq == 1` tells `Receiver` *"this is the start of a new file—sanitize `fileName` and open `FileOutputStream("received_" + safeName)`."*
2. **0-Byte (Empty) File Support:** Look at `Sender.java`'s loop condition:
   `while (totalSent < fileSize || (fileSize == 0 && seq == 1))`
   Even for an empty 0-byte file, `Sender` sends 1 packet with `seq = 1`, `isLast = true`, `count = 0`, so `Receiver` still creates an empty `received_<fileName>` file and closes it cleanly!
3. **Stale ACK Filtering on `Sender`:** Inside `Sender`'s `while (true)` ACK loop, if `ack != seq` (e.g., a delayed duplicate ACK from packet `seq - 1`), `Sender` ignores it and keeps listening until `ack == seq` or the `2000 ms` timeout triggers.
4. **Duplicate Packet & Lost Final ACK Handling on `Receiver`:**
   - If `seq < expectedSeq` (a mid-file ACK was lost, so `Sender` retried packet `seq`), `Receiver` **does not write the chunk again** (which would corrupt the file!); it just resends `ACK seq`.
   - What if the **very last packet's ACK** was lost? `Receiver` already closed the file and reset `expectedSeq = 1` for the next file! That's why `Receiver` saves `lastCompletedSeq = seq` and checks `(expectedSeq == 1 && isLast && seq == lastCompletedSeq)`—so it still resends the final ACK without reopening the file!
5. **Why `Receiver` Loops Forever (`while (true)`):** After `isLast` closes `fileOut` and prints `"Waiting for next file..."`, the outer `while (true)` resets `expectedSeq = 1` so you can immediately run `Sender` again with `.py`, `.txt`, `.wav`, or `.mp4` files without restarting `Receiver`.

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Practical Code Modification Recipes

1. **Change the port from `5000` to `5001` (or any free port):**
   - In `Sender.java`: change `private static final int PORT = 5000;` to `5001`.
   - In `Receiver.java`: change `private static final int PORT = 5000;` to `5001`.
   - Recompile both and update Wireshark filter to `udp.port == 5001`.
2. **Change the chunk size, timeout, or retry limit:**
   - In `Sender.java`: adjust `CHUNK_SIZE = 1024`, `TIMEOUT_MS = 2000`, or `MAX_RETRIES = 10`.
   - **Important:** If you increase `CHUNK_SIZE` in `Sender.java` (e.g., to `2048`), you **must** also update `CHUNK_SIZE` in `Receiver.java` (and ensure `Receiver`'s `buffer = new byte[4096]` is larger than `CHUNK_SIZE + header bytes`) or `Receiver` will drop packets at `if (len < 0 || len > CHUNK_SIZE) continue;`.
3. **Simulate packet loss to watch Stop-and-Wait retransmission in action:**
   - In `Receiver.java`, temporarily add a condition on packet `2` to skip `sendAck` the *first* time `seq == 2` arrives (using a `boolean droppedOnce = false;` flag). Run `Sender` and show the examiner `"Timeout or lost packet. Retrying packet 2 (1/10)..."` after 2 seconds, followed by successful recovery!
4. **Run across two physical PCs instead of `127.0.0.1`:**
   - Run `Receiver` on PC-A, check PC-A's IP (`ipconfig`), allow UDP port `5000` in the firewall, and run `java Sender <PC-A-IP> sample_script.py` on PC-B.

#### Viva Questions & Crisp Answers

1. **Q: Why does UDP not guarantee file delivery, and how does this lab make it reliable?**
   **A:** UDP is connectionless with no ACKs, sequence numbers, or retransmissions. Our lab builds **Stop-and-Wait ARQ** on top of UDP using sequence numbers (`seq`), a `isLast` flag, 4-byte ACKs, a `2000 ms` timeout (`SocketTimeoutException`), and up to `10` retries.
2. **Q: Why is `CHUNK_SIZE` set to `1024` bytes here instead of `4096` bytes like in TCP?**
   **A:** Standard Ethernet MTU is `1500` bytes. Keeping UDP payloads at `1024` bytes (plus the short header) ensures each datagram fits inside a single IP packet without IP fragmentation, because losing *any* IP fragment drops the entire UDP datagram.
3. **Q: Why does `Receiver` call `packet.setLength(buffer.length)` before every `socket.receive(packet)`?**
   **A:** Because `receive()` sets the `DatagramPacket`'s length to the size of the previous incoming packet. Resetting it back to `buffer.length` (`4096`) prevents subsequent larger packets from being truncated.
4. **Q: How does `Receiver` know where to send the ACK if `Sender` doesn't specify a port?**
   **A:** The OS assigns `Sender` an ephemeral port, and `Receiver` reads it directly from the received datagram via `packet.getAddress()` and `packet.getPort()`.
5. **Q: What prevents `Receiver` from writing duplicate chunks if an ACK is lost?**
   **A:** `Receiver` tracks `expectedSeq`. It only writes to disk when `seq == expectedSeq`. If a duplicate packet (`seq < expectedSeq`, or the final packet matching `lastCompletedSeq`) arrives, it skips writing and only resends the ACK.
6. **Q: Why does `Sender` use `ByteArrayOutputStream` inside the loop instead of sending `FileInputStream` bytes directly?**
   **A:** Each UDP datagram must be sent as one single `byte[]` containing both the header (`fileName`, `seq`, `isLast`, `len`) and the file chunk. `ByteArrayOutputStream` + `DataOutputStream` pack those fields together into one `byte[]` before calling `socket.send(...)`.
7. **Q: What happens if `Receiver` is NOT running when you start `Sender`?**
   **A:** Unlike TCP (which fails immediately with `ConnectException`), `Sender` sends packet `1` into the network without a handshake, waits `2000 ms`, hits `SocketTimeoutException` (or receives an OS ICMP Port Unreachable depending on OS/firewall), retries `10` times, and then exits with `"Failed to receive ACK for packet 1 after 10 retries."`
8. **Q: Why does `Receiver` work for `.py`, `.txt`, `.wav`, and `.mp4` without separate code paths?**
   **A:** Because it reads and writes raw binary `byte[]` chunks (`FileInputStream` / `FileOutputStream`) rather than text lines, treating every file format identically as a sequence of bytes.
