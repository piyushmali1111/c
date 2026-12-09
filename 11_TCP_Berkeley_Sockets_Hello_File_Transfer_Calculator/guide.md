# Experiment 11: TCP Berkeley Sockets — Hello (P2P Q&A), File Transfer & Calculator

## Objective
Implement four TCP client-server applications in Java on port `5000`:
1. **P2P Question-and-Answer Chat** (`HelloServer.java`, `HelloClient.java`)
2. **File Transfer with Handshake** (`FileReceiver.java`, `FileSender.java`)
3. **Arithmetic Calculator** (`ArithServer.java`, `ArithClient.java`)
4. **Trigonometric Calculator** (`TrigServer.java`, `TrigClient.java`)

and inspect TCP streams on port `5000` using Wireshark.

---

## Java Programs & How to Run

> For every client below, press **Enter** at `Enter Server IP (press Enter for 127.0.0.1):` to connect to `127.0.0.1` on the same PC, or type the Server's LAN IP.

### Part A: P2P Question-and-Answer (`HelloServer` & `HelloClient`)
- [HelloServer.java](HelloServer.java) & [HelloClient.java](HelloClient.java)
- **Client prompt:** `Client: Enter question or greeting (or exit): `
- **Server replies to:**
  - `"What is DNS?"`, `"What is TCP?"`, `"What is UDP?"`, `"Who are you?"`
  - `"Calculate <a> <op> <b>"` (`+`, `-`, `*`, `/`)
  - Greetings containing `"hello"` or `"hi"`
  - Any other message: `"Server received: <query>"`
  - Type `"exit"` to close cleanly.
```powershell
javac -Xlint:all -Werror HelloServer.java HelloClient.java
# Terminal 1: java HelloServer
# Terminal 2: java HelloClient
```

### Part B: File Transfer (`FileReceiver` & `FileSender`)
- [FileReceiver.java](FileReceiver.java) & [FileSender.java](FileSender.java) (sample file: [sample_file.txt](sample_file.txt))
- **Handshake:** Sender sends file type (`text`/`binary`), filename, and size $\rightarrow$ Receiver replies `"OK"` $\rightarrow$ Sender streams 4096-byte chunks $\rightarrow$ Receiver saves `received_<filename>` and replies `"File transfer complete! Received N bytes."`.
```powershell
javac -Xlint:all -Werror FileReceiver.java FileSender.java
# Terminal 1: java FileReceiver
# Terminal 2: java FileSender   (press Enter for IP, then enter: sample_file.txt)
```

### Part C: Arithmetic Calculator (`ArithServer` & `ArithClient`)
- [ArithServer.java](ArithServer.java) & [ArithClient.java](ArithClient.java)
- Supports `+`, `-`, `*`, `/`, `%`, `^` with divide/modulo-by-zero checks and safe handling of invalid numbers.
- Loops until you type `"exit"`.
- **Example input:** `12 + 5`, `10 / 0`, `2 ^ 8`, `exit`
```powershell
javac -Xlint:all -Werror ArithServer.java ArithClient.java
# Terminal 1: java ArithServer
# Terminal 2: java ArithClient
```

### Part D: Trigonometric Calculator (`TrigServer` & `TrigClient`)
- [TrigServer.java](TrigServer.java) & [TrigClient.java](TrigClient.java)
- Supports `sin`, `cos`, `tan`, `asin`, `acos`, `atan` with unit `deg` or `rad`.
- Checks `tan(90 deg)` (undefined) and `asin`/`acos` domain `[-1, 1]`.
- Loops until you type `"exit"`.
- **Example input:** `sin 30 deg`, `tan 90 deg`, `asin 0.5 deg`, `cos 0 rad`, `exit`
```powershell
javac -Xlint:all -Werror TrigServer.java TrigClient.java
# Terminal 1: java TrigServer
# Terminal 2: java TrigClient
```

---

## Connections, Required Components & Setup

