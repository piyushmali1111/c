# Experiment 15: Subnetting & IP Addressing Schemes (Cisco Packet Tracer)

## Objective
Divide base network `192.168.1.0/24` into smaller subnets using **CIDR / VLSM**, configure routers, switches, and PCs from scratch in Cisco Packet Tracer, and verify cross-subnet communication with `ping`:
- **Part A (`/25` Single-Router Setup):** Splits `192.168.1.0/24` into **2 equal `/25` subnets** on `Router0` (matches `subnetting_pt_topology.png`).
- **Part B (`/26` Dual-Router &amp; Router-on-a-Stick Setup):** Splits `192.168.1.0/24` into **4 equal `/26` subnets** (`IT`, `Sales`, `Accounts`, `HR`), built with `Router7` &amp; `Router9` ([ass4_subnetting.pkt](ass4_subnetting.pkt), `subnetting_topology.png`) and `802.1Q` sub-interfaces.

---

## Part A: Single-Router 2-Subnet `/25` Setup (`Router0`)

![Cisco Packet Tracer Subnetting Topology (Part A: Router0 /25)](subnetting_pt_topology.png)

### 1. Subnet Math (`192.168.1.0/24` &rarr; `/25`)
- **Borrowed bits:** `1` bit from host octet &rarr; `2^1 = 2` subnets, `2^7 - 2 = 126` usable hosts each.
- **Subnet Mask:** `255.255.255.128` (block size = `256 - 128 = 128`).

| Subnet | LAN | Network Address | Usable Host Range | Broadcast | Router Gateway Port &amp; IP |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **1** | LAN A (`Switch0`) | `192.168.1.0/25` | `192.168.1.1 – 192.168.1.126` | `192.168.1.127` | `Router0 Gig0/0`: `192.168.1.1` |
| **2** | LAN B (`Switch1`) | `192.168.1.128/25` | `192.168.1.129 – 192.168.1.254` | `192.168.1.255` | `Router0 Gig0/1`: `192.168.1.129` |

### 2. Devices to Place & Exact Port-to-Port Wiring
- **Devices:** `1x 1941 Router` (`Router0`), `2x 2960-24TT Switch` (`Switch0`, `Switch1`), `4x PC-PT` (`PC0`–`PC3`), `6x Copper Straight-Through` cables.

| From Device | Source Port | Cable Type | To Device | Destination Port | Host IPv4 / Mask | Default Gateway |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `PC0` | `FastEthernet0` | **Copper Straight-Through** | `Switch0` | `FastEthernet0/1` | `192.168.1.10 / .128` | `192.168.1.1` |
| `PC1` | `FastEthernet0` | **Copper Straight-Through** | `Switch0` | `FastEthernet0/2` | `192.168.1.11 / .128` | `192.168.1.1` |
| `Switch0` | `FastEthernet0/24` | **Copper Straight-Through** | `Router0` | `GigabitEthernet0/0` | Router: `.1 / 255.255.255.128` | — |
| `Router0` | `GigabitEthernet0/1` | **Copper Straight-Through** | `Switch1` | `FastEthernet0/24` | Router: `.129 / 255.255.255.128` | — |
| `PC2` | `FastEthernet0` | **Copper Straight-Through** | `Switch1` | `FastEthernet0/1` | `192.168.1.140 / .128` | `192.168.1.129` |
| `PC3` | `FastEthernet0` | **Copper Straight-Through** | `Switch1` | `FastEthernet0/2` | `192.168.1.141 / .128` | `192.168.1.129` |

