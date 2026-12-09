# Experiment 6: Sliding Window Protocol — One-Bit ARQ (Stop-and-Wait)

## Objective
Implement One-Bit Sliding Window ARQ (Stop-and-Wait) over UDP sockets in Java and inspect alternating sequence numbers (`0, 1, 0, 1...`) and timeout retransmissions in Wireshark.

## Java Code
- [OneBitARQSender.java](OneBitARQSender.java)
- [OneBitARQReceiver.java](OneBitARQReceiver.java)

### Run in VS Code Terminal
```powershell
javac OneBitARQSender.java OneBitARQReceiver.java
# Terminal 1 (Receiver):
java OneBitARQReceiver
# Terminal 2 (Sender):
java OneBitARQSender
```

---

## Connections, Required Components & Setup

| Component / Node | Role | Protocol | Address : Port | Interface |
| :--- | :--- | :--- | :--- | :--- |
| **JDK 8+** | Compiles & runs Java peers | — | — | VS Code Terminal |
| `OneBitARQReceiver` | UDP Receiver | `UDP` | `127.0.0.1:9000` | Npcap Loopback Adapter |
| `OneBitARQSender` | UDP Sender | `UDP` | Ephemeral $\rightarrow$ `9000` | Npcap Loopback Adapter |
| **Wireshark + Npcap** | Packet capture | — | Filter: `udp.port == 9000` | Adapter for loopback traffic |

---

## Wireshark Analysis
- **Display Filter:** `udp.port == 9000` (or `udp.port == 5000` in reference capture)
- **Window Size:** $W = 2^1 - 1 = 1$. Only one unacknowledged frame is in flight at a time, with sequence bits alternating `0` $\leftrightarrow$ `1`.

![Wireshark Capture - 1-Bit ARQ Stop-and-Wait](one_bit_arq_wireshark.png)


