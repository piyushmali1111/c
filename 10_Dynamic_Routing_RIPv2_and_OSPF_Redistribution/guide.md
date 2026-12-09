# Experiment 10: Dynamic Routing via RIPv2 & OSPF–RIP Redistribution

## Objective
1. Build and verify **RIPv2** dynamic routing in Cisco Packet Tracer ([ass10_RIP.pkt](ass10_RIP.pkt)) using a 3-router triangle (`R1`, `R2`, `R3`) and a 6-router ring (`Router0`–`Router5`).
2. Prove **OSPF and RIPv2** work together on the same network ([ass10_RIP+OSPF.pkt](ass10_RIP+OSPF.pkt)) through an **ASBR** (Autonomous System Boundary Router) performing mutual route redistribution (**Teacher Condition 6**).
3. Calculate RIP shortest paths in C++ using **hop count only** ([rip_hop_calc.cpp](rip_hop_calc.cpp)) (**Teacher Condition 5**).

---

## 1. Packet Tracer Files & Connections

### Included Packet Tracer Files
| File | Topology | Routing Setup |
| :--- | :--- | :--- |
| [ass10_RIP.pkt](ass10_RIP.pkt) | 3-Router Triangle (`R1`, `R2`, `R3`, `PC0`, `PC1`) | Pure **RIPv2** across all 3 routers |
| [ass10_RIP+OSPF.pkt](ass10_RIP+OSPF.pkt) | 3-Router Triangle (`R1`, `R2` ASBR, `R3`, `PC0`, `PC1`) | **OSPF** (`R1 ↔ R2`) + **RIPv2** (`R2 ↔ R3`) bridged by ASBR `R2` |

### Required Components
| Topology | Components | Qty | Purpose |
| :--- | :--- | :---: | :--- |
| **3-Router Triangle (`ass10_RIP.pkt` / `ass10_RIP+OSPF.pkt`)** | `2911` Routers (`R1`, `R2`, `R3`), `PC-PT` (`PC0`, `PC1`), optional `2960-24TT` Switches (`SW1`, `SW2`) | 3R, 2PC | Redundant triangle with LANs `192.168.1.0/24` & `192.168.3.0/24` |
| **6-Router RIPv2 Ring** | `2911` Routers (`Router0`–`Router5`), `2960-24TT` Switches, `PC-PT` hosts | 6R, 6SW, 24PC | Multi-hop RIPv2 ring convergence & simulation |

### Topology A: 3-Router Triangle Wiring & IP Table (`ass10_RIP.pkt` & `ass10_RIP+OSPF.pkt`)
*(Use **Copper Cross-Over** for direct `Router ↔ Router` and `PC ↔ Router` links, or **Copper Straight-Through** if switches `SW1`/`SW2` sit between PCs and routers as in the triangle diagram.)*

| From Device | Port | To Device | Port | Subnet / Mask | Configured IPs | Role in `ass10_RIP+OSPF.pkt` |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `PC0` | `Fa0` | `R1` *(via `SW1`)* | `Gig0/0` | `192.168.1.0 /24` | `PC0 = .10`, `R1 = .1` | **OSPF Area 0** LAN |
| `R1` | `Gig0/1` | `R2` | `Gig0/0` | `10.0.12.0 /30` | `R1 = .1`, `R2 = .2` | **OSPF Area 0** WAN |
| `R2` | `Gig0/1` | `R3` | `Gig0/1` | `10.0.23.0 /30` | `R2 = .1`, `R3 = .2` | **RIPv2** WAN |
| `R1` | `Gig0/2` | `R3` | `Gig0/2` | `10.0.13.0 /30` | `R1 = .1`, `R3 = .2` | Active in `ass10_RIP.pkt`; **shut down** in `ass10_RIP+OSPF.pkt` so traffic crosses ASBR `R2` |
| `R3` *(via `SW2`)* | `Gig0/0` | `PC1` | `Fa0` | `192.168.3.0 /24` | `R3 = .1`, `PC1 = .10` | **RIPv2** LAN |

**PC Static IP Setup (`Desktop -> IP Configuration`):**
- **`PC0`:** IP `192.168.1.10` | Mask `255.255.255.0` | Default Gateway `192.168.1.1`
- **`PC1`:** IP `192.168.3.10` | Mask `255.255.255.0` | Default Gateway `192.168.3.1`

