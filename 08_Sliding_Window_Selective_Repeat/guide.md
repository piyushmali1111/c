# Experiment 8: Sliding Window Protocol — Selective Repeat (SR)

## Objective
Implement Selective Repeat Sliding Window Protocol ($W = 2^{i-1}$) with out-of-order receiver buffering and single-frame selective retransmission over UDP sockets in Java.

## Java Code
- [SRSender.java](SRSender.java)
- [SRReceiver.java](SRReceiver.java)

### Run in VS Code Terminal
```powershell
javac SRSender.java SRReceiver.java
# Terminal 1 (Receiver):
java SRReceiver
# Terminal 2 (Sender):
java SRSender
```

---

## Connections, Required Components & Setup

| Component / Node | Role | Protocol | Address : Port | Interface |
| :--- | :--- | :--- | :--- | :--- |
| **JDK 8+** | Compiles & runs Java peers | — | — | VS Code Terminal |
| `SRReceiver` | UDP Receiver ($W_r = W$) | `UDP` | `127.0.0.1:9002` | Npcap Loopback Adapter |
| `SRSender` | UDP Sender ($W = 2^{i-1}$) | `UDP` | Ephemeral $\rightarrow$ `9002` | Npcap Loopback Adapter |
| **Wireshark + Npcap** | Packet capture | — | Filter: `udp.port == 9002` | Adapter for loopback traffic |

---

## Wireshark Analysis
- **Display Filter:** `udp.port == 9002` (or `udp.port == 5000` in reference capture)
- **Protocol Behavior:** Out-of-order frames are buffered and receive individual selective ACKs (`ACK 3`), and only the single timed-out frame (`Frame 2`) is retransmitted.

![Wireshark Capture - Selective Repeat UDP Stream](sr_wireshark.png)


---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Code Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Think back to our book-reading analogy from Go-Back-N, except now your friend brings a **numbered sticky-note organizer (`packetBuffer`)**:
- You send **4 pages in a row** (`Window Size W = 4`: Pages 0, 1, 2, 3).
- Suppose **Page 2 gets lost**, while Page 3 arrives cleanly.
- Unlike Go-Back-N (which threw Page 3 in the trash!), your friend in **Selective Repeat** says: *"Got Page 3! Let me park it safely in slot #3 of my organizer and send back `ACK:3`!"*
- Your friend holds Page 3 in the buffer (not yet reading it aloud to the application, because Page 2 is still missing!).
- Meanwhile, **each page has its own stopwatch** on your desk (`sendTimestamps[f]`). Pages 0, 1, and 3 stop their stopwatches when their ACKs arrive. Only **Page 2's stopwatch** hits `2500 ms`!
- So you resend **ONLY Page 2**—never touching Page 3 again! The instant Page 2 arrives, your friend delivers Page 2 **and** pulls buffered Page 3 out of the organizer to deliver `2, 3` in exact order!

---

### 2. Beginner's Glossary (Every Term & Acronym Decoded)
- **Selective Repeat (SR):** A sliding window protocol where **both** sender and receiver maintain a window of size $W = 2^{i-1}$, the receiver buffers out-of-order frames, and the sender retransmits **only** individual lost/timed-out frames.
- **Window Size ($W = 2^{i-1}$):** With $i$ sequence bits (`0 .. 2^i - 1`), SR restricts both sender and receiver windows to at most half the sequence space ($2^{i-1}$).
  - Why half? Because the receiver advances its window *as soon as* in-order frames arrive—so if $W > 2^{i-1}$, the receiver's new window could overlap the sender's old unacknowledged window (if ACKs were lost), causing a new packet to be mistaken for a retransmission!
  - Example: for $i = 3$, $2^3 = 8$ sequence numbers, and $W = 2^{3-1} = 4$.
- **Selective ACK (`ACK:seqNum`):** Unlike GBN's cumulative ACK, an SR ACK confirms **only that specific frame `seqNum`**, regardless of whether earlier frames arrived yet.
- **Per-Frame Timer (`sendTimestamps[f]`):** An independent timestamp recorded for every sent frame `f` so only timed-out frames are retransmitted.
- **Out-of-Order Buffer (`Map<Integer, String> packetBuffer`):** Temporary key-value storage at `SRReceiver` holding frames (`seqNum > rcvBase`) that arrived early until the missing gap at `rcvBase` is filled.
- **`rcvBase`:** The lowest sequence number the receiver has **not yet delivered** to the application.
- **In-Order Application Delivery:** Pulling contiguous frames `rcvBase`, `rcvBase + 1`, ... out of `packetBuffer` in strict sequence once a missing frame arrives.

---

### 3. Language Basics Used Here (`Java` in `SRSender.java` & `SRReceiver.java`)
Every Java construct used in [SRSender.java](SRSender.java) and [SRReceiver.java](SRReceiver.java):