---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Code Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Imagine two friends passing handwritten notes across a crowded room using a courier who sometimes drops envelopes:
- **Stop-and-Wait (1-Bit ARQ)** is the most cautious rule possible: you send **Page 0**, then **sit completely idle** waiting for your friend to yell back *"Got Page 0!"* (`ACK 0`).
- Only after hearing `ACK 0` do you send **Page 1**, then wait for *"Got Page 1!"* (`ACK 1`).
- If you hear **nothing for 10 seconds** (maybe your page—or your friend's receipt—got lost), your timer rings (`SocketTimeoutException`) and you **send that same page again**!
- Why alternate between `0` and `1`? So if `ACK 0` got lost and you resend `Page 0`, your friend recognizes *"Hey, I already got `0`—this is a duplicate, don't save it twice, just resend `ACK 0`!"*

Because only **1 frame is in flight at a time**, its window size is $W = 1$, and a single bit (`0` or `1`) is all we need for sequence numbers ($W = 2^1 - 1 = 1$).

---

### 2. Beginner's Glossary (Every Term & Acronym Decoded)
- **ARQ (Automatic Repeat reQuest):** An error-control strategy where the sender automatically retransmits lost/unacknowledged data using acknowledgements and timeouts.
- **Stop-and-Wait / 1-Bit Sliding Window:** A protocol with sender window size $W = 2^1 - 1 = 1$. The sender transmits 1 frame and stops until its ACK arrives.
- **Sequence Number (`seq`, `0` or `1`):** A 1-bit label attached to each frame (`seq = 1 - seq` flips `0` $\leftrightarrow$ `1`) to distinguish a **new** frame from a **retransmitted duplicate**.
- **ACK (Acknowledgement):** A short control reply (`"ACK 0"` or `"ACK 1"`) sent back by the receiver confirming it received the frame.
- **Timeout (`setSoTimeout(10000)`):** The maximum time (`10,000 ms = 10 seconds`) the sender waits for an ACK before assuming the packet/ACK was lost and resending.
- **Duplicate Frame:** A frame arriving with a sequence number the receiver already accepted (`seq != expectedSeq`) because the earlier ACK was lost or delayed.
- **UDP (`DatagramSocket` / `DatagramPacket`):** A lightweight, connectionless transport protocol. Unlike TCP (which silently handles reliability itself), UDP sends raw datagrams that can arrive out of order or be dropped—making it ideal for implementing our *own* reliability rules (ARQ) on top! *(In contrast, TCP uses `ServerSocket` and `Socket` with `DataInputStream`/`DataOutputStream`.)*
- **Ephemeral Port:** A temporary random port automatically assigned by the OS to `OneBitARQSender` when calling `new DatagramSocket()`, whereas `OneBitARQReceiver` explicitly binds to port `9000`.

---

### 3. Language Basics Used Here (`Java` in `OneBitARQSender.java` & `OneBitARQReceiver.java`)
Every Java class and syntax piece used in [OneBitARQSender.java](OneBitARQSender.java) and [OneBitARQReceiver.java](OneBitARQReceiver.java):

- **`import java.net.*;` and `java.util.Scanner;`:** Loads Java's networking classes (`DatagramSocket`, `DatagramPacket`, `InetAddress`, `SocketTimeoutException`) and `Scanner` for reading keyboard input.
- **`try (Scanner sc = ...; DatagramSocket socket = ...) { ... }`:** **Try-with-resources** automatically closes the keyboard `Scanner` and network `DatagramSocket` when the block finishes or crashes.
- **`DatagramSocket`:**
  - `new DatagramSocket(9000)` (Receiver) opens UDP port `9000` to listen for incoming packets.
  - `new DatagramSocket()` (Sender) opens any available outgoing UDP port.
  - `socket.setSoTimeout(10000)` sets a 10-second receive limit; if `socket.receive(...)` gets nothing in 10 seconds, Java throws `SocketTimeoutException`.
- **`DatagramPacket` & `byte[] buffer = new byte[1024];`:**
  - UDP sends/receives raw `byte[]` arrays wrapped in a `DatagramPacket` envelope.
  - Sending: `new DatagramPacket(data, data.length, ip, 9000)` attaches destination IP (`localhost`) and port (`9000`).
  - Receiving: `new DatagramPacket(buffer, buffer.length)` fills `buffer` when a packet arrives; `packet.getAddress()` and `packet.getPort()` tell the receiver *where* to send the ACK back!
- **String & Byte Conversion:**
  - `msg.getBytes()` converts a Java `String` into bytes for sending.
  - `new String(packet.getData(), 0, packet.getLength()).trim()` converts only the exact received byte count back into a clean `String`.
  - `msg.split(" ", 2)` splits `"0 hello world"` into **at most 2 pieces** (`parts[0] = "0"`, `parts[1] = "hello world"`), keeping spaces inside the message intact!
- **`Integer.parseInt(parts[0])`:** Converts text `"0"` or `"1"` into an integer `0` or `1`.
- **`try { ... } catch (SocketTimeoutException e) { ... }`:** Catches the timeout error cleanly without crashing, allowing the `while (!acked)` loop to resend the frame.

---

### 4. Step-by-Step Code Logic & Worked Dry-Run Example

#### How Both Programs Work Together
1. **Receiver (`OneBitARQReceiver.java`) starts first** on UDP port `9000` with `expectedSeq = 0` and `count = 0`.
2. **Sender (`OneBitARQSender.java`)** collects `n` frame strings into `String[] frames`, sets `setSoTimeout(10000)`, and starts at `seq = 0`.
3. **Send & Wait Loop:** For each frame `i`, Sender builds `"seq frames[i]"`, sends it to `localhost:9000`, and enters `while (!acked)`:
   - Calls `socket.receive(ackPacket)`.
   - If `"ACK " + seq` arrives: sets `acked = true`, toggles `seq = 1 - seq`, and moves to frame `i + 1`.
   - If a wrong/duplicate ACK arrives: prints a warning and stays in `while (!acked)` waiting again.
   - If 10 seconds pass with no reply: catches `SocketTimeoutException` and loops around to retransmit the same frame!
4. **Receiver Interactive Simulation:**
   - If `msg.equals("END")`: prints `count` and exits.
   - If `seq == expectedSeq`: asks the user to type `0`, `1` (or `ACK 0`/`ACK 1`), or press `Enter` to simulate a dropped ACK:
     - Typing matching `ackSeq == expectedSeq` sends `"ACK " + ackSeq`, increments `count++`, and flips `expectedSeq = 1 - expectedSeq`.
     - Typing a mismatched ACK sends it without advancing `expectedSeq`.
     - Pressing `Enter` sends nothing (simulating loss $\rightarrow$ Sender times out after 10s).
   - If `seq != expectedSeq` (retransmitted duplicate after a lost ACK): **automatically** replies `"ACK " + seq` without prompting so Sender can finally advance!
5. **Teardown:** After all `n` frames are ACKed, Sender sends `"END"`.

#### Concrete Worked Trace (2 Frames: `"Hi"`, `"Bye"`, with ACK 0 dropped once)
| Step | Sender (`seq`) | Network Event | Receiver (`expectedSeq`) | Result |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `seq = 0` | Sends `"0 Hi"` $\rightarrow$ | Receives `0 == expectedSeq (0)` | Prompts user for ACK |
| 2 | Waiting (10s timer) | *(User presses Enter: ACK dropped!)* | `expectedSeq` stays `0` (no ACK sent) | Silence on wire |
| 3 | **10s Timeout!** | `SocketTimeoutException` caught | `expectedSeq` still `0` | Sender retransmits `"0 Hi"` |
| 4 | Waiting | Sends `"0 Hi"` $\rightarrow$ | `0 == expectedSeq (0)` $\rightarrow$ User types `0` | Sends `"ACK 0"`, `count=1`, `expectedSeq=1` |
| 5 | Receives `"ACK 0"` | Matches `seq=0`! | `expectedSeq = 1` | `acked=true`, `seq` flips to `1` |
| 6 | `seq = 1` | Sends `"1 Bye"` $\rightarrow$ | `1 == expectedSeq (1)` $\rightarrow$ User types `1` | Sends `"ACK 1"`, `count=2`, `expectedSeq=0` |
| 7 | Receives `"ACK 1"` | Matches `seq=1`! | `expectedSeq = 0` | `acked=true`, `seq` flips to `0` |
| 8 | Done | Sends `"END"` $\rightarrow$ | Prints `Total frames delivered: 2` | Both exit cleanly |

*(Note: If you simulated a **corrupted/delayed ACK** scenario where the receiver *did* accept frame `0` and flip `expectedSeq` to `1`, a duplicate `"0 Hi"` arriving later triggers the `else` branch at line 53 and receives an automatic `"ACK 0"`!)*

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Code Modification Recipes
1. **Reduce or increase the timeout (e.g., from 10s to 3s):**
   - In `OneBitARQSender.java` line 19, change `socket.setSoTimeout(10000);` to `socket.setSoTimeout(3000);` (and update the console text on lines 32 and 50).
2. **Change the UDP port from `9000` to `5000` (e.g., to match the reference capture):**
   - Change `9000` in **three** places: `OneBitARQReceiver.java` line 7 (`new DatagramSocket(5000)`), and `OneBitARQSender.java` lines 27 and 56.
3. **Make the receiver automatic (no manual typing) with a random or fixed drop on Frame 1:**
   - Replace the `Scanner` prompt inside `OneBitARQReceiver.java` lines 34–52 with a `boolean droppedOnce = false;` check that skips sending `"ACK " + expectedSeq` the first time `count == 0`, then auto-sends `"ACK " + expectedSeq` normally afterwards.
4. **Prevent duplicate timeout countdowns when an unexpected ACK arrives:**
   - Notice in `OneBitARQSender.java` lines 46–48 that receiving a mismatched ACK restarts `while (!acked)`, resetting the 10-second `socket.receive(...)` wait. You can track elapsed time via `System.currentTimeMillis()` if strict total timeout is needed.

#### Crisp Viva Questions & Answers
1. **Why is Stop-and-Wait also called 1-Bit Sliding Window ARQ?**
   - Because with $i = 1$ sequence bit, the maximum sliding window size is $W = 2^1 - 1 = 1$, meaning at most one unacknowledged frame can be in flight at any instant.
2. **Why do we need `seq` (`0` and `1`) at all if only one frame is sent at a time?**
   - Without `seq`, if an ACK gets lost and the sender retransmits Frame 1, the receiver wouldn't know whether the incoming packet is a **retransmission of Frame 1** or a **brand-new Frame 2**, causing silent data duplication!
3. **Why can't Stop-and-Wait achieve 100% link utilization on high-latency links?**
   - The sender spends most of its time sitting idle waiting for a full Round-Trip Time (RTT) after every single frame. Utilization is $\approx \frac{T_{trans}}{T_{trans} + 2 \cdot T_{prop}}$, which drops sharply when propagation delay is large.
4. **Why did we use `DatagramSocket` (UDP) instead of `Socket`/`ServerSocket` (TCP) here?**
   - TCP already implements its own sliding window, sequence numbers, and ACKs inside the OS kernel, hiding the mechanics. UDP gives raw packet delivery so our Java code explicitly implements sequence bits, timeouts, and retransmissions—and Wireshark clearly shows each frame and ACK.
5. **What happens in `OneBitARQReceiver` if the user enters `ACK 1` when `expectedSeq` is `0`?**
   - Line 41 still sends `"ACK 1"` over UDP, but `if (ackSeq == expectedSeq)` is false, so `count` and `expectedSeq` do not advance. Meanwhile, `OneBitARQSender` sees `"ACK 1"` instead of `"ACK 0"`, prints `Received unexpected or duplicate`, and keeps waiting/retrying Frame `0`.
6. **How does Stop-and-Wait compare to Go-Back-N and Selective Repeat?**
   - **Stop-and-Wait ($W=1$):** Simplest, zero out-of-order buffering, lowest throughput.
   - **Go-Back-N ($W=2^i-1$):** Pipelines multiple frames, discards out-of-order frames, resends the whole window on loss.
   - **Selective Repeat ($W=2^{i-1}$):** Pipelines frames, buffers out-of-order frames at receiver, resends *only* the lost frame.