![Cisco Packet Tracer 3-Router RIP Topology](rip_triangle_topology.png)

### Topology B: 6-Router RIPv2 Ring Wiring
- **Ring WAN Links (`Cross-Over`, `/30` subnets):** `Router0 ↔ Router1` (`10.0.12.0/30`), `Router1 ↔ Router2` (`10.0.23.0/30`), `Router2 ↔ Router3` (`10.0.34.0/30`), `Router3 ↔ Router4` (`10.0.45.0/30`), `Router4 ↔ Router5` (`10.0.56.0/30`), `Router5 ↔ Router0` (`10.0.16.0/30`).
- **LANs (`Straight-Through`):** Each `RouterK Gig0/0` (`192.168.(K+1)0.1/24`) connects to `SwitchK Fa0/24` with 4 PCs (`Fa0/1–Fa0/4`).

![Cisco Packet Tracer 6-Router RIPv2 Ring Topology](rip_topology.png)

---

## 2. Copy-Paste Cisco IOS CLI Configurations

Standalone reference scripts are also saved in [rip_configuration.txt](rip_configuration.txt) and [ospf_rip_redistribution.txt](ospf_rip_redistribution.txt).

### Part A: Pure RIPv2 Triangle ([ass10_RIP.pkt](ass10_RIP.pkt))

**`R1 -> CLI`:**
```cisco
enable
configure terminal
hostname R1
no ip domain-lookup
interface GigabitEthernet0/0
 ip address 192.168.1.1 255.255.255.0
 no shutdown
 exit
interface GigabitEthernet0/1
 ip address 10.0.12.1 255.255.255.252
 no shutdown
 exit
interface GigabitEthernet0/2
 ip address 10.0.13.1 255.255.255.252
 no shutdown
 exit
router rip
 version 2
 no auto-summary
 network 192.168.1.0
 network 10.0.0.0
 exit
end
write memory
```

**`R2 -> CLI`:**
```cisco
enable
configure terminal
hostname R2
no ip domain-lookup
interface GigabitEthernet0/0
 ip address 10.0.12.2 255.255.255.252
 no shutdown
 exit
interface GigabitEthernet0/1
 ip address 10.0.23.1 255.255.255.252
 no shutdown
 exit
router rip
 version 2
 no auto-summary
 network 10.0.0.0
 exit
end
write memory
```

**`R3 -> CLI`:**
```cisco
enable
configure terminal
hostname R3
no ip domain-lookup
interface GigabitEthernet0/0
 ip address 192.168.3.1 255.255.255.0
 no shutdown
 exit
interface GigabitEthernet0/1
 ip address 10.0.23.2 255.255.255.252
 no shutdown
 exit
interface GigabitEthernet0/2
 ip address 10.0.13.2 255.255.255.252
 no shutdown
 exit
router rip
 version 2
 no auto-summary
 network 192.168.3.0
 network 10.0.0.0
 exit
end
write memory
```

---

### Part B: OSPF + RIPv2 Mutual Redistribution ([ass10_RIP+OSPF.pkt](ass10_RIP+OSPF.pkt))

**`R1 -> CLI` (Pure OSPF Area 0 Side):**
```cisco
enable
configure terminal
hostname R1
no ip domain-lookup
no router rip
interface GigabitEthernet0/0
 ip address 192.168.1.1 255.255.255.0
 no shutdown
 exit
interface GigabitEthernet0/1
 ip address 10.0.12.1 255.255.255.252
 no shutdown
 exit
interface GigabitEthernet0/2
 shutdown
 exit
router ospf 1
 router-id 1.1.1.1
 network 192.168.1.0 0.0.0.255 area 0
 network 10.0.12.0 0.0.0.3 area 0
 exit
end
write memory
```

**`R2 -> CLI` (ASBR — Runs BOTH OSPF & RIPv2):**
```cisco
enable
configure terminal
hostname R2
no ip domain-lookup
no router rip
no router ospf 1
interface GigabitEthernet0/0
 ip address 10.0.12.2 255.255.255.252
 no shutdown
 exit
interface GigabitEthernet0/1
 ip address 10.0.23.1 255.255.255.252
 no shutdown
 exit
router ospf 1
 router-id 2.2.2.2
 network 10.0.12.0 0.0.0.3 area 0
 redistribute rip metric 20 subnets
 exit
router rip
 version 2
 no auto-summary
 network 10.0.23.0
 redistribute ospf 1 metric 2
 exit
end
write memory
```

