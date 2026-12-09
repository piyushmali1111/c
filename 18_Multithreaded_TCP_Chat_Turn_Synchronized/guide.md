# Experiment 18: 3-Client Turn-Synchronized TCP Chat

## Objective
Build a multithreaded, turn-synchronized TCP chat server (`ChatServer.java`) and client (`ChatClient.java`) on port `5000` where **3 clients** take turns replying in strict order (`Client 1 -> Client 2 -> Client 3`), blocking out-of-turn messages with a server error.

## Java Code
- [ChatServer.java](ChatServer.java) — Listens on TCP port `5000`, accepts 3 clients (`Client 1`, `Client 2`, `Client 3`), spawns 3 handler threads sharing a `synchronized` lock, enforces turn order, and broadcasts round summaries.
- [ChatClient.java](ChatClient.java) — Prompts for server IP (`127.0.0.1` on Enter), connects on port `5000`, prints server messages in a background thread, and sends typed lines (`exit` to quit).

---

## How the 3-Client Turn Order Works
1. **Connect 3 Clients:** The server waits until `Client 1`, `Client 2`, and `Client 3` connect, sending `[Server]: You are connected as Client X. (X/3 connected)` to each.
2. **Round Starts (`Round 1`):** `Client 1` receives `[Action]: It is your turn! Enter your message:` while `Client 2` and `Client 3` receive `[Wait]: Please wait for Client 1 to reply...`.
3. **Strict Turn Order (`1 -> 2 -> 3`):**
   - When the active client sends a message, the server broadcasts `[Round <r>] Client <id>: <text>` to all 3 clients and advances the turn to the next client.
   - After `Client 3` replies, the server broadcasts `=== Round <r> Complete ===` with all 3 messages, increments the round counter, and gives the turn back to `Client 1`.
4. **Out-of-Turn Error Demo:** If `Client 2` or `Client 3` sends a message when it is `Client 1`'s turn, the server replies **only** to that client with:
   `[Server Error]: Cannot reply! Client 1 must reply first.`
   and does **not** advance the turn.

---

## Run in VS Code Terminal
```powershell
javac ChatServer.java ChatClient.java

# Terminal 1 (Server):
java ChatServer

# Terminals 2, 3, and 4 (3 Clients - press Enter for 127.0.0.1):
java ChatClient
```

---

## Connections, Required Components & Setup

| Component | Role | Protocol | Address : Port | Interface |
| :--- | :--- | :--- | :--- | :--- |
| **JDK 8+** | Compiles & runs `ChatServer` / `ChatClient` | — | — | VS Code Terminal |
| `ChatServer` | 3-Client Turn-Synchronized Server | `TCP` | `0.0.0.0:5000` | Npcap Loopback / LAN |
| `ChatClient` (x3) | `Client 1`, `Client 2`, `Client 3` | `TCP` | `127.0.0.1:5000` | Npcap Loopback / LAN |
| **Wireshark + Npcap** | Captures TCP chat session | — | Filter: `tcp.port == 5000` | Adapter for loopback traffic |

---

## Wireshark Analysis
- **Display Filter:** `tcp.port == 5000`
- **Observed Traffic:** 3-way handshake (`[SYN]`, `[SYN, ACK]`, `[ACK]`), welcome greetings, turn prompts, client chat messages, and round summaries (`[PSH, ACK]`).

![Wireshark Capture - Multithreaded TCP Chat Session (Course PDF)](tcp_chat_pdf_wireshark.png)

![Wireshark Capture - TCP Chat Broadcast Relay](tcp_chat_wireshark.png)

![Wireshark Capture - Full TCP Chat Session Filter](tcp_chat_full_session_wireshark.png)

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Java/Wireshark Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Imagine a **strictly moderated 3-person conference call** hosted by a chairman (`ChatServer` on TCP port `5000`):
- **Waiting for Everyone (`TOTAL_CLIENTS = 3`):** The meeting doesn't begin until `Client 1`, `Client 2`, and `Client 3` have all dialed in.
- **Passing the Microphone (`currentTurn`):** Only the person holding the microphone (`Client 1 -> Client 2 -> Client 3`) is allowed to speak. If `Client 2` tries to interrupt during `Client 1`'s turn, the moderator scolds `Client 2` privately (`[Server Error]: Cannot reply! Client 1 must reply first.`) and ignores the interruption.
- **Round Recap (`=== Round <r> Complete ===`):** Once `Client 3` finishes, the moderator reads back everyone's answers from that round, starts the next round (`currentRound++`), and hands the microphone back to `Client 1`.

---

### 2. Beginner's Glossary (Every Term & Keyword Decoded)