### 3. Step-by-Step PC Settings & `Router0` CLI
1. **PC Desktop &rarr; IP Configuration &rarr; Static:** Enter each PC's exact IP, Subnet Mask `255.255.255.128`, and Default Gateway (`192.168.1.1` for `PC0/PC1`; `192.168.1.129` for `PC2/PC3`). *(Note: Packet Tracer defaults to `255.255.255.0` — you MUST overwrite it with `255.255.255.128`!)*
2. **Switch CLI:** Not needed (VLAN 1 works automatically).
3. **`Router0 -> CLI` (type `no` at initial dialog):**
   ```cisco
   enable
   configure terminal
   hostname Router0
   interface GigabitEthernet0/0
    ip address 192.168.1.1 255.255.255.128
    no shutdown
    exit
   interface GigabitEthernet0/1
    ip address 192.168.1.129 255.255.255.128
    no shutdown
    exit
   end
   write memory
   ```
   *(Because both subnets sit directly on `Router0`, no static routes are required!)*

### 4. Verify `/25` Inter-Subnet Ping (`PC0 -> Desktop -> Command Prompt`)
```text
ping 192.168.1.140
```

---

## Part B: 4-Department `/26` Subnetting (`192.168.1.0/24` &rarr; `/26`)

### 1. `/26` Subnet Allocation Table (Mask `255.255.255.192` — 62 Usable Hosts Each)
- **Borrowed bits:** `2` bits &rarr; `2^2 = 4` subnets; block size = `256 - 192 = 64`.

| Subnet | Department | Network Address | Usable Host Range | Broadcast | Default Gateway |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **1** | **IT** | `192.168.1.0/26` | `192.168.1.1 – 192.168.1.62` | `192.168.1.63` | `192.168.1.1` |
| **2** | **Sales** | `192.168.1.64/26` | `192.168.1.65 – 192.168.1.126` | `192.168.1.127` | `192.168.1.65` |
| **3** | **Accounts** | `192.168.1.128/26` | `192.168.1.129 – 192.168.1.190` | `192.168.1.191` | `192.168.1.129` |
| **4** | **HR** | `192.168.1.192/26` | `192.168.1.193 – 192.168.1.254` | `192.168.1.255` | `192.168.1.193` |

---

### Option B1: Dual-Router Static Routing Setup (`Router7` &amp; `Router9` in [ass4_subnetting.pkt](ass4_subnetting.pkt))

![Cisco Packet Tracer Dual-Router Subnetting Topology (Part B: Router7 & Router9 /26)](subnetting_topology.png)

#### Exact Wiring & IP Table
| From Device | Source Port | Cable Type | To Device | Destination Port | IPv4 / Mask |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `PC0`, `PC4` | `Fa0` | **Copper Straight-Through** | `Switch3` | `Fa0/1`, `Fa0/2` | `192.168.1.2`, `.3` / `255.255.255.192` (GW `.1`) |
| `Switch3` | `Fa0/24` | **Copper Straight-Through** | `Router7` (`2911`) | `GigabitEthernet0/0` | `Router7`: `192.168.1.1 / 255.255.255.192` |
| `Router7` | `GigabitEthernet0/1` | **Copper Cross-Over** | `Router9` (`2911`) | `GigabitEthernet0/1` | Transit `/30`: `192.168.1.129` &harr; `.130` (`255.255.255.252`) |
| `Router9` | `GigabitEthernet0/0` | **Copper Straight-Through** | `Switch0` | `Fa0/24` | `Router9`: `192.168.1.65 / 255.255.255.192` |
| `PC5`, `PC6` | `Fa0` | **Copper Straight-Through** | `Switch0` | `Fa0/1`, `Fa0/2` | `192.168.1.66`, `.67` / `255.255.255.192` (GW `.65`) |

#### Step-by-Step `Router7` & `Router9` CLI (Static Routes Included)
- **`Router7 -> CLI`:**
  ```cisco
  enable
  configure terminal
  hostname Router7
  interface GigabitEthernet0/0
   ip address 192.168.1.1 255.255.255.192
   no shutdown
   exit
  interface GigabitEthernet0/1
   ip address 192.168.1.129 255.255.255.252
   no shutdown
   exit
  ip route 192.168.1.64 255.255.255.192 192.168.1.130
  end
  write memory
  ```