**`R3 -> CLI` (Pure RIPv2 Side):**
```cisco
enable
configure terminal
hostname R3
no ip domain-lookup
no router ospf 1
interface GigabitEthernet0/0
 ip address 192.168.3.1 255.255.255.0
 no shutdown
 exit
interface GigabitEthernet0/1
 ip address 10.0.23.2 255.255.255.252
 no shutdown
 exit
interface GigabitEthernet0/2
 shutdown
 exit
router rip
 version 2
 no auto-summary
 network 192.168.3.0
 network 10.0.23.0
 exit
end
write memory
```

---

### Part C: `Router2` Configuration (6-Router Ring Screenshot)
```cisco
enable
configure terminal
hostname Router2
interface GigabitEthernet0/0
 ip address 192.168.30.1 255.255.255.0
 no shutdown
 exit
interface GigabitEthernet0/1
 ip address 10.0.23.2 255.255.255.252
 no shutdown
 exit
interface GigabitEthernet0/2
 ip address 10.0.34.1 255.255.255.252
 no shutdown
 exit
router rip
 version 2
 no auto-summary
 passive-interface GigabitEthernet0/0
 network 10.0.0.0
 network 192.168.30.0
 exit
end
write memory
```

---

## 3. Verification in CLI & Simulation Mode

1. **For `ass10_RIP.pkt` (Run at `R1#` or `Router2#`):**
   ```cisco
   show ip route rip        ! Look for 'R 192.168.3.0/24 [120/1] via 10.0.13.2'
   show ip protocols        ! Confirms RIPv2, 30s/180s/240s timers, advertised networks
   show ip rip database     ! Shows all learned RIP paths and hop counts
   ```
2. **For `ass10_RIP+OSPF.pkt` (Proving Coexistence):**
   - On `R1#`: `show ip route` &rarr; shows **`O E2 192.168.3.0/24 [110/20] via 10.0.12.2`** (RIP route translated into OSPF).
   - On `R2#`: `show ip protocols` &rarr; shows **both** `"ospf 1"` and `"rip"` running simultaneously.
   - On `R3#`: `show ip route` &rarr; shows **`R 192.168.1.0/24 [120/2] via 10.0.23.1`** (OSPF route translated into RIP with seed metric `2`).
3. **Host Ping (`PC0 -> Desktop -> Command Prompt`):**
   ```text
   ping 192.168.3.10
   ```
4. **Simulation Mode:** Switch bottom-right tab from **Realtime** to **Simulation** &rarr; **Edit Filters &rarr; IPv4** &rarr; enable **`RIP`**, **`OSPF`**, and **`ICMP`** to watch both routing updates and `PC0 → PC1` pings travel across OSPF and RIP.

![Router2 RIP Routing Table and Protocol Verification](rip_cli.png)

![Router2 RIP Database](rip_database_cli.png)

![Packet Tracer RIP and ICMP Simulation](rip_simulation.png)

---

## 4. C++ RIP Hop-Count Calculator ([rip_hop_calc.cpp](rip_hop_calc.cpp))

Models up to `20` routers using unweighted adjacency (`adj[u][v] = 1`) and `INF = 16`, printing each destination's `Next Hop` and hop metric (`0..15` reachable, `16 = Unreachable`).

```powershell
g++ -std=c++11 -Wall -Wextra -Werror rip_hop_calc.cpp -o rip_hop_calc.exe
.\rip_hop_calc.exe
```

```text
Enter number of router nodes (1-20): 3
Enter number of adjacency connections (links): 3
Enter connection 1 (u v): 0 1
Enter connection 2 (u v): 1 2
Enter connection 3 (u v): 0 2

Enter Source Router (0 to 2): 0

------------------------------------------------------------
RIP ROUTING TABLE (Source Router: R0)
Metric: HOP COUNT ONLY (Max: 15 hops, 16 = Infinity/Unreachable)
------------------------------------------------------------
Destination     Next Hop        Metric (Hops)   Status
------------------------------------------------------------
R0              Direct          0               Connected
R1              R1              1               Reachable
R2              R2              1               Reachable
------------------------------------------------------------
```