- **`boolean[] acked`, `boolean[] sent`, `long[] sendTimestamps`:**
  - Arrays of length `totalFrames` (all initialized to `false` / `0` by Java).
  - `sent[f]` prevents sending frame `f` twice during the normal pipeline loop.
  - `acked[f]` records whether `ACK:f` arrived (even out of order!).
  - `sendTimestamps[f]` stores `System.currentTimeMillis()` (current wall-clock time in milliseconds) when frame `f` was sent/retransmitted.
- **`socket.setSoTimeout(200);` (Non-blocking-style Polling):**
  - Instead of sleeping for the full `2500 ms` inside `socket.receive()`, `SRSender` wakes up every `200 ms` (`SocketTimeoutException` is caught and ignored!) so it can run the `for` loop checking `now - sendTimestamps[f] > TIMEOUT_MS` across all unacked frames in the window.
- **`Map<Integer, String> packetBuffer = new HashMap<>();`:**
  - A hash map (dictionary) mapping an integer key (`seqNum`) to a string value (`data`).
  - `packetBuffer.containsKey(seqNum)`: checks if that sequence number is already stored.
  - `packetBuffer.put(seqNum, data)`: saves an out-of-order frame in memory.
  - `packetBuffer.remove(rcvBase)`: retrieves and deletes frame `rcvBase` once it is ready for in-order delivery.
- **`private static final int WINDOW_SIZE = 4;`:** Receiver's buffer window capacity in `SRReceiver.java` (matching default `i = 3` $\Rightarrow W = 2^{3-1} = 4$ in `SRSender.java`).
- **UDP Socket & Packet Parsing:** Uses UDP port `9002` (`127.0.0.1:9002`) with `"SEQ:<n>|DATA:<payload>"` and `"ACK:<n>"` parsed via `indexOf` and `substring`, just like Experiment 7.

---

### 4. Step-by-Step Code Logic & Worked Dry-Run Example

#### How `SRSender` & `SRReceiver` Work Together
1. **Sender Setup (`SRSender.java` lines 23–75):** Reads `iBit` (default `3` $\rightarrow$ `windowSize = 4`), `totalFrames` (default `8`), and payloads; sets `socket.setSoTimeout(200)`.
2. **Sender Main Loop (`while (base < totalFrames)`, lines 86–146):**
   - **Send Window:** Sends every unsent frame in `[base, base + windowSize - 1]`, setting `sent[nextSeq] = true` and `sendTimestamps[nextSeq] = System.currentTimeMillis()`.
   - **Receive Selective ACK:** On `"ACK:ackSeq"`, marks `acked[ackSeq] = true`, then runs `while (base < totalFrames && acked[base]) base++;` to slide `base` past all contiguous ACKed frames.
   - **Per-Frame Timeout Check:** Loops `f` from `base` up to `base + windowSize - 1`. If `sent[f] && !acked[f] && (now - sendTimestamps[f] > 2500)`, retransmits **ONLY Frame `f`** and resets `sendTimestamps[f]`.
3. **Receiver Logic (`SRReceiver.java` lines 27–85):**
   - **Simulated Drop (lines 52–56):** Drops Frame `2` the very first time (`seqNum == 2 && !simulatedLossDone`) without sending an ACK.
   - **Selective ACK (lines 59–63):** For every other frame, immediately sends `"ACK:" + seqNum`.
   - **Buffer & Deliver (lines 66–83):**
     - If `seqNum` is inside `[rcvBase, rcvBase + WINDOW_SIZE - 1]`, stores it in `packetBuffer` (if not already there) and runs `while (packetBuffer.containsKey(rcvBase))` to deliver contiguous frames to the application and advance `rcvBase++`.
     - If `seqNum < rcvBase`, logs duplicate (already delivered, re-ACK already sent).
     - If `seqNum >= rcvBase + WINDOW_SIZE`, logs beyond receiver window.

#### Concrete Worked Trace (`i = 3` $\rightarrow$ `W = 4`, `totalFrames = 6`: Frames `0..5`)
| Step | Sender State | Network / Action | Receiver (`rcvBase`, `packetBuffer`) | Outcome |
| :--- | :--- | :--- | :--- | :--- |
| 1 | Window `[0..3]` | Sends Frames `0, 1, 2, 3` | `rcvBase = 0`, `{}` | Accepts `0` (`ACK:0`, delivers `0`, `rcvBase=1`); accepts `1` (`ACK:1`, delivers `1`, `rcvBase=2`); **DROPS `2`** (`simulatedLossDone=true`); accepts `3` (`ACK:3`, **buffers `{3}`**, `rcvBase` stays `2`!). |
| 2 | `acked=[T,T,F,T,F,F]` | Receives `ACK:0`, `ACK:1`, `ACK:3` | `rcvBase = 2`, `{3}` | `base` slides past `0, 1` $\rightarrow$ **`base = 2`** (stops at unacked `2`!). |
| 3 | Window `[2..5]` | Sends new Frames `4, 5` | `rcvBase = 2`, `{3}` | Receiver sends `ACK:4`, `ACK:5` and **buffers `{3, 4, 5}`** (`rcvBase` still `2`). |
| 4 | `acked=[T,T,F,T,T,T]` | Receives `ACK:4`, `ACK:5` | `rcvBase = 2`, `{3,4,5}` | `base` still stuck at `2` because `acked[2] == false`. |
| 5 | `now - ts[2] > 2500` | **Frame 2 Timeout!** Resends **ONLY Frame 2** | `rcvBase = 2`, `{3,4,5}` | Receiver gets `2`, sends `ACK:2`, puts `2` into buffer $\rightarrow$ `while` loop delivers **`2, 3, 4, 5` in order**! `rcvBase` jumps to `6`! |
| 6 | Receives `ACK:2` | `acked[2] = true` | `rcvBase = 6`, `{}` | `base` slides past `2, 3, 4, 5` $\rightarrow$ `base = 6 == totalFrames`! Sends `"END"`. |

