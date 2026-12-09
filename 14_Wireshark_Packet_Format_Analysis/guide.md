# Experiment 14: Wireshark Packet Format Analysis (Ethernet, IPv4, TCP, UDP)

## Objective
Generate TCP and UDP traffic in Java (following Assignment 14 of the course PDF) and analyze the encapsulated **Ethernet II**, **IPv4**, **TCP**, and **UDP** packet headers in Wireshark.

## Java Code
- **TCP Traffic Pair:** [TCPServer.java](TCPServer.java) & [TCPClient.java](TCPClient.java) (Port `5000`)
- **UDP Traffic Pair:** [UDPReceiver.java](UDPReceiver.java) & [UDPSender.java](UDPSender.java) (Port `5001`)

### Run in VS Code Terminal
```powershell
javac TCPServer.java TCPClient.java UDPSender.java UDPReceiver.java

# TCP Test (2 terminals):
java TCPServer
java TCPClient

# UDP Test (2 terminals):
java UDPReceiver
java UDPSender
```

---

## Connections, Required Components & Setup

| Component | Role | Port | Filter |
| :--- | :--- | :---: | :--- |
| **JDK 8+** | Runs TCP & UDP test programs | — | — |
| `TCPServer` / `TCPClient` | Generates TCP handshake, `PSH/ACK`, `FIN` | `5000` | `tcp.port == 5000` |
| `UDPReceiver` / `UDPSender` | Sends UDP datagrams (`8`-byte UDP header) | `5001` | `udp.port == 5001` |
| **Wireshark + Npcap** | Captures frames on Loopback / Wi-Fi / Ethernet | — | See [tshark_filters.txt](tshark_filters.txt) |

---

## Wireshark Packet Format Dissection
- **Ethernet II (14 B):** Destination MAC (6B), Source MAC (6B), EtherType (`0x0800`).
- **IPv4 (20–60 B):** Version (`4`), IHL, Total Length, Identification, Flags, TTL, Protocol (`6`=TCP, `17`=UDP), Checksum, Src/Dst IP.
- **TCP (20–60 B):** Src/Dst Ports, Seq/Ack, Data Offset, Control Flags (`SYN`, `ACK`, `FIN`, `PSH`), Window Size.
- **UDP (8 B):** Src Port (2B), Dst Port (2B), Length (2B), Checksum (2B).

![Wireshark Packet List Pane](wireshark_packet_list.png)

![Expanded Ethernet II, IPv4, and TCP Header Flags](packet_format_ethernet_ipv4_tcp_flags_expanded.png)

![Wireshark IPv4 and TCP Protocol Details](wireshark_tcp_details.png)

![Wireshark IPv4 and UDP Protocol Details](wireshark_udp_details.png)

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Java/Wireshark Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Imagine sending a physical letter from your house to a friend across the city:
1. **Your Message (Application Layer):** You write a note saying `"Hello from TCP Client"` or `"Hello from UDP Client"`.
2. **Transport Envelope (Layer 4 — TCP / UDP):** You put the note inside a specific type of envelope:
   - **TCP (`TCPServer` / `TCPClient`, Port `5000`)** is like **Registered Mail with Delivery Confirmation**: before mailing anything, both sides confirm they are ready (3-way handshake), every letter gets a tracking number (`Seq`/`Ack`), and when done, both sign off (4-way `FIN` teardown).
   - **UDP (`UDPReceiver` / `UDPSender`, Port `5001`)** is like **dropping a Postcard in a mailbox**: no handshake, no tracking receipt, just an ultra-light **8-byte header** stamped with source port, destination port, length, and checksum.
3. **Postal Box (Layer 3 — IPv4):** That envelope goes inside an address box showing Source IP and Destination IP (plus `Protocol = 6` for TCP or `Protocol = 17` for UDP).
4. **Local Courier Truck (Layer 2 — Ethernet II):** The box is loaded onto a truck labeled with local Source MAC, Destination MAC, and `EtherType = 0x0800` (meaning "the cargo inside is IPv4").

**Encapsulation** is wrapping data layer-by-layer (`Data -> Segment/Datagram -> Packet -> Frame`). **Wireshark** acts like an **X-ray machine** sitting on your network adapter, letting you peel open each nested envelope and inspect every byte without breaking it.

---

### 2. Beginner's Glossary (Every Term & Keyword Decoded)