| Component / Node | Role | Protocol | Address : Port | Interface |
| :--- | :--- | :--- | :--- | :--- |
| **JDK 8+** | Compiles & runs all 8 Java classes | — | — | Terminal |
| **TCP Server / Receiver** | `ServerSocket(5000)` passive listener | `TCP` | `0.0.0.0:5000` | Loopback / LAN |
| **TCP Client / Sender** | `Socket(ip, 5000)` active peer | `TCP` | Ephemeral $\rightarrow$ `5000` | Loopback / LAN |
| **Wireshark + Npcap** | Captures 3-way handshake & payloads | — | Filter: `tcp.port == 5000` | Loopback / Wi-Fi / Ethernet |

---

## Wireshark Analysis
- **Display Filter:** `tcp.port == 5000`
- **Observed Phases:** 3-way handshake (`SYN`, `SYN-ACK`, `ACK`) $\rightarrow$ `[PSH, ACK]` payload exchange $\rightarrow$ 4-way `FIN` teardown.

![Wireshark Capture - TCP Hello and File Transfer Stream](tcp_hello_wireshark.png)

![Wireshark Capture - TCP Calculator RPC Request and Response](tcp_calc_wireshark.png)

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Java Socket Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)

Imagine two computers that want to talk over a network. An **IP address** (like `127.0.0.1` or `192.168.1.10`) is like the **street address of an office building**, and a **Port number** (like `5000`) is the **specific room/extension number** inside that building. Put them together (`IP + Port`), and you get a **Socket** — one endpoint of a two-way communication link.

In this experiment, every program uses **TCP (Transmission Control Protocol)**, which works like a **phone call**:
- **Server (`ServerSocket(5000)`):** Think of `ServerSocket` as the **office phone switchboard** waiting at extension `5000`. It does not talk directly to callers; it waits (`accept()`) for an incoming call and hands each caller a dedicated phone line (`Socket`).
- **Client (`Socket(ip, 5000)`):** Think of `Socket` on the client as **dialing the number**. Once the server answers, both sides hold an active `Socket` object and can talk and listen over two pipes: an `InputStream` (the earpiece) and an `OutputStream` (the microphone).

**Berkeley Sockets API mapped to Java:**
Originally created in C for BSD Unix, the Berkeley Sockets model defines the classic lifecycle used across all operating systems. Here is how Java wraps those C steps:

| Berkeley Sockets Step (C) | What It Means | Java Equivalent in Exp 11 |
| :--- | :--- | :--- |
| `socket()` + `bind()` + `listen()` | Create a socket, claim port `5000`, wait for callers | `new ServerSocket(5000)` |
| `accept()` | Pick up the next incoming client call (blocks until one arrives) | `ss.accept()` (returns a `Socket`) |
| `socket()` + `connect()` | Dial the server's `IP:5000` (triggers TCP 3-way handshake) | `new Socket(ip, 5000)` |
| `send()` / `recv()` | Write bytes out / read bytes in over the stream | `s.getOutputStream()` / `s.getInputStream()` |
| `close()` | Hang up the call (`FIN` packet) | Auto-closed by `try (...)` (`try-with-resources`) |

**TCP Byte-Stream vs. UDP Independent Datagrams:**
- **TCP (used here):** Acts like a **continuous water pipe** — bytes arrive in the exact order you put them in, with lost packets automatically retransmitted by the OS. However, TCP has **no built-in message boundaries**: if you write `"Hello"` and `"World"`, the receiver might read `"HelloWorld"` or `"Hel"` + `"loWorld"` unless your program adds framing (like `\n` newlines or length prefixes).
- **UDP (used in Exp 13):** Acts like **sending postcards** — each `DatagramPacket` is self-contained with its own boundary, requires no prior connection, and may arrive out of order or be dropped without the OS retrying.

---

### 2. Beginner's Glossary (Every Term & Keyword Decoded)