Notice the huge contrast with GBN: Frames `3, 4, 5` were **never retransmitted**—only Frame `2` was re-sent!

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Code Modification Recipes
1. **Sync `SRReceiver`'s window size if you change `iBit` in `SRSender` (e.g., `i = 4` $\rightarrow$ `W = 8`):**
   - `SRReceiver.java` line 12 hardcodes `private static final int WINDOW_SIZE = 4;`. Update it to `8` (or read `WINDOW_SIZE` via `Scanner` at startup) so `SRReceiver` doesn't discard frames `4..7` as "beyond receiver window"!
2. **Test dropping a different frame (or multiple frames) to prove selective retransmission:**
   - In `SRReceiver.java` line 52, change `if (seqNum == 2 && !simulatedLossDone)` to drop e.g. frames `1` and `4` (using two boolean flags) and watch `SRSender` retransmit only frames `1` and `4` independently.
3. **Avoid sending an ACK for frames strictly beyond the receiver window:**
   - Currently `SRReceiver.java` lines 59–62 send `ACK:seqNum` *before* checking `if (seqNum >= rcvBase && seqNum < rcvBase + WINDOW_SIZE)`. Moving the `ACK` sending inside the `if (seqNum < rcvBase + WINDOW_SIZE)` branches makes `SRReceiver` strictly ignore frames past `rcvBase + WINDOW_SIZE - 1`.
4. **Change UDP port or per-frame timeout:**
   - Port `9002`: `SRSender.RECEIVER_PORT` (line 11) and `SRReceiver.PORT` (line 11).
   - Frame timeout `2500` ms: `SRSender.TIMEOUT_MS` (line 12).

#### Crisp Viva Questions & Answers
1. **Why is the window size in Selective Repeat $W = 2^{i-1}$ instead of $2^i - 1$ (like GBN)?**
   - Because in SR, the receiver advances its window immediately as frames are buffered/delivered. If $W > 2^{i-1}$ (for example $i=2, W=3$, sequence space `0,1,2,3`), the receiver's slid window `[3, 0, 1]` overlaps the sender's unacknowledged window `[0, 1, 2]`: if all ACKs for `0, 1, 2` were lost, the receiver couldn't tell if an arriving `0` is a **retransmitted old `0`** or a **new `0`**. Limiting $W \le 2^{i-1}$ makes the two windows completely disjoint.
2. **Why does `SRSender` call `socket.setSoTimeout(200)` when `TIMEOUT_MS` is `2500`?**
   - Java's `socket.receive()` blocks until a packet arrives or the socket timeout expires. A short `200 ms` poll lets the sender wake up frequently to check `sendTimestamps[f]` for *all* in-flight frames in software, instead of getting stuck for `2500 ms` waiting on one `receive()` call.
3. **What happens if `Frame 3` arrives before `Frame 2` at `SRReceiver`?**
   - `SRReceiver` sends `ACK:3` immediately and stores `Frame 3` in `packetBuffer`. It does **not** deliver `Frame 3` to the application yet (`rcvBase` stays `2`)—it waits until `Frame 2` arrives, then delivers `2` and `3` in order.
4. **Why does `SRReceiver` still send an ACK when `seqNum < rcvBase` (duplicate frame)?**
   - Because if `ACK:seqNum` was lost on the return trip, the sender will keep timing out and resending `seqNum`. Sending the re-ACK lets the sender mark `acked[seqNum] = true` and slide its `base` forward.
5. **What is the trade-off between Go-Back-N and Selective Repeat?**
   - **Go-Back-N** keeps the receiver dead simple ($W_r = 1$, no buffer, 1 timer at sender) but wastes bandwidth resending good frames when one packet drops. **Selective Repeat** saves bandwidth by retransmitting only the lost packet, at the cost of receiver buffering (`HashMap` / slots) and per-frame timers at the sender.
6. **In `SRSender`, when does `base` slide forward?**
   - Only while `acked[base]` is `true` (`while (base < totalFrames && acked[base]) base++;`). Even if Frames `3, 4, 5` are ACKed, `base` remains at `2` until `ACK:2` arrives—at which point `base` jumps all the way to `6` in one burst!
