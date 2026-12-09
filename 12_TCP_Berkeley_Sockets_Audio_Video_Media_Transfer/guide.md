# Experiment 12: TCP Berkeley Sockets — Audio & Video Media Transfer

## Objective
Transfer binary multimedia files (audio `.wav` and video `.mp4`) over TCP sockets in Java on port `5000` with a `READY` / `COMPLETED` handshake and SHA-256 integrity verification, then inspect the TCP stream in Wireshark.

## Java Code
- [Receiver.java](Receiver.java) — Listens on TCP port `5000`, reads filename and byte size, sends `"READY"`, writes `received_<filename>` in 4096-byte chunks while updating SHA-256, prints `"Media received: received_<filename>"` and `"SHA-256 Checksum: <hex>"`, and sends `"COMPLETED"`.
- [Sender.java](Sender.java) — Prompts for Receiver IP (press Enter for `127.0.0.1`) and media file path, sends filename and size, waits for `"READY"`, streams 4096-byte chunks while updating SHA-256, prints `Source SHA-256: <hex>`, and waits for `"COMPLETED"`.
- Sample files included: [sample_audio.wav](sample_audio.wav), [sample_video.mp4](sample_video.mp4)

### How to Run
```powershell
javac -Xlint:all -Werror Receiver.java Sender.java
# Terminal 1 (Receiver):
java Receiver
# Terminal 2 (Sender):
java Sender
# Enter Receiver IP (press Enter for 127.0.0.1):
# Enter audio/video file path (e.g., sample_audio.wav or sample_video.mp4): sample_audio.wav
```
Compare the `Source SHA-256` printed by `Sender` with the `SHA-256 Checksum` printed by `Receiver` to verify an exact bit-for-bit transfer.

---

## Connections, Required Components & Setup

| Component / Node | Role | Protocol | Address : Port | Interface |
| :--- | :--- | :--- | :--- | :--- |
| **JDK 8+** | Compiles & runs `Receiver` / `Sender` | — | — | Terminal |
| `Receiver` | `ServerSocket(5000)` binary writer + SHA-256 | `TCP` | `0.0.0.0:5000` | Loopback / LAN |
| `Sender` | `Socket(ip, 5000)` 4 KB chunk streamer + SHA-256 | `TCP` | Ephemeral $\rightarrow$ `5000` | Loopback / LAN |
| **Wireshark + Npcap** | Captures binary TCP stream | — | Filter: `tcp.port == 5000` | Loopback / Wi-Fi / Ethernet |

---

## Wireshark Analysis
- **Display Filter:** `tcp.port == 5000`
- **Observation:** Large `[PSH, ACK]` TCP segments carry binary audio/video chunks with receiver ACKs and TCP Window Updates regulating flow control.

![Wireshark Capture - TCP Multimedia Transfer](tcp_media_wireshark.png)

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Java Socket Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)

Imagine sending a **physical photo album or vinyl record** through a courier service versus reading a **letter** over the phone:
- An **IP address** (e.g., `127.0.0.1`) identifies the building; a **Port number** (e.g., `5000`) identifies the room. Together, `IP + Port` forms a **Socket**.
- **Receiver (`ServerSocket(5000)`):** Like a **studio reception desk** waiting on extension `5000`. Calling `server.accept()` picks up the incoming connection and creates an active `Socket` line for that transfer.
- **Sender (`Socket(ip, 5000)`):** Like **dialing the studio** from your machine using a temporary outbound port (ephemeral port) to reach port `5000`.
- **Why SHA-256 matters for audio/video:** A `.wav` audio file or `.mp4` video file is a dense collection of raw binary bytes—even a single flipped bit in headers or frames can cause glitches or prevent playback. Computing a **SHA-256 fingerprint** on both ends proves mathematically that every single byte of `received_<filename>` matches the original file bit-for-bit.

**Berkeley Sockets API mapped to Java:**