- **Port (`5000`):** A 16-bit number (`0`–`65535`) identifying which application on a machine should receive incoming network traffic. Ports `0`–`1023` are well-known (HTTP = `80`, HTTPS = `443`); `5000` is a free user-chosen port.
- **Ephemeral Port:** A temporary port (typically `49152`–`65535`) automatically assigned by the OS to the **Client** when it calls `new Socket(ip, 5000)` so the server knows where to send replies back.
- **`127.0.0.1` (Loopback / `localhost`):** A special virtual IP address that always points back to **your own computer**. Traffic never leaves your network card; Npcap captures it on the loopback adapter.
- **`0.0.0.0`:** When `new ServerSocket(5000)` binds without specifying an IP, it listens on `0.0.0.0:5000`, meaning *"accept connections on port 5000 from ANY network interface on this PC"* (Wi-Fi, Ethernet, and Loopback).
- **3-Way Handshake (`SYN`, `SYN-ACK`, `ACK`):** The automatic TCP setup before any Java data flows:
  1. Client sends `SYN` (*"Can we talk?"*)
  2. Server replies `SYN-ACK` (*"Yes, I hear you; do you hear me?"*)
  3. Client replies `ACK` (*"Yes, connected!"*)
- **`PSH/ACK`:** TCP flags seen in Wireshark on data packets. `PSH` (Push) tells the receiver's OS to hand the bytes to the Java app immediately instead of buffering; `ACK` acknowledges previously received bytes.
- **`FIN`:** The TCP flag sent when either side closes the `Socket` (`"exit"` or end of `try` block), starting the clean 4-way connection teardown.
- **Application-Level Handshake (`"OK"`):** Beyond TCP's 3-way handshake, `FileSender` and `FileReceiver` perform their own mini-protocol: sender sends metadata first and waits for the receiver to reply `"OK"` before sending file bytes.
- **Chunking / Framing (`4096` bytes):** Splitting a file into fixed-size pieces (`byte[4096]`, i.e., 4 KB) instead of loading an entire huge file into RAM at once. **Framing** means defining where one message ends and the next begins — using `\n` (`println`/`readLine`) for text apps, and `writeUTF`/`writeLong` (length-prefixed headers) for `FileSender`.
- **EOF (End of File / End of Stream):** When the peer closes its output stream or a file ends, `InputStream.read(...)` returns `-1`, `BufferedReader.readLine()` returns `null`, and `DataInputStream` throws `EOFException` if a read finishes unexpectedly early.
- **Serialization vs. Raw Binary (`byte[]`):** Serialization converts structured values (strings, integers, `long` sizes) into a transmittable byte format (like `writeUTF()` and `writeLong()`). Raw binary (`byte[]`) transfers exact unmodified file bytes without encoding changes.
- **`BufferedReader` / `PrintWriter`:** Text-oriented wrappers around byte streams. `BufferedReader.readLine()` reads characters up to `\n`; `PrintWriter.println(...)` writes characters followed by `\n`. Used in `Hello*`, `Arith*`, and `Trig*`.
- **`DataInputStream` / `DataOutputStream`:** Binary-safe wrappers that read/write exact Java primitives (`writeUTF`, `writeLong`) and raw `byte[]` arrays without altering bytes or waiting for `\n`. Used in `FileSender` and `FileReceiver`.
- **SHA-256 / `MessageDigest` / Stop-and-Wait ARQ / `DatagramSocket`:** Note that Exp 11 uses plain TCP streams (`BufferedReader`/`PrintWriter` and `DataInputStream`/`DataOutputStream`) without hashing or UDP. SHA-256 checksums (`MessageDigest`) are introduced in **Exp 12**, and UDP Stop-and-Wait ARQ (`DatagramSocket`, `DatagramPacket`, `InetAddress`, `SocketTimeoutException`, `ByteArrayOutputStream`) is introduced in **Exp 13**.

---

### 3. Java Syntax & Networking API Crash Course for This Lab

Every Java keyword and method you will see in Exp 11's eight files:

1. **`public static void main(String[] args) throws Exception`**
   `throws Exception` tells the Java compiler: *"If a network error (`IOException`) or socket failure happens, let it bubble up and print the stack trace instead of forcing `try/catch` blocks around every line."*
