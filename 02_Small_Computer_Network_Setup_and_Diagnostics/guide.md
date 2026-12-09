# Experiment 2: Small Computer Network Setup & Diagnostics (Cisco Packet Tracer)

## Objective
Build two small LANs from scratch in Cisco Packet Tracer — a **Wired Ethernet LAN** and a **Wireless 802.11 LAN** — assign static IPv4 addresses in PC settings, verify connectivity with `ping` and Simple PDUs, and run standard OS diagnostic commands (`ipconfig`, `ping`, `arp`, `netstat`, `nslookup`, `tracert`).

---

## Part A: Wired LAN Topology Setup

![Wired Network Setup and Ping Verification](wired_topology.png)

### 1. Devices to Drag onto Canvas (Bottom-Left Palette)
| Category in Packet Tracer | Sub-Category / Model | Label | Qty | Purpose |
| :--- | :--- | :--- | :---: | :--- |
| **Network Devices** | **Switches** &rarr; `2960-24TT` | `Switch0` | 1 | Layer 2 Ethernet switch connecting wired PCs in the same LAN |
| **End Devices** | **End Devices** &rarr; `PC-PT` | `PC0`, `PC1` | 2 | End hosts used to test wired communication |
| **Connections** | **Copper Straight-Through** (solid black line) | — | 2 | Required when connecting *unlike* devices (`PC` &harr; `Switch`) |

### 2. Exact Port-to-Port Wiring & IP Addressing
| From Device | Source Port | Cable Type | To Device | Destination Port | IPv4 Address | Subnet Mask |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `PC0` | `FastEthernet0` | **Copper Straight-Through** | `Switch0` | `FastEthernet0/1` | `192.168.1.1` | `255.255.255.0` |
| `PC1` | `FastEthernet0` | **Copper Straight-Through** | `Switch0` | `FastEthernet0/2` | `192.168.1.2` | `255.255.255.0` |

> **Wait ~30 Seconds for Green Link Dots:** Amber/orange dots on `Switch0` mean Spanning Tree Protocol (STP) is checking for loops. Click **Fast Forward Time (`Alt+D`)** in the bottom toolbar to make both links turn green immediately.

### 3. Step-by-Step PC Settings (GUI Configuration — No Router/Switch CLI Needed)
1. Click **`PC0`** &rarr; open the **Desktop** tab &rarr; click **IP Configuration**.
2. Keep **Static** selected and enter:
   - **IPv4 Address:** `192.168.1.1`
   - **Subnet Mask:** `255.255.255.0` (leave Default Gateway empty since there is no router).
3. Close **IP Configuration** (saves automatically).
4. Repeat on **`PC1`** &rarr; **Desktop** &rarr; **IP Configuration** &rarr; **Static**:
   - **IPv4 Address:** `192.168.1.2`
   - **Subnet Mask:** `255.255.255.0`

### 4. How to Test & Verify Wired Ping
- **Method 1 (Command Prompt):**
  1. Click **`PC0`** &rarr; **Desktop** &rarr; **Command Prompt**.
  2. Run the commands below and verify 4 replies (`0% loss`, `TTL=128`):
     ```text
     ipconfig
     ping 192.168.1.2
     arp -a
     ```
  - **What each checks:** `ipconfig` confirms `PC0` holds `192.168.1.1`; `ping` sends 4 ICMP Echo Requests through `Switch0`; `arp -a` confirms `192.168.1.2` resolved to `PC1`'s MAC address.
- **Method 2 (Visual Packet PDU Test):**
  1. Click **Add Simple PDU** (closed envelope icon `P` on the right/top bar).
  2. Click **`PC0`**, then click **`PC1`**.
  3. Look at the bottom-right **PDU List Window**: **Last Status** must say **`Successful`**.

---

## Part B: Wireless 802.11 LAN Topology Setup

![Wireless Network Setup and Ping Verification](wireless_topology.png)

### 1. Devices to Drag onto Canvas
| Category in Packet Tracer | Sub-Category / Model | Label | Qty | Purpose |
| :--- | :--- | :--- | :---: | :--- |
| **Network Devices** | **Wireless Devices** &rarr; `AccessPoint-PT` | `Access Point0` | 1 | Bridges IEEE `802.11` wireless frames across clients |
| **End Devices** | **End Devices** &rarr; `TabletPC-PT` | `Tablet PC0`, `Tablet PC1` | 2 | Wi-Fi hosts with built-in `Wireless0` interface |