| Berkeley Sockets Step (C) | Purpose | Java Equivalent in Exp 12 |
| :--- | :--- | :--- |
| `socket()` + `bind()` + `listen()` | Open TCP socket on port `5000` and listen | `new ServerSocket(5000)` |
| `accept()` | Wait for `Sender` to connect and return a live socket | `server.accept()` |
| `socket()` + `connect()` | Connect to `Receiver` (`ip:5000`) via 3-way handshake | `new Socket(ip, 5000)` |
| `send()` / `recv()` | Stream binary chunks and control messages | `DataOutputStream` / `DataInputStream` |
| `close()` | Close connection (`FIN` teardown) | Auto-closed by `try-with-resources` |

**TCP Byte-Stream vs. UDP Datagrams:**
- **TCP (used here):** Guarantees ordered, lossless delivery as a continuous stream of bytes. The OS automatically splits large 4096-byte writes into MTU-sized packets (around 1500 bytes on Ethernet) and reassembles them, using TCP **Window Updates** and **ACKs** to pace fast media transfers so the receiver isn't overwhelmed.
- **UDP (Exp 13):** Sends independent datagrams with no built-in reliability or ordering.

---

### 2. Beginner's Glossary (Every Term & Keyword Decoded)

- **Port (`5000`) & Ephemeral Port:** `Receiver` listens on fixed port `5000`; `Sender` gets an OS-assigned temporary port (e.g., `54321`) so replies (`"READY"`, `"COMPLETED"`) route back to `Sender`.
- **`127.0.0.1` (Loopback) vs. `0.0.0.0`:** Pressing Enter uses `127.0.0.1` (same-PC virtual loopback). `new ServerSocket(5000)` binds to `0.0.0.0:5000`, accepting connections on any local network interface (Loopback, Wi-Fi, or Ethernet).
- **3-Way Handshake (`SYN`, `SYN-ACK`, `ACK`):** TCP's automatic connection setup before Java sends `writeUTF(media.getName())`.
- **`PSH/ACK` & `FIN`:** `PSH/ACK` flags carry media payload chunks and urge immediate delivery to Java; `FIN` cleanly closes the socket after `"COMPLETED"` is exchanged.
- **Application-Level Handshake (`"READY"` / `"COMPLETED"`):** Custom protocol messages sent *inside* the TCP stream:
  1. `Sender` sends filename + byte length.
  2. `Receiver` opens `received_<filename>` on disk and replies `"READY"` so `Sender` doesn't stream bytes before the file is ready.
  3. After all bytes arrive and SHA-256 is computed, `Receiver` sends `"COMPLETED"` so `Sender` knows the file was flushed to disk safely.
- **Chunking / Framing (`4096` bytes):** Instead of loading a 50 MB `.mp4` video into RAM all at once, `Sender` and `Receiver` reuse a small `byte[4096]` (4 KB) buffer in a loop. The `writeLong(media.length())` header frames the exact end of the binary stream.
- **EOF (`EOFException`):** If `Sender` crashes halfway through a video, `in.read(...)` returns `-1` while `remaining > 0`, so `Receiver` immediately throws `EOFException("Transfer interrupted")` instead of silently saving a truncated file.
- **Serialization vs. Raw Binary (`byte[]`):** `writeUTF()` and `writeLong()` serialize metadata strings/numbers into length-tagged bytes. The `.wav`/`.mp4` body is sent as **raw binary `byte[]`** without character encoding.
- **SHA-256 Hash (`MessageDigest`):** A cryptographic hash function that turns any file (10 bytes or 10 GB) into a unique 256-bit (64 hex-character) signature. Changing 1 bit changes roughly half the hash characters.
- **`DataInputStream` / `DataOutputStream` vs. `BufferedReader` / `PrintWriter`:** `Sender` and `Receiver` use `BufferedReader` *only* for keyboard input (`System.in`), and `DataInputStream`/`DataOutputStream` for the network socket because socket traffic carries raw binary media.
- **(For contrast with Exp 13):** Exp 12 does **not** use UDP (`DatagramSocket`, `DatagramPacket`, `InetAddress`, `SocketTimeoutException`, `ByteArrayOutputStream`, or Stop-and-Wait ARQ) because TCP handles packet ACKs, timeouts, and ordering inside the OS kernel.

---

### 3. Java Syntax & Networking API Crash Course for This Lab