---

## 5. Explanation of Each Part (Exam & Viva Reference)

### A. What Each RIPv2 CLI Command Does
- `router rip` &rarr; Starts the RIP distance-vector routing process (Bellman-Ford algorithm).
- `version 2` &rarr; Enables **RIPv2**, which sends subnet masks (supporting `/30` VLSM links) and uses multicast `224.0.0.9` instead of RIPv1 broadcasts (`255.255.255.255`).
- `no auto-summary` &rarr; Prevents RIP from collapsing `10.0.12.0/30` and `10.0.13.0/30` into a classful `10.0.0.0/8` summary.
- `network 10.0.0.0` &rarr; Turns RIP on for every interface whose IP begins with `10.x.x.x` and advertises those subnets.
- `passive-interface GigabitEthernet0/0` &rarr; Stops periodic 30-second RIP updates toward host PCs while still advertising that LAN to neighbor routers.
- `no ip domain-lookup` &rarr; Stops the router CLI from freezing on DNS lookups when a command typo occurs.
- `write memory` &rarr; Saves the running configuration from RAM to NVRAM.

### B. How to Read `show ip route rip` & `show ip protocols`
- **`R 192.168.3.0/24 [120/1] via 10.0.13.2, GigabitEthernet0/2`:**
  - `R` = Learned via RIP.
  - `120` = **Administrative Distance (AD)** of RIP (vs `110` for OSPF, `1` for Static, `0` for Connected).
  - `1` = **Metric (Hop Count)** — `1` router hop directly via `R3`, beating the `2`-hop route via `R2`.
- **Equal-Cost Load Balancing (`10.0.23.0/30`):** When two paths have the exact same hop count (`[120/1]`), RIP installs both routes simultaneously.
- **RIP Timers (`show ip protocols`):** Sends updates every **`30` seconds**, marks a silent route invalid after **`180` seconds**, and flushes it after **`240` seconds**.

### C. Teacher Condition 5: Why RIP Uses Hop Count Only (`1–15`, `16 = Infinity`)
- RIP judges routes strictly by **number of router hops** and ignores link bandwidth or delay.
- Only paths of **`1` to `15` hops** are reachable; **`16`** represents **infinity (unreachable)** to prevent count-to-infinity routing loops.
- [rip_hop_calc.cpp](rip_hop_calc.cpp) implements this using **Bellman-Ford** (`n - 1` relaxation rounds) and stores `next_hop[v]` (the immediate neighbor interface out of `src`).

### D. Teacher Condition 6: How OSPF & RIP Work Together (`ass10_RIP+OSPF.pkt`)
- **Why an ASBR is needed:** OSPF (`AD 110`, cost metric) and RIP (`AD 120`, hop count `1–15`) speak different languages. An **ASBR (`R2`)** runs both protocols and performs **mutual route redistribution**:
  - **OSPF &rarr; RIP (`redistribute ospf 1 metric 2`):** A hop-count seed metric (`1–15`, here `2`) is **mandatory**; without it, OSPF's higher cost exceeds `15` and RIP treats those routes as unreachable (`16`).
  - **RIP &rarr; OSPF (`redistribute rip metric 20 subnets`):** Injects RIP subnets into OSPF as External Type-2 (`O E2`) routes while keeping subnet masks intact (`subnets`).
- **Why `Gig0/2` (`R1 ↔ R3`) is shut down in `ass10_RIP+OSPF.pkt`:** Forces traffic to cross `R1 (OSPF) → R2 (ASBR) → R3 (RIPv2)`, proving end-to-end interoperability across both routing domains.

---

## 6. Zero-to-Hero Learning Guide (Concepts, Glossary, Cisco CLI & C++ Logic, and Viva Prep)

### 6.1 The Big Picture (Simple Analogy)

Imagine two towns (`PC0` and `PC1`) separated by a network of routers (`R1`, `R2`, `R3`).