2. **`try (ServerSocket ss = new ServerSocket(5000)) { ... }` (`try-with-resources`)**
   Any resource declared inside `try (...)` implements `AutoCloseable`. When the block finishes (normally or via an error), Java **automatically calls `.close()`**, releasing port `5000` and sending the TCP `FIN` packet cleanly.
3. **`new PrintWriter(s.getOutputStream(), true)`**
   The second argument `true` enables **auto-flush**: every time you call `out.println(...)`, Java immediately pushes the bytes onto the network instead of waiting in an internal memory buffer (which would cause the other side to hang waiting for a reply!).
4. **`in.readLine()` (in `Hello*`, `Arith*`, `Trig*`)**
   Blocks (waits) until a full line ending in `\n` or `\r\n` arrives, or returns `null` if the remote peer closed the connection.
5. **`keyboard.readLine()` & `trim().isEmpty()`**
   Reads user input from `System.in`. When the user just presses **Enter** at `Enter Server IP (press Enter for 127.0.0.1): `, `ipInput.trim().isEmpty()` is `true`, so the ternary operator `?:` picks `"127.0.0.1"`.
6. **`q.split("\\s+")`**
   Splits a string on **one or more whitespace characters** (spaces or tabs). For example, `"12   +   5".split("\\s+")` cleanly gives `["12", "+", "5"]`.
7. **`Double.parseDouble(...)` & `NumberFormatException`**
   Converts text like `"30"` or `"0.5"` into a `double` floating-point number. Wrapped in `try { ... } catch (NumberFormatException e)` so typing `"abc + 5"` returns a friendly error message instead of crashing the server.
