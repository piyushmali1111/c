# Experiment 7: Sliding Window Protocol — Go-Back-N (GBN)

## Objective
Implement Go-Back-N Sliding Window Protocol ($W = 2^i - 1$) over UDP sockets in Java and inspect pipelined frames, out-of-order discards, and cumulative ACKs in Wireshark.

## Java Code
This experiment includes **two Java files** (Sender and Receiver):
- [GBNSender.java](GBNSender.java)
- [GBNReceiver.java](GBNReceiver.java)

### Run in VS Code Terminal
```powershell
javac GBNSender.java GBNReceiver.java
# Terminal 1 (Receiver):
java GBNReceiver
# Terminal 2 (Sender):
java GBNSender
```

---

## Connections, Required Components & Setup

| Component / Node | Role | Protocol | Address : Port | Interface |
| :--- | :--- | :--- | :--- | :--- |
| **JDK 8+** | Compiles & runs Java peers | — | — | VS Code Terminal |
| `GBNReceiver` | UDP Receiver ($W_r = 1$) | `UDP` | `127.0.0.1:9001` | Npcap Loopback Adapter |
| `GBNSender` | UDP Sender ($W = 2^i - 1$) | `UDP` | Ephemeral $\rightarrow$ `9001` | Npcap Loopback Adapter |
| **Wireshark + Npcap** | Packet capture | — | Filter: `udp.port == 9001` | Adapter for loopback traffic |

---

## Wireshark Analysis
- **Display Filter:** `udp.port == 9001` (or `udp.port == 5000` in reference capture)
- **Protocol Behavior:** Up to $W = 2^i - 1$ frames are sent back-to-back. Out-of-order arrivals are discarded and trigger duplicate cumulative ACKs until sender timeout rolls back and retransmits the window from `base`.

![Wireshark Capture - Go-Back-N UDP Stream](gbn_wireshark.png)


---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Code Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Imagine reading a book aloud over a phone call while your friend writes down every page in order:
- Instead of pausing after every single page (Stop-and-Wait), you read **3 pages in a row** (`Window Size N = 3`: Pages 0, 1, 2) without waiting—this is **pipelining**.
- Suppose **Page 2 gets garbled/dropped** on the call, while Pages 3 and 4 arrive clearly.
- Your friend has **no scratchpad to hold Pages 3 and 4 out of order**! So your friend throws away Pages 3 and 4, keeps repeating *"I only have up to Page 1!"* (**Cumulative `ACK:1`**), and refuses anything until Page 2 arrives next.
- When your timer expires without Page 2 being acknowledged, you **rewind the tape back to Page 2** ("Go-Back-N") and re-read **Pages 2, 3, and 4 all over again**!

That is **Go-Back-N (GBN)**: fast pipelined sending, super simple receiver (accepts strictly in-order only, receiver window $W_r = 1$), at the cost of re-sending already-delivered subsequent frames whenever one frame drops.

---

### 2. Beginner's Glossary (Every Term & Acronym Decoded)
- **Pipelining:** Sending multiple frames back-to-back before waiting for their acknowledgements, keeping the communication pipe full.
- **Sliding Window (`[base .. base + windowSize - 1]`):** The range of frame sequence numbers the sender is currently allowed to have in flight (sent but not yet acknowledged). As ACKs arrive, `base` moves forward ("slides").
- **Window Size ($N$ or $W = 2^i - 1$):** Maximum unacknowledged frames allowed in flight, where $i$ is the number of sequence-number bits (e.g., $i=2 \Rightarrow N=3$; $i=3 \Rightarrow N=7$).
  - Why $- 1$ instead of $2^i$? With $i$-bit wrap-around sequence numbers (`0 .. 2^i - 1`), if $W = 2^i$, a sender could send an entire window of $2^i$ frames, lose all ACKs, retransmit them, and the receiver wouldn't know if `Frame 0` is a **brand-new `0`** or a **duplicate old `0`**! Limiting $W \le 2^i - 1$ avoids this ambiguity. *(Note: in `GBNSender.java`, sequence numbers count linearly `0, 1, 2, ...` for readability while `windowSize` uses $2^i - 1$.)*
- **`base`:** The sequence number of the **oldest unacknowledged frame**.
- **`nextSeqNum`:** The sequence number of the **next new frame** to be transmitted.
- **Cumulative ACK (`ACK:k`):** An acknowledgement meaning *"I have received frame `k` and EVERY frame before `k` (`0 .. k`) cleanly!"* When `ACK:k` arrives at the sender, `base` jumps straight to `k + 1`.
- **Receiver Window ($W_r = 1$):** The GBN receiver only expects one exact sequence number (`expectedSeq`) and **discards** any out-of-order frame.
- **Go-Back-N Retransmission:** On timeout (`SocketTimeoutException`), the sender sets `nextSeqNum = base`, resending the entire active window from `base` onwards.