### 2. Connection & Addressing Plan
| Device | Interface | Wireless Link / SSID | IPv4 Address | Subnet Mask |
| :--- | :--- | :--- | :--- | :--- |
| `Access Point0` | `Port 1` | `SSID: Default` (Authentication: `Disabled`) | *(No IP needed — Layer 2 bridge)* | — |
| `Tablet PC0` | `Wireless0` | Associates to `Access Point0` (`SSID: Default`) | `192.168.2.1` | `255.255.255.0` |
| `Tablet PC1` | `Wireless0` | Associates to `Access Point0` (`SSID: Default`) | `192.168.2.2` | `255.255.255.0` |

> **Important:** `AccessPoint-PT` and `TabletPC-PT` use **Default** SSID out of the box, so dashed radio waves appear automatically once placed nearby. Do **not** plug any copper cable between them.

### 3. Step-by-Step Tablet Configuration & Ping Verification
1. Click **`Tablet PC0`** &rarr; **Config** tab &rarr; **Wireless0** (left sidebar) &rarr; confirm **Port Status** is `On` and **SSID** is `Default`.
2. Switch to **Desktop** tab &rarr; **IP Configuration** &rarr; **Static**:
   - **IPv4 Address:** `192.168.2.1`
   - **Subnet Mask:** `255.255.255.0`
3. Click **`Tablet PC1`** &rarr; **Desktop** &rarr; **IP Configuration** &rarr; **Static**:
   - **IPv4 Address:** `192.168.2.2`
   - **Subnet Mask:** `255.255.255.0`
4. Open **`Tablet PC0`** &rarr; **Desktop** &rarr; **Command Prompt** and verify:
   ```text
   ipconfig
   ping 192.168.2.2
   arp -a
   ```

---

## Part C: Windows Host Diagnostics (Real PC Command Prompt / PowerShell)

All commands are saved in [diagnostics_commands.txt](diagnostics_commands.txt). Run these on your physical Windows PC to compare live OS diagnostics against Packet Tracer:

```powershell
ipconfig /all              # Full NIC details: IPv4, Subnet Mask, Gateway, DNS, MAC address
ping 192.168.1.1           # Tests ICMP Echo reachability and round-trip latency (ms)
arp -a                     # Displays cached IP-to-MAC address bindings in the local LAN
netstat -an                # Lists active TCP connections and listening TCP/UDP ports
nslookup www.google.com    # Queries your DNS server to translate domain -> IP address
tracert www.google.com     # Prints every Layer 3 router hop along the path (uses ICMP TTL)
```

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Tool Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Think of a **LAN (Local Area Network)** like an office floor where desks need to pass envelopes to each other:
- **Wired LAN (Part A):** Every desk (`PC0`, `PC1`) has a dedicated copper tube plugged into a central mail-sorting desk (`Switch0`). The switch reads the **MAC address** (permanent hardware ID) on each envelope and delivers it only to the right desk.
- **Wireless LAN (Part B):** Instead of copper tubes, two tablets (`Tablet PC0`, `Tablet PC1`) use walkie-talkies tuned to the same channel/name (`SSID: Default`), and `Access Point0` relays frames between them over the air (`IEEE 802.11`).
- **Diagnostics (Part C):** When mail stops arriving, OS utilities (`ipconfig`, `ping`, `arp`, `netstat`, `nslookup`, `tracert`) act like a technician's toolkit—checking your own address, knocking on a neighbor's door, checking the address book, looking up phone numbers, and tracing every mailroom hop.

---