- **`Router9 -> CLI`:**
  ```cisco
  enable
  configure terminal
  hostname Router9
  interface GigabitEthernet0/0
   ip address 192.168.1.65 255.255.255.192
   no shutdown
   exit
  interface GigabitEthernet0/1
   ip address 192.168.1.130 255.255.255.252
   no shutdown
   exit
  ip route 192.168.1.0 255.255.255.192 192.168.1.129
  end
  write memory
  ```
- **Verify:** From `PC0` Command Prompt run `ping 192.168.1.66`; on routers run `show ip interface brief` and `show ip route` (look for `S` static route).

---

### Option B2: Router-on-a-Stick (`802.1Q` Trunking for All 4 `/26` Departments)

Splits one physical router trunk port (`GigabitEthernet0/0/0`) into 4 tagged VLAN sub-interfaces (`.10`, `.20`, `.30`, `.40`), connected to a switch trunk port (`switchport mode trunk`). All complete aligned commands are saved in [subnetting_design.txt](subnetting_design.txt).

```cisco
enable
configure terminal
interface GigabitEthernet0/0/0
 no shutdown
 exit
interface GigabitEthernet0/0/0.10
 encapsulation dot1Q 10
 ip address 192.168.1.1 255.255.255.192
 exit
interface GigabitEthernet0/0/0.20
 encapsulation dot1Q 20
 ip address 192.168.1.65 255.255.255.192
 exit
interface GigabitEthernet0/0/0.30
 encapsulation dot1Q 30
 ip address 192.168.1.129 255.255.255.192
 exit
interface GigabitEthernet0/0/0.40
 encapsulation dot1Q 40
 ip address 192.168.1.193 255.255.255.192
 exit
end
write memory
```

---

## Zero-to-Hero Learning Guide (Concepts, Subnet Math, IOS Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Suppose a company buys one 256-apartment building (`192.168.1.0/24`). Putting all 256 people into one giant open hall is chaotic—everyone hears everyone else's noise (broadcast storms), and you cannot separate departments (`IT`, `Sales`, `Accounts`, `HR`).

**Subnetting** is like putting up interior walls to slice that one big block of 256 addresses into neat, private rooms:
- **Part A (`/25`)** puts up 1 wall down the middle &rarr; **2 big rooms** of 126 usable hosts each (`LAN A` and `LAN B`), joined by one doorway (`Router0`).
- **Part B (`/26`)** puts up 2 walls &rarr; **4 medium rooms** of 62 usable hosts each (`IT`, `Sales`, `Accounts`, `HR`).
- **Option B1 (`/30` transit link)** builds a tiny **2-person hallway** (`192.168.1.128/30`) strictly between `Router7` and `Router9` so we don't waste 62 IPs on a cable that only connects 2 routers!
- **Option B2 (Router-on-a-Stick)** lets **one physical router cable** act as a shared hallway for all 4 rooms using color-coded VLAN tags (`802.1Q` sub-interfaces `.10`, `.20`, `.30`, `.40`).

---

