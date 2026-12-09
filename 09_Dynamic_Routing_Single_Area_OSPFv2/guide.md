# Experiment 9: Dynamic Routing via Single-Area OSPFv2 (Cisco Packet Tracer + C++)

## Objective
Build a 3-router triangle network in Cisco Packet Tracer running **Single-Area OSPFv2 (Area 0)**, optionally insert an inline **Packet Sniffer (`Sniffer0`)** to inspect OSPF Hellos/LSAs, verify shortest-path routing with `ping`, and verify OSPF cost math in C++ ([ospf_cost_calc.cpp](ospf_cost_calc.cpp)).

![OSPFv2 3-Router Triangle Topology](ospf_triangle_topology.png)

---

## 1. Devices to Drag onto Canvas (Bottom-Left Palette)
| Category in Packet Tracer | Model | Label | Qty | Purpose |
| :--- | :--- | :--- | :---: | :--- |
| **Network Devices &rarr; Routers** | `2911` *(has 3 built-in `Gig0/0–0/2` ports)* | `R1`, `R2`, `R3` | 3 | Triangle routers sharing Area `0` topology |
| **End Devices** | `PC-PT` | `PC1`, `PC2` | 2 | Source & destination hosts on opposite LANs |
| **End Devices** *(Optional Sniffer Lab)* | `Sniffer` | `Sniffer0` | 1 | Captures live OSPF Hellos, LSAs & ICMP frames |
| **Connections** | **Copper Cross-Over** (dashed black line) | — | 5 | Connects *like* Ethernet/Router devices (`Router &harr; Router`, `PC &harr; Router` directly with no switch) |

> **Note:** [ospf_cisco_config.txt](ospf_cisco_config.txt) and [ass9_ospf.pkt](ass9_ospf.pkt) also provide the classic `2811` Serial (`Se0/0/0`, `Se0/0/1`, `Fa0/0`) variant with `clock rate 64000`. The CLI below matches the **Cisco 2911 GigabitEthernet** topology shown in both screenshots directly.

---