---

### 3. Language Basics Used Here (`Java` in `GBNSender.java` & `GBNReceiver.java`)
Every Java construct used in [GBNSender.java](GBNSender.java) and [GBNReceiver.java](GBNReceiver.java):

- **`private static final int RECEIVER_PORT = 9001;` / `TIMEOUT_MS = 2500;`:** Class-level constants (`final` means unchangeable) shared across `main`.
- **`Math.pow(2, iBit)`:** Computes $2^{iBit}$ as a floating-point `double`, so `(int) Math.pow(2, iBit) - 1` casts (converts) it back to an integer `windowSize`.
- **`Math.min(base + windowSize - 1, totalFrames - 1)`:** Prevents printing a window end index past the last actual frame.
- **`Scanner` & `Integer.parseInt(scanner.nextLine().trim())`:** Reads a line of user input, removes spaces with `.trim()`, and converts text to `int` inside a `try/catch` block so invalid input falls back to safe defaults (`i = 2`, `totalFrames = 8`).
- **`DatagramSocket` & `DatagramPacket`:** Sends/receives UDP datagrams over `127.0.0.1` (loopback) port `9001`, with `socket.setSoTimeout(TIMEOUT_MS)` triggering `SocketTimeoutException` after `2500 ms`.
- **Custom Packet Format (`"SEQ:2|DATA:frame3"`):**
  - Sender builds `"SEQ:" + nextSeqNum + "|DATA:" + framePayloads[nextSeqNum]`.
  - Receiver locates `"|DATA:"` using `rawMessage.indexOf("|DATA:")`:
    - `rawMessage.substring(4, pipeIndex)` slices out the sequence number between `"SEQ:"` and `"|DATA:"`.
    - `rawMessage.substring(pipeIndex + 6)` slices out everything after `"|DATA:"` (length 6) as the payload!
  - Similarly, Sender parses `"ACK:1"` via `ackStr.startsWith("ACK:")` and `Integer.parseInt(ackStr.substring(4))`.

---

### 4. Step-by-Step Code Logic & Worked Dry-Run Example

#### How `GBNSender` & `GBNReceiver` Execute
1. **Configuration (`GBNSender.java` lines 22–63):** User enters `iBit` (default `2` $\rightarrow$ `windowSize = 3`), `totalFrames` (default `8`), and optional custom payloads (or auto `"frame1"`..`"frame8"`).
2. **Sender Window Loop (`GBNSender.java` lines 81–119):**
   - **Send Phase:** While `nextSeqNum < base + windowSize` (and `< totalFrames`), sends `SEQ:nextSeqNum|DATA:...` and increments `nextSeqNum`.
   - **Receive Phase:** Calls `socket.receive(ackPacket)` (2.5s timeout):
     - If `ACK:ackSeq` arrives and `ackSeq >= base`, slides `base = ackSeq + 1`.
     - If `ackSeq < base`, logs `[Duplicate ACK]` and ignores it.
   - **Timeout Phase:** On `SocketTimeoutException`, sets `nextSeqNum = base` so the next loop iteration re-sends `[base .. base + windowSize - 1]`.
3. **Receiver Logic (`GBNReceiver.java` lines 24–80):**
   - **Built-in Simulated Drop (lines 49–53):** The *very first time* `seqNum == 2` arrives (`!simulatedLossDone`), Receiver drops it silently (`simulatedLossDone = true; continue;`) without sending an ACK!
   - **In-order (`seqNum == expectedSeq`):** Accepts frame, sends `"ACK:" + expectedSeq`, and increments `expectedSeq++`.
   - **Out-of-order (`seqNum != expectedSeq`):** Discards the frame and re-sends `"ACK:" + (expectedSeq - 1)` (if `expectedSeq > 0`).