### 2. Beginner's Glossary (Every Term & Acronym Decoded)
| Term / Acronym | Plain-English Meaning |
| :--- | :--- |
| **LAN (Local Area Network)** | A private network covering a small physical area (room, lab, office) where devices reach each other directly without a router. |
| **IPv4 Address** | A 32-bit logical address written as 4 numbers (`192.168.1.1`) identifying a device on a network (Layer 3). |
| **Subnet Mask** | A 32-bit mask (`255.255.255.0`) that tells the OS which part of an IP is the **network ID** (`192.168.1`) and which part is the **host ID** (`.1`). |
| **MAC Address** | A 48-bit permanent hardware address burned into a network card (NIC), used inside a local LAN (Layer 2). |
| **Switch (`2960-24TT`)** | A Layer 2 device that learns MAC addresses per port and forwards Ethernet frames only to the destination port. |
| **Access Point (`AccessPoint-PT`)** | A Layer 2 wireless bridge that connects Wi-Fi (`802.11`) clients into a network using an SSID. |
| **SSID (Service Set Identifier)** | The Wi-Fi network name (`Default` in this lab) that wireless devices must match to associate. |
| **Copper Straight-Through Cable** | An Ethernet cable wired identically at both ends (`T568B–T568B`), used to connect **unlike** devices (`PC` &harr; `Switch`). |
| **STP (Spanning Tree Protocol)** | A safety protocol on switches that pauses new ports (~30s, amber dot) to check for wiring loops before turning them green. |
| **ICMP (Internet Control Message Protocol)** | Control protocol used by `ping` (Echo Request / Echo Reply) and `tracert` (Time Exceeded) to test connectivity. |
| **ARP (Address Resolution Protocol)** | Asks *"Who has IP X? Tell me your MAC address"* on the local LAN and caches the answer. |
| **DNS (Domain Name System)** | The internet's phonebook that translates human names (`www.google.com`) into IP addresses. |
| **TTL (Time To Live)** | A hop counter inside every IP packet that drops by 1 at each router so packets never loop forever (`128` default on Windows PCs). |
| **Simple PDU** | Packet Tracer's quick test envelope (`P` icon) that sends a one-click ping packet between two devices. |

---

### 3. OS Diagnostic Tools Crash Course (`diagnostics_commands.txt`)
Every command in [diagnostics_commands.txt](diagnostics_commands.txt) answers one specific troubleshooting question:

| Command | Question It Asks the OS / Network | How to Read the Output |
| :--- | :--- | :--- |
| `ipconfig` | *"What is my own IP address and subnet mask?"* | Look at `IPv4 Address` and `Subnet Mask` under `FastEthernet0` or `Wireless0` to confirm no typo (e.g., `192.168.1.1` / `255.255.255.0`). |
| `ipconfig /all` | *"Show me EVERYTHING on my network card!"* | Adds **Physical Address (MAC)**, **DHCP Enabled** (`Yes/No`), **Default Gateway**, and **DNS Servers**—essential when debugging a real PC. |
| `ping <ip>` | *"Can packets reach `<ip>` and come back?"* | Good output: `Reply from ... bytes=32 time<1ms TTL=128` and `Lost = 0 (0% loss)`. Bad output: `Request timed out` (blocked/down) or `Destination host unreachable` (no route/ARP). |
| `arp -a` | *"Which MAC addresses has my PC learned for local IPs?"* | Shows a table of `Internet Address` &harr; `Physical Address` &harr; `Type (dynamic/static)`. Empty table before pinging; populated right after a successful `ping`. |
| `netstat -an` | *"Which network ports/connections are open on my PC right now?"* | `-a` shows all connections/listening ports; `-n` skips slow DNS lookups and prints raw IPs/port numbers. Look for `LISTENING` (server waiting) and `ESTABLISHED` (active session). |
| `nslookup <domain>` | *"Can my DNS server translate this domain name to an IP?"* | Top lines show which DNS server answered; bottom `Name:` / `Addresses:` lines show the resolved IPv4/IPv6 addresses. |
| `tracert <domain>` | *"Which routers do my packets pass through to reach `<domain>`?"* | Sends packets with `TTL=1, 2, 3...` so each router replies with its IP and 3 round-trip times (`ms`). `* * *` on a hop means that router suppresses ICMP replies (not necessarily broken). |

---

### 4. Step-by-Step Walkthrough of `diagnostics_commands.txt` & Both Topologies