| Term / Symbol | Plain-English Meaning |
| :--- | :--- |
| **`Thread`** | An independent path of execution inside a Java program (like having 3 assistants handle 3 clients simultaneously). |
| **`Runnable` / Lambda (`() -> ...`)** | The task given to a `Thread` (e.g., `() -> handleClient(id, sock, in)` on the server, and `"Server-Receiver"` on the client). |
| **Race Condition** | A bug where two threads read/modify shared data (`currentTurn`, `roundMessages`) at the exact same instant and corrupt the state. |
| **`synchronized (LOCK)`** | A **mutual exclusion** gate using a shared `Object LOCK = new Object()`. Only **one thread at a time** can enter that block; others wait briefly in line. |
| **Critical Section** | The protected code block inside `synchronized (LOCK)` where `currentTurn`, `currentRound`, `roundMessages`, `sockets`, and `writers` are updated. |
| **`setReuseAddress(true)`** | Allows `ServerSocket` to immediately re-bind port `5000` after restarting, even if old TCP sockets are still in `TIME_WAIT`. |
| **`PrintWriter(..., true, UTF_8)`** | Text writer with `autoFlush = true` and UTF-8 encoding so every `println(...)` sends over the TCP socket immediately. |
| **`BufferedReader.readLine()`** | Blocking call that waits until a full `\n`-terminated line arrives (or returns `null` when the remote side closes the socket). |
| **`t.join()` / `receiver.join(1000)`** | Makes the `main` thread wait until worker threads finish (or up to `1000` ms on the client) before exiting. |
| **Broadcast vs Unicast** | `broadcastAll(msg)` sends a message to all 3 `writers[]`; `sendToClient(id, msg)` sends privately to one client (e.g., `[Server Error]` or `[Action]`). |

---

### 3. Java & Concurrency Crash Course for This Lab

1. **Why do we need 3 threads in `ChatServer.java` AND 2 threads in `ChatClient.java`?**
   - On **`ChatServer`**, `in.readLine()` **blocks** (freezes the thread) until that specific client presses Enter. If one thread tried to read `Client 1`, `Client 2`, and `Client 3` sequentially, `Client 2` couldn't even trigger a `[TURN VIOLATION]` while `Client 1` was quiet! Giving each client its own thread (`"Client-1"`, `"Client-2"`, `"Client-3"`) lets the server listen to all 3 at all times.
   - On **`ChatClient`**, the user might be typing (`sc.nextLine()`, which blocks) at the exact moment the server broadcasts another client's message (`in.readLine()`, which also blocks). Putting `in.readLine()` inside the `"Server-Receiver"` thread prevents incoming messages from freezing while you type.

2. **How `synchronized (LOCK)` prevents chaos:**
   - Suppose `Client 1` and `Client 2` hit Enter at the exact same millisecond. Both `Client-1` and `Client-2` threads reach `synchronized (LOCK)`.
   - Only one acquires `LOCK`. If `Client-2` gets in first while `currentTurn == 1`, it hits `if (id != currentTurn)`, gets `[Server Error]`, and exits `LOCK` without changing `currentTurn`. Then `Client-1` enters, records `roundMessages[0]`, broadcasts `[Round 1] Client 1: ...`, and safely sets `currentTurn = 2`.

3. **Why `ChatServer` shuts down the session if one client leaves (`finally` block):**
   - Because strict turn order `1 -> 2 -> 3` cannot advance if one participant disappears! Inside `finally`, `ChatServer` acquires `LOCK`, nulls that client's writer/socket, broadcasts `[Server]: Client <id> left the session. Closing chat.`, and closes all remaining sockets so the other threads unblock and finish cleanly.

---

### 4. Step-by-Step Code Walkthrough

1. **Startup & Connection (`ChatServer.main`):**
   - Binds `ServerSocket` to port `5000` (`setReuseAddress(true)`).
   - Loops `i = 0` to `2` (`TOTAL_CLIENTS = 3`), blocking on `server.accept()` for each client.
   - Stores each `Socket`, `BufferedReader`, and `PrintWriter` in arrays indexed `0..2`, and sends `[Server]: You are connected as Client <id>. (<id>/3 connected)`.
2. **Round 1 Kickoff:**
   - Sends `[Action]: It is your turn! Enter your message:` to Client `1`, and `[Wait]: Please wait for Client 1 to reply...` to Clients `2` and `3`.
   - Starts threads `"Client-1"`, `"Client-2"`, `"Client-3"` running `handleClient(...)`, then waits at `t.join()`.