### 2. Beginner's Glossary (Every Term & Acronym Decoded)
| Term / Acronym | Plain-English Meaning |
| :--- | :--- |
| **Subnetting** | Dividing one larger IP network (`192.168.1.0/24`) into smaller, isolated sub-networks ("subnets"). |
| **CIDR (`/24`, `/25`, `/26`, `/30`)** | Classless Inter-Domain Routing notation: `/N` means the first `N` out of 32 bits are the **network/subnet** portion. |
| **VLSM (Variable Length Subnet Mask)** | Using different subnet sizes in the same topology (e.g., `/26` for LANs with 62 hosts + `/30` for router-to-router link with 2 hosts). |
| **Subnet Mask** | Dotted-decimal form of `/N` (e.g., `/25` = `255.255.255.128`, `/26` = `255.255.255.192`, `/30` = `255.255.255.252`). |
| **Network Address** | The **very first** IP in a subnet (all host bits = `0`), used to identify the subnet itself—cannot be assigned to a PC. |
| **Broadcast Address** | The **very last** IP in a subnet (all host bits = `1`), used to reach every host in that subnet—cannot be assigned to a PC. |
| **Default Gateway** | The router's IP inside a subnet (e.g., `.1` or `.129`) where PCs send packets destined for *other* subnets. |
| **Static Route (`ip route`)** | A manually typed routing rule telling a router *"To reach remote network X, send packets to neighbor router Y."* |
| **Next-Hop IP** | The neighbor router's interface IP on the shared transit link (`192.168.1.130` for `Router7`; `192.168.1.129` for `Router9`). |
| **Router-on-a-Stick** | Using **one** physical router port (`GigabitEthernet0/0/0`) divided into logical **sub-interfaces** (`.10`, `.20`, `.30`, `.40`) over an `802.1Q` trunk. |
| **Sub-Interface (`Router(config-subif)#`)** | A virtual slice of a physical router port (`GigabitEthernet0/0/0.10`) bound to one VLAN via `encapsulation dot1Q <id>`. |
| **Copper Cross-Over Cable** | Swaps `TX`/`RX` pins to connect **like** devices directly (`Router7 Gig0/1` &harr; `Router9 Gig0/1`). |

---

### 3. Binary, Subnet Math & Cisco IOS Crash Course

#### Step-by-Step Subnet Math from Scratch (Zero Prior Knowledge Needed!)
An IPv4 address has **32 bits** = 4 octets of **8 bits** each. In `192.168.1.0/24`, the first 24 bits (`192.168.1`) are fixed, leaving **8 host bits** in the last octet (`00000000` to `11111111`, i.e., `0` to `255`).

Whenever you borrow **`b`** bits from the host octet for subnets, **`h = 8 - b`** host bits remain:
1. **Number of subnets** = $2^b$
2. **Usable hosts per subnet** = $2^h - 2$ *(subtract 2 for Network Address and Broadcast Address)*
3. **Last octet of Subnet Mask** = add the binary place values `[128, 64, 32, 16, 8, 4, 2, 1]` for the `b` borrowed `1`-bits.
4. **Block Size (Jump between subnets)** = $256 - \text{last\_mask\_octet}$ *(equals $2^h$)*.

Now check all 3 masks used in this lab:

| Formula | Part A: `/25` (`b = 1, h = 7`) | Part B: `/26` (`b = 2, h = 6`) | Part B1 Transit: `/30` (`b = 6, h = 2`) |
| :--- | :--- | :--- | :--- |
| **Last Octet Binary** | `10000000` = `128` | `11000000` = `128 + 64 = 192` | `11111100` = `252` |
| **Full Subnet Mask** | `255.255.255.128` | `255.255.255.192` | `255.255.255.252` |
| **Subnets ($2^b$)** | $2^1 = 2$ subnets | $2^2 = 4$ subnets | $2^6 = 64$ subnets |
| **Usable Hosts ($2^h - 2$)** | $2^7 - 2 = 126$ hosts | $2^6 - 2 = 62$ hosts | $2^2 - 2 = 2$ hosts |
| **Block Size ($256 - \text{mask}$)** | $256 - 128 = 128$ | $256 - 192 = 64$ | $256 - 252 = 4$ |
| **Ranges** | `0–127`, `128–255` | `0–63`, `64–127`, `128–191`, `192–255` | `128–131` (`.128` net, `.129`/`.130` usable, `.131` bcast) |