#### Concrete Worked Trace (`i = 2` $\rightarrow$ `N = 3`, `totalFrames = 5`: Frames `0..4`)
| Step | Sender Window | Sender Action | Receiver (`expectedSeq`) | Receiver Action / Reply |
| :--- | :--- | :--- | :--- | :--- |
| 1 | `[0..2]` | Sends Frame `0`, `1`, `2` (`nextSeqNum` $\rightarrow$ `3`) | `expectedSeq = 0` | Accepts `0` (`ACK:0`), accepts `1` (`ACK:1`), **DROPS Frame `2`** (`simulatedLossDone=true`)! `expectedSeq` stays `2`. |
| 2 | `[0..2]` | Receives `ACK:0` $\rightarrow$ `base = 1` | `expectedSeq = 2` | — |
| 3 | `[1..3]` | Sends Frame `3` (`nextSeqNum` $\rightarrow$ `4`) | `expectedSeq = 2` | Sees `3 != 2` $\rightarrow$ **DISCARDS Frame `3`**, re-sends `ACK:1`. |
| 4 | `[1..3]` | Receives `ACK:1` $\rightarrow$ `base = 2` | `expectedSeq = 2` | — |
| 5 | `[2..4]` | Sends Frame `4` (`nextSeqNum` $\rightarrow$ `5`) | `expectedSeq = 2` | Sees `4 != 2` $\rightarrow$ **DISCARDS Frame `4`**, re-sends `ACK:1`. |
| 6 | `[2..4]` | Receives `ACK:1` (`1 < base 2` $\rightarrow$ Duplicate ACK ignored) | `expectedSeq = 2` | — |
| 7 | `[2..4]` | **2500 ms Timeout!** Sets `nextSeqNum = base (2)` | `expectedSeq = 2` | — |
| 8 | `[2..4]` | **Go-Back-N:** Re-sends Frames `2`, `3`, `4`! | `expectedSeq = 2` | Now `simulatedLossDone` is `true`: accepts `2` (`ACK:2`), `3` (`ACK:3`), `4` (`ACK:4`)! |
| 9 | `[5..]` | Slides `base` to `5 == totalFrames` $\rightarrow$ Sends `"END"` | `expectedSeq = 5` | Sends `"ACK:END"`, both exit cleanly! |

Look closely at Step 8: even though Frames `3` and `4` arrived intact the first time in Steps 3 & 5, GBN **threw them away** and forced the sender to retransmit `2, 3, 4`!

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Code Modification Recipes
1. **Change which frame is dropped (or drop multiple frames / disable drop):**
   - In `GBNReceiver.java` line 49, change `if (seqNum == 2 && !simulatedLossDone)` to e.g. `seqNum == 4` (to drop Frame 4), or comment out lines 49–53 to test a 100% lossless run.
2. **Use true modulo-$2^i$ wrapping sequence numbers in display/packets:**
   - Currently `nextSeqNum` runs linearly (`0..totalFrames-1`) for clean array indexing. To display modulo-$2^i$ sequence numbers on the wire, compute `int mod = (int) Math.pow(2, iBit);` and track both packet index and `nextSeqNum % mod` (remembering Receiver must also track `expectedSeq % mod`).
3. **Change the UDP port or timeout:**
   - Port `9001` is defined once in `GBNSender.RECEIVER_PORT` (line 11) and `GBNReceiver.PORT` (line 10).
   - Timeout `2500` ms is `GBNSender.TIMEOUT_MS` (line 12).
4. **Prevent `nextSeqNum` from draining duplicate ACKs slowly:**
   - Notice in `GBNSender.java` lines 96–111, each outer loop receives *one* ACK per iteration; if `base` doesn't advance and `nextSeqNum` is already at `base + windowSize`, it stays waiting for `ACK:2` until the 2500 ms timer fires.

#### Crisp Viva Questions & Answers
1. **Why is the maximum window size in Go-Back-N $2^i - 1$ instead of $2^i$?**
   - With $i$ sequence bits, there are $2^i$ distinct sequence numbers (`0 .. 2^i - 1`). If $W = 2^i$ and all ACKs are lost, the retransmitted `Frame 0` has the exact same sequence number as the next new `Frame 0` the receiver expects, making duplicates indistinguishable from new frames. Using $W \le 2^i - 1$ prevents this wraparound ambiguity.
2. **What is a cumulative acknowledgement, and why does GBN use it?**
   - `ACK:k` confirms every frame up through `k` (`0 .. k`) has been received in order. Even if an earlier ACK (`ACK:0`) is lost, receiving a later `ACK:1` automatically slides `base` past both `0` and `1`.
3. **What does `GBNReceiver` do when an out-of-order frame arrives?**
   - It **discards** the out-of-order frame (`W_r = 1`, no out-of-order buffer) and re-sends the cumulative ACK for the last consecutively accepted frame (`expectedSeq - 1`).
4. **Why is Go-Back-N inefficient on high-error or high-bandwidth-delay links?**
   - Losing a single packet (`Frame 2`) forces the sender to waste bandwidth retransmitting every subsequent packet (`Frame 3, 4, ...`) that already arrived safely at the receiver.
5. **What happens in `GBNSender` when `SocketTimeoutException` is caught?**
   - `nextSeqNum` is reset back to `base` (`nextSeqNum = base`), causing the inner `while` loop on the next iteration to retransmit the entire unacknowledged window `[base .. base + windowSize - 1]`.
6. **Compare Stop-and-Wait, Go-Back-N, and Selective Repeat:**
   - **Stop-and-Wait:** $W_s = 1, W_r = 1$. Sends 1 frame at a time; simple, poor throughput.
   - **Go-Back-N:** $W_s = 2^i - 1, W_r = 1$. Pipelines frames, discards out-of-order frames, resends entire window on timeout.
   - **Selective Repeat:** $W_s = W_r = 2^{i-1}$. Pipelines frames, **buffers** out-of-order frames at receiver, and retransmits **only** the specific timed-out frame.