1. **`MessageDigest.getInstance("SHA-256")`**
   Creates a streaming hash calculator. Instead of hashing the file separately after transfer, both `Sender` and `Receiver` update it *on the fly* inside the 4096-byte loop:
   - `digest.update(buffer, 0, n)` feeds the exact `n` bytes just sent or received into the hash state.
   - `digest.digest()` finalizes the calculation and returns a `byte[32]` array (32 bytes = 256 bits).
2. **`toHex(byte[] bytes)` with `String.format("%02x", b)`**
   Raw `byte` values in Java are signed (`-128` to `127`) and unreadable on console. `String.format("%02x", b)` converts each byte into exactly 2 lowercase hexadecimal digits (`00`–`ff`), producing the standard 64-character SHA-256 hex string.
3. **`try-with-resources` & Nested `try` Blocks in `Receiver.java`**
   Notice how `FileOutputStream file = new FileOutputStream("received_" + fileName)` is inside its own inner `try (...)` block:
   - When the `while (remaining > 0)` loop finishes, Java **closes and flushes the file on disk immediately** at the closing `}` *before* printing the checksum and sending `"COMPLETED"`.
4. **`in.read(buffer, 0, (int) Math.min(buffer.length, remaining))`**
   Why `Math.min(buffer.length, remaining)`? Suppose a file is `5000` bytes:
   - First pass: `remaining = 5000`, reads up to `4096` bytes.
   - Next pass: `remaining = 904`, reads **at most `904` bytes** so it never accidentally reads bytes belonging to a future message after the file!
   - Unlike `in.readFully(buffer)` (which demands all `4096` bytes before returning), `read(buffer, 0, max)` returns `n` as soon as *any* chunk arrives, letting `Receiver` update `remaining` and `digest` chunk-by-chunk.
5. **`out.writeUTF(...)`, `out.writeLong(...)`, and `out.flush()`**
   - `writeUTF(media.getName())` sends the filename prefixed with its byte length.
   - `writeLong(media.length())` sends the exact 64-bit file size (supports files > 2 GB, unlike `int`).
   - `out.flush()` ensures `"READY"`, metadata, and final chunks leave Java's buffer immediately.
6. **`new File(rawName).getName()` (Path Traversal Protection)**
   Strips any folder prefix sent over the network (e.g., `folder/sample_audio.wav` $\rightarrow$ `sample_audio.wav`), ensuring `Receiver` always writes safely to `"received_" + fileName` in its current working directory.

---

### 4. Code Logic & Message Sequence Flow Walkthrough

#### Why Binary Media Needs Raw Byte Streams (`InputStream` / `OutputStream`)
If you tried to read `sample_audio.wav` or `sample_video.mp4` using `BufferedReader` / `PrintWriter`:
1. Character encoders (`InputStreamReader`) convert bytes using a text charset (like UTF-8). Any byte sequence that isn't valid UTF-8 text gets silently replaced with `` (`0xEF 0xBF 0xBD`), **permanently corrupting** the audio/video data.
2. `readLine()` strips `\n` (`0x0A`) and `\r\n` (`0x0D 0x0A`), which appear randomly inside binary media files.
Using `FileInputStream` + `DataOutputStream` on the sender and `DataInputStream` + `FileOutputStream` on the receiver copies every byte `0x00`–`0xFF` identically.

#### Step-by-Step Sequence Flow (`Sender` $\leftrightarrow$ `Receiver`)
```
Sender                                              Receiver (port 5000)
  | --- TCP 3-Way Handshake (SYN, SYN-ACK, ACK) ---> |
  | --- out.writeUTF("sample_audio.wav") ----------> | sanitizes name -> "received_sample_audio.wav"
  | --- out.writeLong(fileSize) + flush() ---------> | opens FileOutputStream + SHA-256 MessageDigest
  | <--- out.writeUTF("READY") + flush() ----------- |
  |                                                  |
  | [Loop while file.read(4096) != -1]               | [Loop while remaining > 0]
  | === raw bytes (4096 B chunks) =================> | writes chunk to disk + digest.update(buf, 0, n)
  |     + digest.update(buf, 0, n)                   | remaining -= n
  |                                                  |
  | --- out.flush() -------------------------------> | closes FileOutputStream
  | prints "Source SHA-256: <hex>"                   | prints "Media received: ..." & "SHA-256 Checksum: <hex>"
  | <--- out.writeUTF("COMPLETED") + flush() ------- |
  | prints "Media file transfer completed and verified."
```

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Practical Code Modification Recipes