| Term / Field | Plain-English Meaning |
| :--- | :--- |
| **Ethernet II (14 bytes)** | Layer 2 frame header: **Destination MAC** (6 B), **Source MAC** (6 B), and **EtherType** (2 B). |
| **EtherType (`0x0800`)** | A 2-byte tag in Ethernet II saying what Layer 3 protocol is inside (`0x0800` = IPv4, `0x0806` = ARP, `0x86DD` = IPv6). |
| **IPv4 Header (20–60 bytes)** | Layer 3 header containing **Version (`4`)**, **IHL** (header length in 32-bit words), **Total Length**, **Identification**, **Flags**, **TTL**, **Protocol**, **Header Checksum**, **Source IP**, and **Destination IP**. |
| **TTL (Time to Live)** | Hop counter in IPv4; each router subtracts `1`, and drops the packet at `0` so packets cannot loop forever. |
| **Protocol (`6` / `17`)** | IPv4 field telling the receiver which Layer 4 protocol is inside: `6` = **TCP**, `17` = **UDP** (`1` = ICMP). |
| **TCP Control Flags** | Single-bit switches in TCP: `SYN` (synchronize/start connection), `ACK` (acknowledge received bytes), `PSH` (push data immediately to the app), `FIN` (finish/close connection), `RST` (abort connection), `URG` (urgent pointer valid). |
| **Window Size** | TCP flow-control number advertising how many bytes the receiver's buffer can currently accept. |
| **UDP Header (8 bytes)** | Fixed 4-field header: **Source Port** (2 B), **Destination Port** (2 B), **Length** (2 B, header + payload), **Checksum** (2 B). |
| **Checksum** | Mathematical summary of header/data bytes used to detect accidental bit corruption in transit. |
| **`ServerSocket` vs `Socket`** | In Java TCP: `ServerSocket(5000)` waits for incoming calls (`accept()`), while `Socket` represents one active 2-way TCP stream. |
| **`DatagramSocket` / `DatagramPacket`** | In Java UDP: `DatagramSocket` is the mailbox (binds a port), and `DatagramPacket` is an individual self-addressed postcard (`data`, `length`, `IP`, `port`). |
| **`tshark` & Display Filters** | `tshark` is the terminal/CLI version of Wireshark; display filters (like `tcp.port == 5000`) hide unrelated traffic after capture. |

---

### 3. Java & Wireshark Crash Course for This Lab

#### A. How the Java Code Generates Traffic
1. **TCP (`TCPServer.java` & `TCPClient.java`):**
   - `TCPServer` opens `new ServerSocket(5000)` and pauses at `server.accept()` until a client connects.
   - `TCPClient` runs `new Socket("localhost", 5000)`, which triggers the OS to perform the **TCP 3-way handshake**.
   - `new PrintWriter(socket.getOutputStream(), true)` passes `true` for **`autoFlush`**, so `out.println("Hello from TCP Client")` immediately pushes bytes out instead of waiting in memory.
   - Both classes use **`try`-with-resources** (`try (Socket ...)`), so as soon as the block finishes, Java automatically calls `.close()`, triggering the **TCP `FIN` teardown** visible in Wireshark.
2. **UDP (`UDPReceiver.java` & `UDPSender.java`):**
   - `UDPReceiver` binds explicitly to port `5001` (`new DatagramSocket(5001)`) and blocks at `socket.receive(packet)` with a `1024`-byte buffer.
   - Notice `new String(packet.getData(), 0, packet.getLength())`: `packet.getLength()` ensures we only convert the actual received bytes (`21` bytes for `"Hello from UDP Client"`), not the remaining `1003` empty zero bytes in `buffer`.
   - `UDPSender` uses `new DatagramSocket()` with **no port argument**, letting the OS assign a temporary **ephemeral source port** automatically, while addressing the packet to `InetAddress.getByName("localhost")` and port `5001`.

#### B. Wireshark Capture Filters vs Display Filters & `tshark_filters.txt`
- **Capture Filter (BPF syntax, set *before* starting capture):** Drops packets before saving them to RAM/disk (e.g., `tcp port 5000` or `udp port 5001`).
- **Display Filter (Wireshark toolbar, set *during/after* capture):** Keeps all captured packets safe, only hiding what doesn't match. From `tshark_filters.txt`:
  - `eth.type == 0x0800 && tcp` — Shows only IPv4 frames carrying TCP.
  - `tcp.port == 5000` — Shows every TCP packet whose source **or** destination port is `5000`.
  - `udp.port == 5001` — Shows every UDP packet involving port `5001`.
  - `tcp.flags.syn == 1` — Isolates TCP packets with the `SYN` flag set (both initial `SYN` and `SYN, ACK`).
- **TShark CLI commands in `tshark_filters.txt`:**
  ```powershell
  tshark -r capture.pcapng -Y "eth.type == 0x0800 && tcp" -T fields -e frame.number -e ip.src -e ip.dst -e tcp.srcport -e tcp.dstport -e tcp.flags
  tshark -r capture.pcapng -Y "udp" -T fields -e frame.number -e ip.src -e ip.dst -e udp.srcport -e udp.dstport -e udp.length
  ```
  - `-r capture.pcapng`: Read from saved capture file.
  - `-Y "..."`: Apply a Wireshark **display filter**.
  - `-T fields`: Output plain tab-separated columns instead of full packet trees.
  - `-e <field>`: Extract exact protocol fields (e.g., `ip.src`, `tcp.flags`, `udp.length`).