1. **Part 1 — Wired LAN (`Switch0` + `PC0`, `PC1`):**
   - Both PCs connect to `Switch0` (`Fa0/1`, `Fa0/2`) with **Copper Straight-Through** cables and sit in the same `192.168.1.0/24` subnet (`PC0` = `.1`, `PC1` = `.2`).
   - Running `ipconfig` verifies `PC0` holds `192.168.1.1`.
   - Running `ping 192.168.1.2` triggers an **ARP Broadcast** first (to learn `PC1`'s MAC), then sends 4 **ICMP Echo Requests** through `Switch0`, which forwards them by MAC address to `Fa0/2`.
   - Running `arp -a` right after shows `192.168.1.2` mapped to `PC1`'s dynamic MAC address.
2. **Part 2 — Wireless LAN (`Access Point0` + `Tablet PC0`, `Tablet PC1`):**
   - Tablets use `192.168.2.0/24` (`Tablet PC0` = `192.168.2.1`, `Tablet PC1` = `192.168.2.2`) and connect over `802.11` Wi-Fi using `SSID: Default` (no cables).
   - Running `ipconfig`, `ping 192.168.2.2`, and `arp -a` on `Tablet PC0` repeats the exact same Layer 2/3 verification over wireless frames bridged by `Access Point0`.
3. **Part 3 — Real Windows PC Diagnostics (`PowerShell / CMD`):**
   - Runs `ipconfig /all`, `ping 192.168.1.1`, `arp -a`, `netstat -an`, `nslookup www.google.com`, and `tracert www.google.com` on your live Windows host so you observe real-world MACs, DNS servers, open sockets, and internet router hops.

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Modification Recipes
- **Recipe 1: Add a 3rd PC (`PC2`) to the Wired LAN**
  Drag `PC-PT` onto the canvas &rarr; connect `PC2 FastEthernet0` to `Switch0 FastEthernet0/3` using **Copper Straight-Through** &rarr; set `PC2` IP to `192.168.1.3` with Subnet Mask `255.255.255.0` &rarr; wait for green dot (`Alt+D`) &rarr; test `ping 192.168.1.3` from `PC0`.
- **Recipe 2: Secure the Wireless LAN with a custom SSID and WPA2 password**
  On `Access Point0` &rarr; **Config** &rarr; **Port 1**: change `SSID` from `Default` to `LabWiFi`, set Authentication to `WPA2-PSK`, and enter a passphrase (min 8 chars). Then update `Tablet PC0` & `Tablet PC1` &rarr; **Config** &rarr; **Wireless0** to match the new `SSID` and `WPA2-PSK` key.
- **Recipe 3: Intentionally break and diagnose a subnet mismatch**
  Change `PC1`'s IP to `192.168.2.2` (`255.255.255.0`) while `PC0` is `192.168.1.1`. `ping 192.168.2.2` fails because they are on different networks and there is no router (Default Gateway is blank).
- **Recipe 4: Resolve a host name or force continuous ping on Windows**
  Use `ping -t 192.168.1.1` to ping continuously until `Ctrl+C`, or `ping -n 10 192.168.1.1` to send 10 packets instead of 4.

#### Viva Questions & Answers
1. **Q: Why can `PC0` (`192.168.1.1`) ping `PC1` (`192.168.1.2`) without a Default Gateway?**
   **A:** Because both PCs share the same network ID (`192.168.1.0/24`). A Default Gateway (router) is only needed when sending packets to a *different* network.
2. **Q: Why do we use a Copper Straight-Through cable between a PC and a Switch?**
   **A:** PCs and Switches are *unlike* devices (transmit/receive pins are already crossed internally on a switch port), so straight-through wiring aligns `TX` to `RX`.
3. **Q: Why do `Switch0` link lights stay orange/amber for ~30 seconds when first plugged in?**
   **A:** The switch runs Spanning Tree Protocol (STP) listening/learning states to ensure there is no Layer 2 loop before forwarding user traffic.
4. **Q: Why did `Access Point0` not need an IP address in Part B?**
   **A:** An Access Point acts as a Layer 2 bridge—it forwards `802.11` wireless frames based on MAC addresses, not IP addresses.
5. **Q: What happens if you run `arp -a` *before* pinging `PC1`?**
   **A:** `PC1`'s entry is not in the ARP cache yet (`No ARP Entries Found`). Pinging triggers an ARP broadcast to discover `PC1`'s MAC, which then appears in `arp -a`.
6. **Q: How does `tracert` discover every router along the path to `www.google.com`?**
   **A:** It sends packets starting with `TTL=1`, then `TTL=2`, `TTL=3`, and so on. Each router decrements `TTL` to `0`, drops the packet, and sends back an ICMP "Time Exceeded" message revealing its IP.
7. **Q: What is the difference between `ping` and `nslookup`?**
   **A:** `ping` tests Layer 3 IP reachability and round-trip delay using ICMP, while `nslookup` queries a DNS server (UDP/TCP port 53) to resolve a domain name to an IP address.
8. **Q: What does `netstat -an` show that `ipconfig` does not?**
   **A:** `ipconfig` only shows local interface IP/MAC configuration, whereas `netstat -an` shows active network connections (`ESTABLISHED`) and open TCP/UDP server ports (`LISTENING`).