8. **`Math.pow(a, b)`, `Math.toRadians(val)`, `Math.toDegrees(...)`, `Math.sin/cos/tan/asin/acos/atan`**
   - `ArithServer` uses `Math.pow(a, b)` for `^`.
   - Java's `Math.sin`, `Math.cos`, `Math.tan` expect **radians**, so `TrigServer` converts degrees using `Math.toRadians(val)` when `unit` is `"deg"`. Conversely, `Math.asin`, `Math.acos`, `Math.atan` return radians, so `TrigServer` converts back with `Math.toDegrees(...)` when `unit` is `"deg"`.
   - `Math.abs(Math.cos(rad)) < 1e-10` detects angles like `90 deg` where $\cos(90^\circ) \approx 0$ (due to floating-point rounding, it isn't exact `0.0`), preventing huge meaningless `tan(90)` numbers.
9. **`DataOutputStream` (`writeUTF`, `writeLong`, `write(buf, 0, n)`, `flush()`)**
   - `writeUTF(str)` writes a 2-byte length prefix followed by the UTF-8 characters of the string, so `readUTF()` knows the exact string length without needing `\n`.
   - `writeLong(file.length())` writes an exact 8-byte integer for the file size.
   - `flush()` forces any buffered bytes out into the OS TCP socket immediately.
10. **`in.read(buffer, 0, (int) Math.min(buffer.length, remaining))` vs. `readFully`**
    In `FileReceiver.java`, `in.read(...)` reads **up to** `min(4096, remaining)` bytes per call (whatever TCP has delivered so far) and returns `n` (or `-1` on premature EOF). Looping until `remaining == 0` guarantees we read *exactly* `size` bytes—no more, no less—even if the sender hasn't closed the socket yet (because the receiver still needs to send `"File transfer complete! Received N bytes."` back!).
11. **`new File(rawName).getName()` (Security Sanitization)**
    If `FileSender` sends a path like `C:\Users\demo\sample_file.txt`, `file.getName()` strips directories to `sample_file.txt`. `FileReceiver` *also* runs `new File(rawName).getName()` on the receiving side so a malicious sender sending `../../evil.txt` cannot write outside the current folder!

---

### 4. Code Logic & Message Sequence Flow Walkthrough

All 4 server programs listen on TCP port `5000`, so **run only ONE server/client pair at a time**.

#### Pair A: `HelloServer` & `HelloClient` (Line-Framed Text Q&A)
```
HelloClient                                     HelloServer (port 5000)
     | --- TCP 3-Way Handshake (SYN/SYN-ACK/ACK) ---> |
     | --- "What is TCP?\n" ------------------------> | buildResponse() matches "what is tcp?"
     | <--- "TCP (Transmission Control Protocol)..." -- |
     | --- "Calculate 8 * 5\n" ---------------------> | evaluateExpression() splits 4 tokens
     | <--- "Result = 40.0\n" ---------------------- |
     | --- "exit\n" --------------------------------> | breaks while loop & closes Socket
```
- **Why line framing matters:** Because `PrintWriter` adds `\n` and `BufferedReader.readLine()` stops at `\n`, one query cleanly equals one line. Without `\n`, `readLine()` would block forever waiting for the end of the line.

#### Pair B: `FileSender` & `FileReceiver` (Metadata Header + Binary Streaming)
```
FileSender                                      FileReceiver (port 5000)
     | --- TCP 3-Way Handshake ---------------------> |
     | --- writeUTF("text" or "binary") ------------> |
     | --- writeUTF("sample_file.txt") -------------> |
     | --- writeLong(fileSize) + flush() -----------> | sanitizes name -> safeName
     | <--- writeUTF("OK") + flush() ---------------- | ready to write received_<safeName>
     | === loop: 4096-byte raw chunks ==============> | writes while remaining > 0
     | --- flush() ---------------------------------> | closes FileOutputStream
     | <--- writeUTF("File transfer complete!...") --- |
```
- **Why size headers matter in TCP:** Unlike a local file, a TCP socket stays open if you want to send a reply back. If `FileReceiver` just looped `while ((n = in.read(buf)) != -1)`, it would **deadlock**: `FileReceiver` waits for `FileSender` to close the socket (`-1`), while `FileSender` waits for `FileReceiver` to send `"File transfer complete!"`. Sending `file.length()` upfront solves this completely!

#### Pair C: `ArithServer` & `ArithClient` (Line-Framed RPC Calculator)
```
ArithClient                                     ArithServer (port 5000)
     | --- "12 + 5\n" ------------------------------> | p = ["12", "+", "5"] -> 17.0
     | <--- "Result = 17.0\n" ----------------------- |
     | --- "10 / 0\n" ------------------------------> | checks b == 0
     | <--- "Error: Cannot divide by zero.\n" ------- |
     | --- "2 ^ 8\n" -------------------------------> | Math.pow(2, 8)
     | <--- "Result = 256.0\n" ---------------------- |
     | --- "exit\n" --------------------------------> | disconnects cleanly
```

#### Pair D: `TrigServer` & `TrigClient` (Unit-Aware RPC Calculator)
```
TrigClient                                      TrigServer (port 5000)
     | --- "sin 30 deg\n" --------------------------> | rad = Math.toRadians(30) -> Math.sin(rad)
     | <--- "Result = 0.49999999999999994\n" -------- | (standard IEEE-754 double precision)
     | --- "tan 90 deg\n" --------------------------> | |cos(rad)| < 1e-10 -> Undefined
     | <--- "Undefined (tan at odd multiple of 90 deg)\n" |
     | --- "asin 2 deg\n" --------------------------> | val outside [-1.0, 1.0] -> Domain error
     | <--- "Domain error: asin input must be in [-1, 1].\n" |
```

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Practical Code Modification Recipes

1. **Change the port from `5000` to `6000` (e.g., if port `5000` is busy):**
   - In the Server file (`HelloServer`, `FileReceiver`, `ArithServer`, or `TrigServer`), change `new ServerSocket(5000)` to `new ServerSocket(6000)` (and update the `println` message).
   - In the matching Client file, change `new Socket(ip, 5000)` to `new Socket(ip, 6000)`.
   - Recompile both files with `javac` and change your Wireshark display filter to `tcp.port == 6000`.
2. **Add a new Q&A rule in `HelloServer.java` (e.g., `"What is HTTP?"`):**
   - Inside `buildResponse(String q)`, add before the fallback `return`:
     ```java
     if (lower.equals("what is http?")) {
         return "HTTP (Hypertext Transfer Protocol) is an application-layer protocol for web communication.";
     }
     ```
   - Recompile `HelloServer.java` and restart it (`HelloClient.java` needs zero changes!).
3. **Add a new operator (e.g., `sqrt` or `//` floor division) in `ArithServer.java` or `csc`/`sec`/`cot` in `TrigServer.java`:**
   - In `TrigServer.java`, inside `switch (fn)`, add:
     ```java
     case "sec":
         if (Math.abs(Math.cos(rad)) < 1e-10) return "Undefined (sec at odd multiple of 90 deg)";
         result = 1.0 / Math.cos(rad);
         break;
     ```
   - Update the prompt in `TrigClient.java` if you want the menu text to show `sec` too.
4. **Change the file transfer chunk size from `4096` to `1024` bytes, or test on two physical PCs:**
   - **Chunk size:** Change `new byte[4096]` to `new byte[1024]` in `FileSender.java` and `FileReceiver.java`. Notice that even if only *one* side uses `1024` and the other uses `4096`, TCP's byte stream still works because `remaining` tracks exact bytes!
   - **Two physical PCs:** Run `ipconfig` (Windows) or `ip addr` (Linux) on the Server PC to find its Wi-Fi/LAN IP (e.g., `192.168.1.25`), allow Java / TCP port `5000` through Windows Defender Firewall, and type `192.168.1.25` when the Client asks `Enter Server IP`.

#### Viva Questions & Crisp Answers

1. **Q: Why do we need both `ServerSocket` and `Socket` on the server side?**
   **A:** `ServerSocket` only binds to port `5000` and listens for incoming connection requests. When a client connects, `ss.accept()` creates and returns a dedicated `Socket` representing that specific client connection for reading and writing data.
2. **Q: What happens if you run the Client before starting the Server?**
   **A:** The OS sends a TCP `RST` (Reset) packet because nothing is listening on port `5000`, and Java throws `java.net.ConnectException: Connection refused`.
3. **Q: Why can't two servers (like `HelloServer` and `ArithServer`) run at the same time on port `5000`?**
   **A:** Only one process can bind to a given TCP port on the same IP address at a time. Starting a second one throws `java.net.BindException: Address already in use`.
4. **Q: Why does `FileSender` send `file.length()` before sending file bytes, and why does `FileReceiver` use `DataInputStream` instead of `BufferedReader`?**
   **A:** Sending `file.length()` tells `FileReceiver` the exact byte count so it knows when the file ends without closing the socket, allowing it to send back the completion message. `DataInputStream` handles raw binary bytes and length-prefixed strings (`writeUTF`/`writeLong`), whereas `BufferedReader` corrupts binary files by decoding characters and splitting on `\n`.
5. **Q: Why do `PrintWriter` calls in `HelloServer` pass `true` (`new PrintWriter(..., true)`), and why does `FileSender` call `out.flush()`?**
   **A:** Both force buffered output bytes out onto the TCP socket immediately. Without `autoFlush=true` or `flush()`, small messages like `"OK"` or calculator replies sit in memory and cause the waiting peer to hang.
6. **Q: Why does `HelloServer` only handle one client at a time?**
   **A:** Because `ss.accept()` is called once outside any loop and runs on the single `main` thread. To serve multiple clients concurrently, each accepted `Socket` would need to be handed to a separate `Thread` (or thread pool).
7. **Q: What does `tcp.port == 5000` show in Wireshark for a full session?**
   **A:** First the 3-way handshake (`SYN`, `SYN-ACK`, `ACK`), then `[PSH, ACK]` packets carrying the ASCII text or file bytes (plus `ACK` replies), and finally the `FIN, ACK` teardown when `"exit"` or `try-with-resources` closes the socket.
8. **Q: Why did `sin 30 deg` print `0.49999999999999994` instead of `0.5`?**
   **A:** `Math.toRadians(30)` approximates $\pi / 6$ in 64-bit IEEE-754 binary floating-point (`double`), introducing a tiny $10^{-17}$ rounding error when passed to `Math.sin()`.