#### Cisco IOS Prompt Modes & Key Commands
- **`Router>` &rarr; `enable` &rarr; `Router#` &rarr; `configure terminal` &rarr; `Router(config)#`:** Standard entry path from view-only to config mode.
- **`Router(config-if)#`:** Entered via `interface GigabitEthernet0/0`. Runs `ip address <ip> <mask>` and `no shutdown` (mandatory—router ports start shut down!).
- **`Router(config-subif)#`:** Entered via `interface GigabitEthernet0/0/0.10`. Must run **`encapsulation dot1Q <vlan_id>` BEFORE `ip address`**, otherwise IOS rejects the IP!
- **`ip route <dest_network> <dest_mask> <next_hop_ip>`:** Typed at `Router(config)#`. Example on `Router7`: `ip route 192.168.1.64 255.255.255.192 192.168.1.130`.
- **`end` & `write memory`:** Jumps back to `#` and saves to NVRAM.

---

### 4. Step-by-Step Walkthrough of `subnetting_design.txt`

1. **Part A — Single-Router `/25` (`Router0`, lines 32–45):**
   - `GigabitEthernet0/0` gets `192.168.1.1 / 255.255.255.128` (LAN A gateway for `PC0` `.10` and `PC1` `.11`).
   - `GigabitEthernet0/1` gets `192.168.1.129 / 255.255.255.128` (LAN B gateway for `PC2` `.140` and `PC3` `.141`).
   - Both subnets are **directly connected (`C`)** to `Router0`, so zero `ip route` commands are needed—`Router0` routes between them automatically.
2. **Part B1 — Dual-Router `/26` + `/30` (`Router7` & `Router9`, lines 74–104):**
   - `Router7` owns Subnet 1 (`IT`: `192.168.1.0/26`, `Gig0/0 = .1`) and one side of the `/30` transit link (`Gig0/1 = 192.168.1.129 / 255.255.255.252`).
   - `Router9` owns Subnet 2 (`Sales`: `192.168.1.64/26`, `Gig0/0 = .65`) and the other side of the `/30` link (`Gig0/1 = 192.168.1.130 / 255.255.255.252`), connected with a **Copper Cross-Over** cable.
   - Because `Router7` does not automatically know about `192.168.1.64/26` behind `Router9` (and vice versa), we add bidirectional static routes:
     - `Router7`: `ip route 192.168.1.64 255.255.255.192 192.168.1.130`
     - `Router9`: `ip route 192.168.1.0 255.255.255.192 192.168.1.129`
   - *(Note on addressing: In Part B1, `192.168.1.128/30` uses `.129–.130` for the point-to-point link between `Router7` and `Router9`, which works cleanly because Subnet 3 (`Accounts`) is not deployed on `Router7`/`Router9` in `ass4_subnetting.pkt`.)*
3. **Part B2 — Router-on-a-Stick (`GigabitEthernet0/0/0`, lines 116–138):**
   - Physical parent `GigabitEthernet0/0/0` gets **no IP address**—only `no shutdown` so all sub-interfaces wake up.
   - Four virtual sub-interfaces (`.10`, `.20`, `.30`, `.40`) each bind a VLAN (`encapsulation dot1Q 10/20/30/40`) to one `/26` gateway IP (`.1`, `.65`, `.129`, `.193` with mask `255.255.255.192`).
4. **Part C — Verification (lines 141–149):**
   - `show ip interface brief` verifies all ports/sub-interfaces are `up/up`.
   - `show ip route` verifies `C` (Connected) routes and `S` (Static) routes.
   - `ping 192.168.1.140` (Part A) and `ping 192.168.1.66` (Part B) confirm cross-subnet routing works end-to-end.

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Modification Recipes
- **Recipe 1: Split `192.168.1.0/24` into 8 equal subnets instead of 4 (`/27`)**
  To get 8 subnets, borrow $b = 3$ bits ($2^3 = 8$) &rarr; prefix becomes `/27`, mask becomes `255.255.255.224` ($128 + 64 + 32 = 224$), block size = $256 - 224 = 32$, and usable hosts per subnet = $2^5 - 2 = 30$. Subnets start at `.0`, `.32`, `.64`, `.96`, `.128`, `.160`, `.192`, `.224`.