## 2. Exact Port-to-Port Wiring & IP Addressing Table
| From Device | Source Port | Cable Type | To Device | Destination Port | Link Network / Mask | Wildcard Mask (`area 0`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `PC1` | `FastEthernet0` | **Copper Cross-Over** | `R1` | `GigabitEthernet0/0` | `192.168.1.0 /24` (`PC1=.10`, `R1=.1`) | `0.0.0.255` |
| `R1` | `GigabitEthernet0/1` | **Copper Cross-Over** | `R2` | `GigabitEthernet0/0` | `10.0.12.0 /30` (`R1=.1`, `R2=.2`) | `0.0.0.3` |
| `R2` | `GigabitEthernet0/1` | **Copper Cross-Over** | `R3` | `GigabitEthernet0/1` | `10.0.23.0 /30` (`R2=.1`, `R3=.2`) | `0.0.0.3` |
| `R1` | `GigabitEthernet0/2` | **Copper Cross-Over** | `R3` | `GigabitEthernet0/2` | `10.0.13.0 /30` (`R1=.1`, `R3=.2`) | `0.0.0.3` |
| `R3` | `GigabitEthernet0/0` | **Copper Cross-Over** | `PC2` | `FastEthernet0` | `192.168.3.0 /24` (`R3=.1`, `PC2=.10`) | `0.0.0.255` |

### Adding Inline `Sniffer0` (Optional — Matches Second Screenshot)
Delete the direct `R1 Gig0/2 &harr; R3 Gig0/2` cable and rewire through `Sniffer0` (`End Devices -> Sniffer`) using **Copper Straight-Through** cables:
- `R1 GigabitEthernet0/2` &mdash;[Copper Straight-Through]&rarr; `Sniffer0 Port0` (`Eth0`)
- `Sniffer0 Port1` (`Eth1`) &mdash;[Copper Straight-Through]&rarr; `R3 GigabitEthernet0/2`
- Click **`Sniffer0` &rarr; GUI** tab &rarr; click **Edit Filters** &rarr; enable **`OSPF`** and **`ICMP`** (under IPv4) to see live `Hello` packets (`224.0.0.5`) and pings!

![OSPFv2 Topology with In-Line Packet Sniffer](ospf_sniffer_topology.png)

---

## 3. Step 1 — Configure PC1 and PC2 Static IPs (GUI)
1. Click **`PC1`** &rarr; **Desktop** &rarr; **IP Configuration** &rarr; **Static**:
   - **IPv4 Address:** `192.168.1.10`
   - **Subnet Mask:** `255.255.255.0`
   - **Default Gateway:** `192.168.1.1` *(points to `R1 Gig0/0`)*
2. Click **`PC2`** &rarr; **Desktop** &rarr; **IP Configuration** &rarr; **Static**:
   - **IPv4 Address:** `192.168.3.10`
   - **Subnet Mask:** `255.255.255.0`
   - **Default Gateway:** `192.168.3.1` *(points to `R3 Gig0/0`)*

---

## 4. Step 2 — Configure `R1`, `R2`, and `R3` via CLI

For each router: click the router &rarr; **CLI** tab &rarr; answer **`no`** to the initial configuration dialog &rarr; paste its block cleanly.

### What Each OSPF Command Means
- `router ospf 1` &rarr; starts OSPFv2 process ID `1`.
- `router-id X.X.X.X` &rarr; sets a unique 32-bit OSPF identity (`1.1.1.1`, `2.2.2.2`, `3.3.3.3`).
- `network <net> <wildcard> area 0` &rarr; turns OSPF on for every interface inside `<net>` and puts all 3 routers into backbone **`area 0`**. Wildcard mask is `255.255.255.255 - SubnetMask` (`/24` &rarr; `0.0.0.255`, `/30` &rarr; `0.0.0.3`).

### `R1 -> CLI` (Router ID `1.1.1.1`)
```cisco
enable
configure terminal
hostname R1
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
router ospf 1
 router-id 1.1.1.1
 network 192.168.1.0 0.0.0.255 area 0
 network 10.0.12.0 0.0.0.3 area 0
 network 10.0.13.0 0.0.0.3 area 0
 exit
end
write memory
```

### `R2 -> CLI` (Router ID `2.2.2.2`)
```cisco
enable
configure terminal
hostname R2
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
 network 10.0.23.0 0.0.0.3 area 0
 exit
end
write memory
```

### `R3 -> CLI` (Router ID `3.3.3.3`)
```cisco
enable
configure terminal
hostname R3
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
router ospf 1
 router-id 3.3.3.3
 network 192.168.3.0 0.0.0.255 area 0
 network 10.0.23.0 0.0.0.3 area 0
 network 10.0.13.0 0.0.0.3 area 0
 exit
end
write memory
```

> **If using Serial `2811` routers instead:** Open [ospf_cisco_config.txt](ospf_cisco_config.txt) for `FastEthernet0/0` + `Serial0/0/0` / `Serial0/0/1` commands with `clock rate 64000`.

---

## 5. Step 3 — Verify OSPF Adjacency, Routes & End-to-End Ping

1. Click **Fast Forward Time (`Alt+D`)** twice so OSPF DR/BDR election completes (~40s simulated time).
2. **On `R1#` CLI:**
   ```cisco
   show ip ospf neighbor     ! Both 2.2.2.2 and 3.3.3.3 must show State: FULL
   show ip route ospf        ! Look for 'O 192.168.3.0/24 [110/2] via 10.0.13.2, Gig0/2'
   show ip ospf database     ! Lists shared Link-State Advertisements (LSAs)
   ```
3. **On `PC1` &rarr; Desktop &rarr; Command Prompt:**
   ```text
   ping 192.168.3.10
   ```
   *(First ping packet may timeout due to ARP; remaining 3 replies succeed!)*
4. **Test Dynamic Failover (Viva Proof):** Delete the `R1 &harr; R3` link or run `shutdown` on `R1 Gig0/2` &rarr; run `show ip route ospf` again &rarr; OSPF automatically reroutes traffic via upper backup path `R1 &rarr; R2 &rarr; R3`!

---

## 6. C++ Dijkstra Link-Cost Calculator
- [ospf_cost_calc.cpp](ospf_cost_calc.cpp) — Shortest-path routing calculator using cumulative OSPF link cost ($10^8 / \text{Bandwidth}$).

```powershell
g++ -std=c++11 ospf_cost_calc.cpp -o ospf_cost_calc.exe
.\ospf_cost_calc.exe
```

---

## 7. Zero-to-Hero Learning Guide (Concepts, Glossary, Cisco CLI & C++ Logic, and Viva Prep)

### 7.1 The Big Picture (Simple Analogy)

Imagine you need to drive from City A (`PC1`) to City C (`PC2`) across a network of highways (`R1`, `R2`, `R3`).

- **Static Routing vs. Dynamic Routing:**
  - **Static Routing** is like printing paper turn-by-turn directions (`ip route ...`). If a bridge collapses on the direct road (`R1 ↔ R3`), nobody updates the paper—your packets keep hitting a dead end until an engineer manually types new routes on every router.
  - **Dynamic Routing** gives routers a live GPS that talks to other routers. If a link goes down, routers automatically discover the failure and switch to a backup road (`R1 → R2 → R3`).
- **Link-State (OSPF) vs. Distance-Vector (RIP):**
  - **Distance-Vector (RIP)** is like asking neighbors for rumors at each intersection: *"My neighbor says City C is 2 turns away, I don't know the road widths or what the rest of the map looks like."* It only counts **hops (routers crossed)**, treating a slow dial-up wire and a 1 Gbps fiber cable as equal!
  - **Link-State (OSPF — used in this lab)** is like **sharing a complete Google Maps view** with every router in the same area. Each router announces its directly attached roads and their speed limits (bandwidth) using **LSAs**. Every router stores the identical full map (**LSDB**) and independently runs **Dijkstra's Shortest Path First (SPF)** algorithm to pick the **fastest (lowest-cost) path**.

---

### 7.2 Beginner's Glossary (Every Term & Keyword Decoded)

| Term / Keyword | Plain-English Meaning | How It Appears in This Lab |
| :--- | :--- | :--- |
| **Router ID (RID)** | A unique 32-bit name (`X.X.X.X` format, like an IPv4 address) that identifies a router inside OSPF. | Set explicitly with `router-id 1.1.1.1` (`R1`), `2.2.2.2` (`R2`), `3.3.3.3` (`R3`). |
| **Area 0 (Backbone Area)** | The central "core" zone of OSPF. All routers in a single-area design must belong to Area `0` so they share the exact same topology map. | `network 10.0.12.0 0.0.0.3 area 0` puts interfaces into Area `0`. |
| **Wildcard Mask** | An **inverse** subnet mask telling OSPF which bits of an IP address must match (`0` = must match exactly, `255` = ignore / don't care). Calculated as `255.255.255.255 - SubnetMask`. | `/24` (`255.255.255.0`) &rarr; `0.0.0.255`; `/30` (`255.255.255.252`) &rarr; `0.0.0.3`. |
| **LSA (Link-State Advertisement)** | A small status postcard a router sends describing its own interfaces, IP subnets, and link costs. | Viewed via `show ip ospf database`. |
| **LSDB (Link-State Database)** | The complete collection of all LSAs in Area `0`. Every router in Area `0` has an **identical** LSDB. | Built automatically once neighbors reach `FULL` state. |
| **DR / BDR** | **Designated Router / Backup Designated Router.** On shared Ethernet links, routers elect one leader (`DR`) and one deputy (`BDR`) so everyone doesn't flood duplicate LSAs to everyone else. | Election takes up to 40s (why we press `Alt+D` twice); `show ip ospf neighbor` shows `FULL/DR` or `FULL/BDR`. |
| **SPF / Dijkstra** | The graph algorithm OSPF runs on the LSDB to find the minimum total-cost path from itself to every destination subnet. | Implemented in [ospf_cost_calc.cpp](ospf_cost_calc.cpp). |
| **Hello / Dead Timers** | OSPF sends a tiny `Hello` heartbeat every **`10` seconds** on Ethernet links. If no `Hello` arrives for **`40` seconds** (Dead timer = 4 × Hello), the neighbor is declared dead and routes are recalculated. | Seen as `OSPF Hello` packets in `Sniffer0` (`224.0.0.5`). |
| **Bandwidth & Cost** | OSPF rates each link using $\text{Cost} = 10^8 / \text{Bandwidth (bps)}$ (minimum `1`). Higher speed = lower cost = more preferred. | `100 Mbps` (`FastEthernet`) = `1`; `1 Gbps` (`GigabitEthernet`) = `0.1` &rarr; clamped to `1`; `64 kbps` serial (`clock rate 64000`) = `1562`. |
| **Administrative Distance (AD)** | A trustworthiness score (`0–255`, **lower wins**) used when a router learns the same subnet from multiple sources. | Connected = `0`, Static = `1`, **OSPF = `110`**, RIP = `120`. |
| **Route Codes (`C`, `L`, `O`, `O E2`, `R`)** | Single-letter tags in `show ip route` telling you *how* the router learned that network. | `C` = Connected subnet, `L` = Local interface IP (`/32`), `O` = OSPF intra-area route, `O E2` = External route redistributed into OSPF, `R` = RIP route. |
| **Hop Count (`1–15`, `16 = infinity`)** | How RIP (not OSPF) measures distance—strictly by number of routers crossed. `16` means unreachable. | OSPF ignores hop count and uses cumulative link cost instead; RIP's hop limit is contrasted in Experiment 10. |
| **Split Horizon & Count-to-Infinity** | Loop-prevention concept mainly used in distance-vector protocols (RIP): never advertise a route back out the same interface you learned it from; stops routers from incrementing metrics to infinity (`16`) during link failures. | OSPF avoids routing loops naturally because every router has the full Area `0` map (LSDB) and runs SPF. |
| **ASBR & Seed Metric (`subnets`)** | An **Autonomous System Boundary Router** bridges OSPF with another protocol (like RIP), translating routes using a starting **seed metric** and the `subnets` keyword so non-classful subnets aren't dropped. | Not used in pure single-area OSPF (Exp 09), but essential when connecting OSPF to RIP in Experiment 10. |
| **Multicast (`224.0.0.5`, `224.0.0.6`, `224.0.0.9`)** | Special group IP addresses so routers only talk to other routers without bothering PCs. | `224.0.0.5` = All OSPF routers (`Hello`s); `224.0.0.6` = OSPF DR/BDR updates; (`224.0.0.9` is reserved for RIPv2). |
| **Sniffer (`Sniffer0`)** | An inline passive wiretap device in Packet Tracer that captures live frames passing between `R1 Gig0/2` and `R3 Gig0/2`. | Used in the optional Sniffer lab to inspect `OSPF` Hellos and `ICMP` pings. |

---

### 7.3 Cisco IOS & `C++` Crash Course for This Lab

#### A. Cisco IOS Prompt Hierarchy & Essential Commands
Cisco routers have nested modes—think of them like folders you enter and `exit`:
1. **`Router>` (User EXEC Mode):** Read-only, basic view. Type `enable` to elevate.
2. **`Router#` (Privileged EXEC Mode):** Run diagnostic `show` commands, `ping`, and save config.
   - `show ip ospf neighbor` — Confirms neighbors reached `FULL` state (LSDBs synced).
   - `show ip route` / `show ip route ospf` — Prints the routing table; e.g. `O 192.168.3.0/24 [110/2] via 10.0.13.2, Gig0/2` means OSPF (`O`), AD `110`, cumulative cost `2`, next hop `10.0.13.2`.
   - `show ip ospf database` — Displays the LSAs inside the router's LSDB.
   - `show ip protocols` — Shows active routing processes (`ospf 1`), Router ID, and advertised networks.
   - *(Note: `show ip rip database` is for RIPv2 labs and is empty unless RIP is enabled.)*
   - `write memory` — Copies running config (RAM) to startup config (NVRAM) so work survives a reboot.
3. **`R1(config)#` (Global Configuration Mode):** Entered with `configure terminal`. Changes affect the whole router (`hostname R1`).
4. **`R1(config-if)#` (Interface Mode):** Entered with `interface GigabitEthernet0/0`.
   - `no shutdown` — Turns the port **ON** (Cisco router ports are administratively down by default!).
   - `ip ospf cost <val>` — Manually overrides the bandwidth-derived OSPF cost on that port.
5. **`R1(config-router)#` (Router Protocol Mode):** Entered with `router ospf 1`.
   - `passive-interface GigabitEthernet0/0` — Stops sending OSPF `Hello` multicast packets out toward `PC1`/`PC2` (saving CPU and preventing rogue routers on the LAN) while **still advertising** `192.168.1.0/24` into OSPF!

#### B. Reading [ospf_cost_calc.cpp](ospf_cost_calc.cpp) Line by Line
You do not need prior C++ experience to understand how [ospf_cost_calc.cpp](ospf_cost_calc.cpp) implements Dijkstra's algorithm:

- **Graph Storage (`int cost[20][20]`):**
  A 2D grid (adjacency matrix) supporting up to `20` routers (`R0` to `R19`). `cost[u][v]` stores the link cost between router `u` and router `v`. Self-links (`i == j`) are `0`; missing links are initialized to `999999` (our `INF` sentinel—chosen instead of `INT_MAX` so `dist[u] + cost[u][v]` never causes integer overflow!). *(Note: Larger production implementations often use a `struct Edge`, an adjacency list `vector<vector<Edge>> adj`, and a `priority_queue` min-heap, whereas this lab uses a clean `20x20` matrix and linear scan for clarity.)*
- **Cost Formula (`100000000LL / bw`):**
  In Mode `1`, bandwidth is read as a 64-bit integer (`long long bw`) because Gigabit speeds (`1000000000` bps) are huge. `100000000LL / bw` computes $10^8 / \text{Bandwidth}$, and `if (c < 1) c = 1;` ensures links faster than `100 Mbps` never get cost `0`.
- **Three Tracking Arrays:**
  - `int dist[20]` — Best known total cost from `src` to each router `i` so far.
  - `bool visited[20]` — Marks `true` once a router's absolute shortest path is finalized (locked in).
  - `int parent[20]` — Stores the *previous router* on the best path to `i` (initialized to `src` for direct neighbors and `-1` otherwise) so we can trace the full route afterward.
- **Dijkstra's Greedy Selection & Relaxation Loop (`count = 0` to `n - 2`):**
  1. Scan all unvisited routers (`!visited[i]`) to find the one (`u`) with the smallest `dist[i]` (`minDist`).
  2. Mark `visited[u] = true` (no shorter path to `u` can exist because all link costs are non-negative).
  3. **Relaxation:** Check every unvisited neighbor `v` of `u`. If going through `u` is cheaper (`dist[u] + cost[u][v] < dist[v]`), update `dist[v]` and set `parent[v] = u`.
- **Path Reconstruction (`vector<int> path`):**
  Starting at destination `curr = i`, follow `curr = parent[curr]` backward until `-1`, pushing each router ID into `path`. Printing `path` in reverse (`path.size() - 1` down to `0`) outputs `R0 -> R1 -> R2`.

---

### 7.4 Step-by-Step Worked Dry Run

#### Case A: Bandwidth-Based Cost Selection in [ospf_cost_calc.cpp](ospf_cost_calc.cpp) (`R0`, `R1`, `R2`)
Suppose our 3 routers (`R0`=`R1` in PT, `R1`=`R2` in PT, `R2`=`R3` in PT) have:
- Link `0 1` (`100000000` bps / 100 Mbps) &rarr; `cost[0][1] = 100000000 / 100000000 = 1`
- Link `1 2` (`100000000` bps / 100 Mbps) &rarr; `cost[1][2] = 1`
- Link `0 2` (`10000000` bps / 10 Mbps) &rarr; `cost[0][2] = 100000000 / 10000000 = 10`
- Source = `0` (`R0`).

| Step | Action | `dist[0]` | `dist[1]` | `dist[2]` | `parent[]` | `visited[]` |
| :--- | :--- | :---: | :---: | :---: | :--- | :--- |
| **Init** | Direct edges from `R0` | `0` | `1` | `10` | `[-1, 0, 0]` | `[T, F, F]` |
| **Iter 1** | Pick unvisited min: **`u = 1`** (`dist[1] = 1`). Relax neighbor `v = 2`: `dist[1] + cost[1][2] = 1 + 1 = 2 < 10`! Update! | `0` | `1` | **`2`** | `[-1, 0, 1]` | `[T, T, F]` |
| **Iter 2** | Pick unvisited min: **`u = 2`** (`dist[2] = 2`). No unvisited neighbors improve. | `0` | `1` | `2` | `[-1, 0, 1]` | `[T, T, T]` |

**Result:** Even though `R0 -> R2` is 1 physical wire (`cost = 10`), OSPF picks the 2-hop `100 Mbps` path `R0 -> R1 -> R2` because its cumulative cost (`1 + 1 = 2`) is cheaper!

#### Case B: Default Packet Tracer `2911` Topology & Failover
- In Packet Tracer, all three `2911` WAN links are `GigabitEthernet` (`1000 Mbps`). Because $10^8 / 10^9 = 0.1$ clamps to **`1`**, every link has OSPF cost `1`:
  - Direct path `R1 -> R3 -> PC2 LAN` = `1 (Gig0/2) + 1 (R3 Gig0/0) = 2` &rarr; appears on `R1` as `O 192.168.3.0/24 [110/2] via 10.0.13.2, GigabitEthernet0/2`.
  - Upper path `R1 -> R2 -> R3 -> PC2 LAN` = `1 + 1 + 1 = 3` (kept as backup in LSDB).
- **Dynamic Failover:** When you run `shutdown` on `R1 Gig0/2`, `R1` and `R3` immediately lose adjacency on `10.0.13.0/30`, flood updated LSAs across Area `0`, re-run SPF, and install `[110/3] via 10.0.12.2, GigabitEthernet0/1` (`R1 → R2 → R3`) automatically!

---

### 7.5 "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Modification Recipes
1. **Make OSPF distinguish between `100 Mbps` (`FastEthernet`) and `1 Gbps` (`GigabitEthernet`):**
   Currently both get cost `1` because the default reference bandwidth is $10^8$ bps (`100 Mbps`). Change it to `1000 Mbps` on **all** routers in `router ospf 1`:
   ```cisco
   router ospf 1
    auto-cost reference-bandwidth 1000
   ```
   *(Now `1 Gbps` = cost `1`, `100 Mbps` = cost `10`.)*
2. **Force `R1 -> R2 -> R3` as the primary path WITHOUT deleting the `R1 <-> R3` cable:**
   Increase the direct link's cost on both ends (`R1 Gig0/2` and `R3 Gig0/2`) so `cost > 2`:
   ```cisco
   interface GigabitEthernet0/2
    ip ospf cost 50
   ```
3. **Stop OSPF Hellos from going to `PC1` / `PC2` (Best Practice):**
   ```cisco
   router ospf 1
    passive-interface GigabitEthernet0/0
   ```
   *(Contrast with `shutdown`: `shutdown` kills the whole port and stops PC traffic; `passive-interface` keeps the LAN working and advertised in OSPF, and only silences `Hello` packets on that port.)*
4. **Add a 4th router (`R4`):**
   - **In C++:** Enter `4` routers, add the extra links connecting `R3` (node `3`), and run.
   - **In Packet Tracer:** Connect `R4` with a new `/30` subnet (e.g., `10.0.34.0/30`, wildcard `0.0.0.3`), assign a unique `router-id 4.4.4.4`, and advertise its subnets under `router ospf 1` with `area 0`.

#### Viva Questions & Answers

1. **Q: Why does OSPF use `0.0.0.3` instead of `255.255.255.252` in the `network` command?**
   **A:** OSPF uses a **wildcard mask** (`255.255.255.255 - SubnetMask`). For a `/30` subnet (`255.255.255.252`), `255.255.255.255 - 255.255.255.252 = 0.0.0.3`, meaning the first 30 bits must match and the last 2 host bits can vary.
2. **Q: What does `[110/2]` mean in `O 192.168.3.0/24 [110/2]`?**
   **A:** `O` means learned via OSPF, `110` is OSPF's **Administrative Distance** (trust level), and `2` is the **cumulative OSPF cost** to reach `192.168.3.0/24` (`1` for `R1→R3` WAN + `1` for `R3` LAN).
3. **Q: Why can't two routers share the same `router-id`?**
   **A:** OSPF uses the Router ID to identify who originated each LSA in the LSDB. Duplicate Router IDs confuse the SPF topology graph and prevent neighbor adjacencies from forming.
4. **Q: What happens during `FULL` state in `show ip ospf neighbor`?**
   **A:** Both routers have finished exchanging all LSAs and their Link-State Databases (LSDBs) are 100% synchronized.
5. **Q: What are OSPF's Hello/Dead timers and multicast addresses?**
   **A:** On Ethernet links, `Hello` = `10s`, `Dead` = `40s`. OSPF multicasts to `224.0.0.5` (All OSPF Routers) and `224.0.0.6` (DR/BDR).
6. **Q: Why is `if (c < 1) c = 1;` needed in `ospf_cost_calc.cpp`?**
   **A:** In integer division, `100000000LL / 1000000000` (1 Gbps) truncates to `0`. OSPF forbids zero-cost links, so anything `< 1` is clamped to `1`.
7. **Q: Why did `ospf_cost_calc.cpp` initialize `cost[i][j]` to `999999` instead of `INT_MAX`?**
   **A:** Adding `dist[u] + cost[u][v]` when either value is `INT_MAX` causes signed integer overflow (wrapping to negative numbers and breaking Dijkstra). `999999` safely acts as infinity without overflowing.
8. **Q: Why do we use Copper Cross-Over cables between `R1`, `R2`, `R3`, and directly to `PC1`/`PC2`?**
   **A:** Routers and PCs transmit and receive on the same Ethernet pins ("like devices"), so without an intermediate switch, a cross-over cable swaps TX/RX pairs. When `Sniffer0` is inserted inline, it behaves like a hub/bridge port, so Straight-Through cables are used.