- **Static Routing vs. Dynamic Routing:**
  - **Static Routing** means an administrator hand-types every destination path (`ip route ...`). If a cable breaks, routers never learn about the backup path on their own.
  - **Dynamic Routing** lets routers exchange routing updates automatically so they discover networks and recover from failures without human intervention.
- **Distance-Vector (RIPv2) vs. Link-State (OSPF):**
  - **Distance-Vector (RIPv2 — Part A & `ass10_RIP.pkt`):** Think of **"routing by rumor."** Every `30` seconds, a router hands its whole routing table to its direct neighbors saying *"I can reach network X in 1 hop."* Each router only knows *which neighbor* to hand the packet to and *how many hops* away the destination is—it never sees the full map and ignores link speeds completely!
  - **Link-State (OSPF):** Think of **Google Maps.** Every router shares its links and road speeds (bandwidth) so all routers build the exact same map (LSDB) and run Dijkstra's algorithm to pick the fastest (lowest-cost) path.
- **Why ASBR Redistribution Is a Bilingual Translator (`ass10_RIP+OSPF.pkt`):**
  - `R1` only speaks **OSPF** (ranks paths by *cost* = $10^8/\text{Bandwidth}$, e.g. `20`), while `R3` only speaks **RIPv2** (ranks paths by *hop count* `1–15`). They cannot read each other's updates directly!
  - **`R2` acts as an ASBR (bilingual translator):** It listens to OSPF on `Gig0/0` and RIPv2 on `Gig0/1`, converts OSPF routes into RIP hop counts (`metric 2`), and converts RIP routes into OSPF external costs (`metric 20 subnets`).

---

### 6.2 Beginner's Glossary (Every Term & Keyword Decoded)