---

### 4. Step-by-Step Code & Packet Walkthrough

#### Flow 1: TCP Session (`TCPServer` <-> `TCPClient` on Port `5000`)
1. `java TCPServer` binds `5000` and waits at `server.accept()`.
2. `java TCPClient` connects to `localhost:5000` -> Wireshark captures **3 handshake frames**:
   - Client → Server: `[SYN]`
   - Server → Client: `[SYN, ACK]`
   - Client → Server: `[ACK]`
3. `TCPClient` calls `out.println("Hello from TCP Client")` -> Wireshark captures `[PSH, ACK]` carrying the payload bytes, followed by Server's `[ACK]`.
4. `TCPServer` prints `Client: Hello from TCP Client` via `in.readLine()`.
5. Both `try`-with-resources blocks exit -> sockets close -> Wireshark captures `[FIN, ACK]` / `[ACK]` connection teardown packets.

#### Flow 2: UDP Datagram (`UDPSender` -> `UDPReceiver` on Port `5001`)
1. `java UDPReceiver` binds port `5001` and blocks at `socket.receive(packet)`.
2. `java UDPSender` constructs `"Hello from UDP Client".getBytes()` (`21` bytes) inside a `DatagramPacket` addressed to `localhost:5001` and calls `socket.send(packet)`.
3. Wireshark captures **1 single UDP frame** (`UDP Length = 8 + 21 = 29 bytes`, `Protocol = 17`), with **zero handshake** and **zero teardown** packets.
4. `UDPReceiver` prints `Received: Hello from UDP Client` and exits.

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Modification Recipes
1. **Change the TCP or UDP port (e.g., `5000` -> `6000`):**
   - Update `new ServerSocket(6000)` in `TCPServer.java` and `new Socket("localhost", 6000)` in `TCPClient.java` (both must match!), then change the Wireshark filter to `tcp.port == 6000`.
2. **Send multiple lines in TCP instead of closing after one message:**
   - In `TCPServer.java`, wrap `in.readLine()` in `String line; while ((line = in.readLine()) != null) { System.out.println("Client: " + line); }`. In `TCPClient.java`, call `out.println(...)` multiple times before exiting the `try` block.
3. **Filter only TCP data packets (hide handshake/teardown) in Wireshark:**
   - Use the display filter `tcp.port == 5000 && tcp.flags.push == 1` (or `tcp.len > 0`) to see only packets actually carrying payload text.
4. **Extract the UDP payload bytes or IP TTL using `tshark`:**
   - Append `-e ip.ttl -e data.text` (or `-e udp.payload`) to the `tshark` command in `tshark_filters.txt`.

#### Viva Q&A
1. **Q: Why does a simple `"Hello from TCP Client"` generate 7–10 packets in Wireshark while UDP generates only 1?**
   **A:** TCP is connection-oriented, so it sends a 3-way handshake (`SYN`, `SYN-ACK`, `ACK`) before data, an `ACK` for the data segment, and `FIN/ACK` packets to close cleanly. UDP is connectionless and sends the single datagram immediately.
2. **Q: Why is the UDP header always 8 bytes while TCP and IPv4 headers are 20–60 bytes?**
   **A:** UDP only has 4 fixed 2-byte fields (Src Port, Dst Port, Length, Checksum) and no options. IPv4 and TCP have a minimum 20-byte header plus optional extension fields (`IHL` / `Data Offset` > `5`).
3. **Q: What does `Protocol = 6` vs `Protocol = 17` mean in the IPv4 header?**
   **A:** It tells the IPv4 layer which transport protocol owns the payload: `6` is TCP, `17` is UDP (`1` is ICMP).
4. **Q: Why did we capture on "Adapter for loopback traffic" instead of Wi-Fi?**
   **A:** Both programs communicate with `"localhost"` (`127.0.0.1`), which stays inside the OS loopback interface and never leaves the physical Wi-Fi card.
5. **Q: What is the difference between `eth.type == 0x0800 && tcp` and `tcp.port == 5000`?**
   **A:** `eth.type == 0x0800 && tcp` shows *all* IPv4 TCP traffic on any port, whereas `tcp.port == 5000` isolates only TCP packets where either the source or destination port is `5000`.
6. **Q: In `UDPReceiver.java`, why do we pass `packet.getLength()` to `new String(...)` instead of using the whole `1024`-byte `buffer`?**
   **A:** Because `buffer` has `1024` slots, and unused trailing slots contain `\0` (null bytes). `packet.getLength()` tells us the exact size of the incoming message.
7. **Q: What is the difference between a Capture Filter and a Display Filter in Wireshark?**
   **A:** A capture filter is applied *during* packet recording and discards non-matching packets permanently; a display filter only changes what is *shown* on screen without deleting anything from the capture.