3. **Message Handling (`handleClient`):**
   - Ignores blank lines (`text.isEmpty()`); breaks out of loop on `"exit"`.
   - Enters `synchronized (LOCK)`:
     - **Wrong turn (`id != currentTurn`):** Logs `[TURN VIOLATION]` on server and replies only to `id` with `[Server Error]: Cannot reply! Client <currentTurn> must reply first.`.
     - **Correct turn (`id == currentTurn`):** Saves `roundMessages[id - 1] = text`, broadcasts `[Round <currentRound>] Client <id>: <text>`.
     - If `id < 3`: increments `currentTurn++`, sends `[Action]` to the new turn holder and `[Wait]` to the other two.
     - If `id == 3`: builds `=== Round <currentRound> Complete ===` listing all 3 messages, broadcasts it, increments `currentRound++`, resets `currentTurn = 1`, and notifies Client `1` (`[Action]`) and Clients `2..3` (`[Wait]`).
4. **Client Loop (`ChatClient.main`):**
   - Connects to entered IP (default `127.0.0.1`) on port `5000`, launches `"Server-Receiver"` thread to print incoming server lines, and sends keyboard lines until `"exit"`.

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Modification Recipes
1. **Change the number of clients from `3` to `4`:**
   - Change only one constant in `ChatServer.java`: `private static final int TOTAL_CLIENTS = 4;`. Because `sockets`, `writers`, `roundMessages`, `for` loops, and `if (id < TOTAL_CLIENTS)` all use `TOTAL_CLIENTS`, the turn cycle automatically becomes `1 -> 2 -> 3 -> 4`. (You can also update the initial `sendToClient(2..)` loop in `main` or loop `for (int i = 2; i <= TOTAL_CLIENTS; i++)`—notice `main` currently calls `sendToClient(2, ...)` and `sendToClient(3, ...)` explicitly, so convert lines 139–140 into a loop up to `TOTAL_CLIENTS`!)
2. **Allow free-for-all chat (remove strict turn enforcement):**
   - Inside `synchronized (LOCK)` in `handleClient()`, remove the `if (id != currentTurn)` check and the `currentTurn` / `roundMessages` turn-prompt logic, keeping only `broadcastAll("Client " + id + ": " + text);`.
3. **Add a `"skip"` command so the active client can pass their turn:**
   - Inside `synchronized (LOCK)` (after verifying `id == currentTurn`), if `text.equalsIgnoreCase("skip")`, set `text = "[skipped]"` before storing `roundMessages[id - 1]` and advancing `currentTurn`.
4. **Change the server port (e.g., `5000` -> `7000`):**
   - Update `private static final int PORT = 7000;` in **both** `ChatServer.java` and `ChatClient.java`, and update the Wireshark filter to `tcp.port == 7000`.

#### Viva Q&A
1. **Q: Why is `LOCK` declared `private static final Object LOCK = new Object();` instead of locking on `currentTurn`?**
   **A:** In Java, `Integer` / `int` cannot be synchronized cleanly (and reassigning a wrapper object changes the lock reference, breaking mutual exclusion). A dedicated `final Object` guarantees every thread always contends on the exact same lock instance.
2. **Q: What is a race condition, and where could it happen in `ChatServer.java` without `synchronized (LOCK)`?**
   **A:** Two threads could read `currentTurn` simultaneously, both think it's their turn, overwrite `roundMessages`, or interleave round summaries out of order.
3. **Q: Why does `ChatClient` need a separate `"Server-Receiver"` thread?**
   **A:** Because `sc.nextLine()` blocks waiting for keyboard input. Without a second thread, the client could never print `[Action]`, `[Wait]`, or other clients' messages until the user pressed Enter.
4. **Q: What happens in Wireshark when `Client 2` sends an out-of-turn message?**
   **A:** TCP still delivers `Client 2`'s `[PSH, ACK]` to port `5000` normally; the turn rejection happens at the **Application Layer** inside `ChatServer`, which sends `[PSH, ACK]` containing `[Server Error]: ...` back only to `Client 2`'s socket.
5. **Q: Why does `ChatServer` call `server.setReuseAddress(true)` before `server.bind(...)`?**
   **A:** After a TCP server stops, the OS can hold port `5000` briefly in `TIME_WAIT`. `setReuseAddress(true)` lets you restart `ChatServer` immediately without a `BindException`.
6. **Q: What does `PrintWriter(..., true, StandardCharsets.UTF_8)`'s `true` argument do?**
   **A:** It enables `autoFlush` on `println()`, ensuring messages are pushed onto the TCP stream right away instead of sitting in an output buffer.
7. **Q: Why does `ChatClient.java` call `receiver.join(1000)` in `finally`?**
   **A:** When the user types `exit`, the `try` block closes `socket`, which wakes up `in.readLine()`. Calling `receiver.join(1000)` waits up to 1 second so the `"Server-Receiver"` thread exits cleanly before `main` terminates.