- **Recipe 2: Add a 5th Department (`Admin`, VLAN 50) in Router-on-a-Stick**
  With `/26`, all 4 blocks (`0–63`, `64–127`, `128–191`, `192–255`) are full! You must move to `/27` (`255.255.255.224`) or use VLSM (e.g., split Subnet 4 `.192/26` into two `/27` subnets: `.192/27` for `HR` and `.224/27` for `Admin`) and add:
  ```cisco
  interface GigabitEthernet0/0/0.50
   encapsulation dot1Q 50
   ip address 192.168.1.225 255.255.255.224
   exit
  ```
- **Recipe 3: Replace specific static routes with a Default Route on `Router7` / `Router9`**
  If `Router7` only has one exit (`Router9`) for all remote networks, replace `ip route 192.168.1.64 255.255.255.192 192.168.1.130` with a default static route:
  ```cisco
  no ip route 192.168.1.64 255.255.255.192 192.168.1.130
  ip route 0.0.0.0 0.0.0.0 192.168.1.130
  ```
- **Recipe 4: Fix "Destination host unreachable" in Part A or Part B1**
  Check the 3 classic mistakes: (1) PC still has default `255.255.255.0` mask instead of `.128` or `.192`, (2) PC's Default Gateway is blank or wrong, or (3) return static route on `Router9` is missing (packets go forward but replies cannot return!).

#### Viva Questions & Answers
1. **Q: Why do we subtract 2 in the usable host formula $2^h - 2$?**
   **A:** The first IP (all host bits `0`) is reserved as the **Network Address**, and the last IP (all host bits `1`) is reserved as the **Broadcast Address**; neither can be assigned to a host or router port.
2. **Q: What happens in Part A if you forget to change the PC's Subnet Mask from `255.255.255.0` to `255.255.255.128`?**
   **A:** `PC0` (`192.168.1.10`) thinks `PC2` (`192.168.1.140`) is on the *same* `/24` LAN, sends an ARP broadcast instead of forwarding to `Router0`, and the ping fails because `Router0` blocks LAN broadcasts.
3. **Q: Why did Part B1 use a `/30` mask (`255.255.255.252`) between `Router7` and `Router9`?**
   **A:** A point-to-point link between two routers needs only 2 usable IP addresses ($2^2 - 2 = 2$), so `/30` wastes zero extra addresses (an example of VLSM).
4. **Q: Why does Part A (`Router0`) not need `ip route`, whereas Part B1 (`Router7` & `Router9`) does?**
   **A:** In Part A, both `/25` networks are directly connected (`C`) to `Router0`. In Part B1, `Router7` is not directly wired to `Sales` (`192.168.1.64/26`), so it needs a static route (`S`) pointing to `192.168.1.130`.
5. **Q: In Router-on-a-Stick, why don't we put an IP address on the physical `GigabitEthernet0/0/0` interface?**
   **A:** The physical port acts only as an `802.1Q` trunk carrier; each VLAN has its own gateway IP on its tagged sub-interface (`.10`, `.20`, `.30`, `.40`). However, you MUST run `no shutdown` on the physical parent port.
6. **Q: Why must `encapsulation dot1Q <vlan>` be typed *before* `ip address` on a sub-interface?**
   **A:** A sub-interface cannot accept a Layer 3 IP until IOS knows which `802.1Q` VLAN tag that sub-interface handles.
7. **Q: What cable connects `Router7 Gig0/1` to `Router9 Gig0/1`, and why?**
   **A:** A **Copper Cross-Over** cable, because two routers are *like* devices connecting directly at the same layer.
8. **Q: In `show ip route`, what do the codes `C`, `L`, and `S` mean?**
   **A:** `C` = Directly Connected subnet, `L` = Local interface `/32` host IP on the router itself, and `S` = Static route manually configured with `ip route`.