1. **Change the port from `5000` to `7000`:**
   - In `Receiver.java`: change `new ServerSocket(5000)` to `new ServerSocket(7000)` and update the startup `println`.
   - In `Sender.java`: change `new Socket(ip, 5000)` to `new Socket(ip, 7000)`.
   - Recompile both and filter Wireshark with `tcp.port == 7000`.
2. **Make `Sender` automatically verify the checksum in code (instead of manual visual comparison):**
   - In `Receiver.java`: after `out.writeUTF("COMPLETED");`, also send `out.writeUTF(checksum);` before `out.flush();`.
   - In `Sender.java`: read `String receiverHash = in.readUTF();` and compare `sourceHash.equals(receiverHash)` to print `"Checksum MATCH!"` or `"Checksum MISMATCH!"`.
3. **Change the chunk buffer size (e.g., `4096` $\rightarrow$ `65536` bytes for faster large video transfers):**
   - Update `byte[] buffer = new byte[4096];` to `new byte[65536];` in `Sender.java` and `Receiver.java`. Larger buffers reduce Java loop iterations and system calls when transferring large `.mp4` files.
4. **Verify corrupted transfer detection with SHA-256:**
   - Temporarily flip 1 byte in `Sender.java` before `out.write(buffer, 0, n)` (after `digest.update`), run the transfer, and show the examiner that `Source SHA-256` and `SHA-256 Checksum` become completely different! (Remember to undo the test edit afterward.)
5. **Test across two physical PCs instead of `127.0.0.1`:**
   - Run `Receiver` on PC-A, check PC-A's LAN IP (`ipconfig`), ensure TCP port `5000` is allowed through the firewall, and enter PC-A's IP when `Sender` prompts on PC-B.

#### Viva Questions & Crisp Answers

1. **Q: Why do we use `DataInputStream`/`DataOutputStream` instead of `BufferedReader`/`PrintWriter` for audio/video files?**
   **A:** Audio (`.wav`) and video (`.mp4`) are binary files containing arbitrary byte values (`0`–`255`). `BufferedReader`/`PrintWriter` perform text charset conversion and split on `\n`, which corrupts binary data, whereas `DataInputStream`/`DataOutputStream` preserve exact bytes.
2. **Q: Why isn't TCP's built-in checksum enough? Why did we add SHA-256?**
   **A:** TCP's 16-bit checksum only protects packets *in transit* over the network link and has weak collision resistance. SHA-256 verifies **end-to-end file integrity** from the sender's disk read all the way to the receiver's disk write.
3. **Q: What is the purpose of the `"READY"` and `"COMPLETED"` messages?**
   **A:** They form an application-level handshake: `"READY"` confirms `Receiver` parsed the metadata and opened the output file before bytes stream in; `"COMPLETED"` confirms `Receiver` received all `fileSize` bytes, closed the file, and computed the checksum before `Sender` exits.
4. **Q: Why does `Receiver` use `Math.min(buffer.length, remaining)` in `in.read(...)`?**
   **A:** To ensure it reads *at most* the remaining bytes of the file and never blocks past EOF or consumes bytes meant for a subsequent message on the stream.
5. **Q: How does `Sender` compute SHA-256 without reading the video file twice?**
   **A:** It calls `digest.update(buffer, 0, n)` inside the same `while` loop that sends each `4096`-byte chunk over the socket, hashing the data in one pass.
6. **Q: What happens in Wireshark when a large `.mp4` chunk (`4096` bytes) is written by Java?**
   **A:** The OS TCP stack fragments the 4096-byte write into multiple Ethernet-sized segments (typically ~1460 bytes of TCP payload each) marked with `[PSH, ACK]` or `[ACK]`, and `Receiver`'s OS returns `ACK`s and TCP Window Updates for flow control.
7. **Q: What is `EOFException` in `Receiver.java` and when does it trigger?**
   **A:** It triggers if `in.read(...)` returns `-1` (stream closed) while `remaining > 0`, meaning `Sender` disconnected before all `fileSize` bytes arrived.