| Term / Keyword | Plain-English Meaning | How It Appears in This Lab |
| :--- | :--- | :--- |
| **Hop Count (`1–15`, `16 = infinity`)** | RIP's only metric: the number of routers a packet must cross. `1–15` is reachable; **`16` means infinity (unreachable)**. | Modeled in [rip_hop_calc.cpp](rip_hop_calc.cpp) with `const int INF = 16;`. |
| **Split Horizon & Count-to-Infinity** | If `R1 ↔ R2` breaks, routers without protection could keep bouncing stale hop counts (`2 -> 3 -> 4 ... -> 16`), called **Count-to-Infinity**. **Split Horizon** prevents this by forbidding a router from advertising a route back out the same interface it learned it from. | Combined with max hop `16`, RIP stops infinite loops quickly. |
| **Administrative Distance (AD)** | Trustworthiness score (`0–255`, **lower is preferred**) when multiple protocols know the same route. | Connected = `0`, Static = `1`, **OSPF = `110`**, **RIP = `120`**. |
| **Route Codes (`C`, `L`, `R`, `O`, `O E2`)** | Tags in `show ip route` showing how a route was learned. | `C` = Connected, `L` = Local `/32` IP, `R` = RIPv2 (`[120/hop]`), `O` = OSPF internal, `O E2` = External route redistributed into OSPF (`[110/20]`). |
| **ASBR** | **Autonomous System Boundary Router** — a router sitting on the border between two routing domains, running both protocols and translating routes between them. | `R2` in `ass10_RIP+OSPF.pkt` runs both `router ospf 1` and `router rip`. |
| **Seed Metric** | The artificial starting metric you assign when injecting routes from one protocol into another because their native metrics don't match. | `redistribute ospf 1 metric 2` (gives OSPF routes `2` RIP hops) and `redistribute rip metric 20 subnets` (gives RIP routes OSPF cost `20`). |
| **`subnets` keyword** | Tells OSPF to preserve subnet masks (like `/24` and `/30`) when importing RIP routes; without it, OSPF would only redistribute major classful networks! | `redistribute rip metric 20 subnets` on `R2`. |
| **Router ID & Area 0** | Unique 32-bit OSPF identity (`1.1.1.1`, `2.2.2.2`) and OSPF's mandatory backbone zone (`area 0`). | Configured on `R1` and `R2` in `ass10_RIP+OSPF.pkt`. |
| **Wildcard Mask (`0.0.0.3` vs `255.255.255.252`)** | OSPF's inverse mask (`255.255.255.255 - SubnetMask`) where `0` = must match, `255` = wildcard. RIP uses classful `network` statements (e.g., `network 10.0.0.0`) instead of wildcard masks. | `network 10.0.12.0 0.0.0.3 area 0` (OSPF) vs `network 10.0.0.0` (RIP). |
| **LSA, LSDB, DR/BDR, SPF/Dijkstra** | OSPF terms used on the `R1 ↔ R2` OSPF side: **LSAs** advertise links into the shared **LSDB** map; Ethernet links elect a **DR/BDR** leader; **Dijkstra SPF** computes lowest-cost ($10^8/\text{Bandwidth}$) paths. | `R1` and `R2` form an OSPF adjacency on `10.0.12.0/30` (`Gig0/1 ↔ Gig0/0`). |
| **Timers (RIP vs. OSPF)** | **RIP:** `30s` update, `180s` invalid, `240s` flush (`show ip protocols`). **OSPF:** `10s` Hello, `40s` Dead. | Visible in `show ip protocols` and Simulation mode. |
| **Multicast (`224.0.0.9`, `224.0.0.5`, `224.0.0.6`)** | Special group IPs so routers talk only to routers running that protocol. | **`224.0.0.9`** = RIPv2 updates; `224.0.0.5` = All OSPF routers; `224.0.0.6` = OSPF DR/BDR. |
| **Sniffer** | A passive capture tool (or Packet Tracer's Simulation Event List) that inspects live `RIP`, `OSPF`, and `ICMP` packets on the wire. | Tested in Simulation mode (`Edit Filters -> RIP, OSPF, ICMP`). |

---

### 6.3 Cisco IOS & `C++` Crash Course for This Lab

#### A. Cisco IOS Prompt Hierarchy & Essential Commands
- **`Router>` (User EXEC)** &rarr; type `enable` &rarr; **`Router#` (Privileged EXEC)** &rarr; type `configure terminal` &rarr; **`R1(config)#` (Global Config)** &rarr; **`R1(config-if)#` (Interface Config)** or **`R1(config-router)#` (Routing Protocol Config)**.
- **Essential Commands Used Here:**
  - `no shutdown` — Activates a router interface (`Gig0/2` uses `shutdown` intentionally in `ass10_RIP+OSPF.pkt` to force traffic through `R2`).
  - `passive-interface GigabitEthernet0/0` — Used on `Router2` in the 6-router ring so RIPv2 does not spam `224.0.0.9` updates toward `Switch2` and host PCs, while still advertising `192.168.30.0/24` to neighbor routers.
  - `no auto-summary` — Stops RIPv2 from collapsing `/30` WAN subnets (`10.0.12.0/30`, `10.0.23.0/30`) into a single `10.0.0.0/8` summary.
  - `write memory` — Saves running config (RAM) to startup config (NVRAM).
  - `show ip route` / `show ip route rip` — Displays installed routes, AD, and hop count/cost.
  - `show ip protocols` — Shows active protocols (`"ospf 1"` and `"rip"` on `R2`), timers (`30/180/240`), and redistributed networks.
  - `show ip rip database` — Shows all raw RIP routes and hop counts learned from neighbors before/after table selection.
  - `show ip ospf neighbor` — Confirms `R1` and `R2` reached OSPF `FULL` adjacency on the OSPF side.

#### B. Reading [rip_hop_calc.cpp](rip_hop_calc.cpp) Line by Line (Bellman-Ford)
Even with zero C++ background, here is how [rip_hop_calc.cpp](rip_hop_calc.cpp) simulates RIP routing:

- **Constants (`MAX_NODES = 20`, `INF = 16`):** Supports up to `20` routers (`R0`–`R19`) and sets `16` as RIP's infinity limit.
- **Unweighted Adjacency Matrix (`int adj[MAX_NODES][MAX_NODES]`):** Stores `1` if two routers share a link (`adj[u][v] = 1; adj[v][u] = 1;`) and `0` otherwise. Unlike [ospf_cost_calc.cpp](ospf_cost_calc.cpp) (which uses Dijkstra with bandwidth costs and `999999` as infinity), RIP ignores bandwidth—every link costs `1` hop.
- **State Arrays (`dist[MAX_NODES]`, `next_hop[MAX_NODES]`):**
  - `dist[i]` starts at `INF` (`16`) for all nodes except `dist[src] = 0`.
  - `next_hop[i]` records **only the first neighbor out of `src`** needed to reach `i` (`next_hop[src] = src`, others `-1`). That matches real RIP routing tables, which only store the immediate next hop!
- **Bellman-Ford Relaxation (`for (int step = 0; step < n - 1; step++)`):**
  Why `n - 1` rounds? In a network of `n` routers, the longest loop-free path has at most `n - 1` hops. Each round mimics routers sharing their tables with neighbors:
  1. For every already-reachable router `u` (`dist[u] < INF`), check every neighbor `v` (`adj[u][v] == 1`).
  2. Compute `candidate = dist[u] + 1`. If `candidate < dist[v]`:
     - If `candidate > 15`, clamp `dist[v] = INF` (`16`) and `next_hop[v] = -1` (unreachable).
     - Otherwise, update `dist[v] = candidate` and set `next_hop[v] = (u == src) ? v : next_hop[u];` (if `u` is `src` itself, the first hop is `v`; otherwise, follow whatever first hop gets us to `u`).

---

### 6.4 Step-by-Step Worked Dry Run

#### A. Bellman-Ford Dry Run in [rip_hop_calc.cpp](rip_hop_calc.cpp)
Let's trace a 3-router linear path (`n = 3`: `0 -- 1 -- 2`) from `src = 0` (`R0`=`R1`, `R1`=`R2`, `R2`=`R3`), matching `ass10_RIP+OSPF.pkt` where `R1 <-> R3` is shut down!
- **Init:** `dist = [0, 16, 16]`, `next_hop = [0, -1, -1]`.
- **Round 1 (`step = 0`):**
  - `u = 0` (`dist[0] = 0 < 16`): neighbor `v = 1` has `adj[0][1] == 1`. `candidate = 0 + 1 = 1 < 16` &rarr; `dist[1] = 1`, `next_hop[1] = 1` (since `u == src`).
  - `u = 1` (`dist[1] = 1 < 16`, updated in-place): neighbor `v = 2` has `adj[1][2] == 1`. `candidate = 1 + 1 = 2 < 16` &rarr; `dist[2] = 2`, `next_hop[2] = next_hop[1] = 1`.
- **Round 2 (`step = 1`):** No smaller hop counts found; arrays stay `dist = [0, 1, 2]`, `next_hop = [0, 1, 1]`.
- **Output:** `R0 -> Direct (0 hops)`, `R1 -> Next Hop R1 (1 hop)`, `R2 -> Next Hop R1 (2 hops)`.

#### B. Packet Trace Across ASBR `R2` (`PC0 -> R1 -> R2 -> R3 -> PC1` in `ass10_RIP+OSPF.pkt`)
1. **`PC0` (`192.168.1.10`) pings `PC1` (`192.168.3.10`):** Since `192.168.3.10` is outside `192.168.1.0/24`, `PC0` sends the packet to its Default Gateway `R1` (`192.168.1.1`).
2. **At `R1` (OSPF side):** `R1` checks `show ip route` and finds `O E2 192.168.3.0/24 [110/20] via 10.0.12.2`. `R2` had previously translated `R3`'s RIP route into OSPF with AD `110` and seed metric `20`. `R1` forwards the packet out `Gig0/1` to `R2` (`10.0.12.2`).
3. **At `R2` (ASBR):** `R2` sits directly on `10.0.12.0/30` (OSPF) and `10.0.23.0/30` (RIPv2). Its routing table has `R 192.168.3.0/24 [120/1] via 10.0.23.2`, so it switches the packet out `Gig0/1` to `R3` (`10.0.23.2`).
4. **At `R3` (RIPv2 side) & Return Reply:** `R3` delivers the ICMP Echo Request out `Gig0/0` (`192.168.3.0/24`) to `PC1`. When `PC1` replies to `192.168.1.10`, `R3` checks its RIP table, sees **`R 192.168.1.0/24 [120/2] via 10.0.23.1`** (injected by `R2` using `redistribute ospf 1 metric 2`), and routes the reply back through `R2 -> R1 -> PC0`!

---

### 6.5 "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Modification Recipes
1. **Change the RIP or OSPF Seed Metric on ASBR `R2`:**
   - Change RIP hop seed from `2` to `5`: under `router rip` &rarr; `redistribute ospf 1 metric 5`. (`R3` will then show `[120/5]`.)
   - Change OSPF external cost from `20` to `50`: under `router ospf 1` &rarr; `redistribute rip metric 50 subnets`. (`R1` will then show `[110/50]`.)
2. **Restore the Direct `R1 ↔ R3` Link in `ass10_RIP.pkt` vs `ass10_RIP+OSPF.pkt`:**
   - In pure RIP (`ass10_RIP.pkt`), keeping `Gig0/2` `no shutdown` lets `R1` reach `192.168.3.0/24` in `1` hop (`[120/1] via 10.0.13.2`).
   - In `ass10_RIP+OSPF.pkt`, `Gig0/2` must stay `shutdown` unless both sides are placed in the same routing protocol—otherwise `R1` (OSPF) and `R3` (RIP) won't talk across `Gig0/2`.
3. **Stop RIP Updates from Reaching Host PCs (`passive-interface` vs `shutdown`):**
   ```cisco
   router rip
    passive-interface GigabitEthernet0/0
   ```
   - `passive-interface` stops `224.0.0.9` RIP broadcasts/multicasts to PCs while keeping `192.168.1.0/24` reachable; `shutdown` disables the entire port and disconnects the PCs.
4. **Add a 4th Router (`R4`):**
   - **In C++:** Enter `4` nodes (`R0`–`R3`), add the new link (e.g., `2 3`), and watch `dist[3]` become `3` hops from `R0`.
   - **In Packet Tracer:** Attach `R4` to `R3` using a new `/30` subnet (e.g., `10.0.34.0/30`), enable `router rip` + `version 2` + `no auto-summary`, and add `network 10.0.0.0`.

#### Viva Questions & Answers

1. **Q: Why do we use `version 2` and `no auto-summary` in RIP?**
   **A:** RIPv1 is classful (does not send subnet masks) and broadcasts to `255.255.255.255`. `version 2` sends `/30` VLSM subnet masks via multicast `224.0.0.9`, and `no auto-summary` stops RIP from merging `10.0.12.0/30` and `10.0.23.0/30` into `10.0.0.0/8`.
2. **Q: Why is `metric 2` mandatory in `redistribute ospf 1 metric 2` on `R2`?**
   **A:** OSPF link costs can exceed `15`, and RIP treats any metric `>= 16` as infinity (unreachable). Providing an explicit seed metric (`2`) inside `1–15` lets RIP accept and advertise OSPF routes.
3. **Q: What does the `subnets` keyword do in `redistribute rip metric 20 subnets`?**
   **A:** Without `subnets`, Cisco IOS OSPF only redistributes classful major networks and silently drops subnetted links like `10.0.23.0/30`.
4. **Q: Explain `O E2 192.168.3.0/24 [110/20]` on `R1`.**
   **A:** `O E2` means OSPF External Type-2 (imported from RIP by ASBR `R2`), `110` is OSPF's Administrative Distance, and `20` is the seed cost set during redistribution.
5. **Q: Why is RIP's maximum hop count `15`?**
   **A:** `16` represents infinity (unreachable). Keeping the cap small limits how long a **count-to-infinity** routing loop can persist when a link fails.
6. **Q: What are RIP's default timers shown in `show ip protocols`?**
   **A:** Update every **`30` seconds**, Invalid after **`180` seconds**, and Flush from the routing table after **`240` seconds**.
7. **Q: If a router learns the same prefix from both OSPF and RIP, which one wins?**
   **A:** OSPF wins because it has a lower **Administrative Distance** (`110` vs. RIP's `120`).
8. **Q: In `rip_hop_calc.cpp`, why does the outer Bellman-Ford loop run `n - 1` times?**
   **A:** Any shortest loop-free path across `n` routers can contain at most `n - 1` edges (hops), so `n - 1` relaxation rounds guarantee all reachable hop counts converge.
9. **Q: How does `next_hop[v] = (u == src) ? v : next_hop[u];` work in `rip_hop_calc.cpp`?**
   **A:** If `u` is the source router itself, `v` is an immediate neighbor, so the first hop is `v`. Otherwise, to reach `v` via `u`, we leave `src` through whichever immediate neighbor (`next_hop[u]`) already leads to `u`.
