# Experiment 3: Switch & Router Configuration and Port Assignment (Cisco Packet Tracer)

## Objective
Build a LAN topology in Cisco Packet Tracer with a **Cisco 1941 Router (`Router1`)**, a **Cisco 2960-24TT Switch (`Switch0`)**, and two PCs (`PC0`, `PC1`). Configure switch port modes (`access` / `VLAN` / `trunk`) via `Switch0`'s CLI, configure the Default Gateway (`192.168.1.254/24`) via `Router1`'s CLI, and verify end-to-end connectivity.

![Cisco Packet Tracer Switch and Router Topology](switch_router_topology.png)

---

## 1. Devices to Place on Canvas (Bottom-Left Palette)
| Category in Packet Tracer | Model | Device Name | Qty | Role |
| :--- | :--- | :--- | :---: | :--- |
| **Network Devices &rarr; Routers** | `1941` | `Router1` | 1 | Layer 3 Default Gateway (`192.168.1.254/24`) |
| **Network Devices &rarr; Switches** | `2960-24TT` | `Switch0` | 1 | Layer 2 Switch managing access ports and VLAN membership |
| **End Devices** | `PC-PT` | `PC0`, `PC1` | 2 | End hosts sharing subnet `192.168.1.0/24` |
| **Connections** | **Copper Straight-Through** | — | 3 | Connects unlike devices (`PC &harr; Switch` and `Switch &harr; Router`) |

---

## 2. Exact Port-to-Port Wiring & IP Plan
| From Device | Source Port | Cable Type | To Device | Destination Port | Host IPv4 / Mask | Default Gateway |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `PC0` | `FastEthernet0` | **Copper Straight-Through** | `Switch0` | `FastEthernet0/1` | `192.168.1.1 / 255.255.255.0` | `192.168.1.254` |
| `PC1` | `FastEthernet0` | **Copper Straight-Through** | `Switch0` | `FastEthernet0/2` | `192.168.1.2 / 255.255.255.0` | `192.168.1.254` |
| `Switch0` | `FastEthernet0/24` | **Copper Straight-Through** | `Router1` | `GigabitEthernet0/0` | Router: `192.168.1.254 / 255.255.255.0` | — |

> **Why red triangles appear between `Switch0` and `Router1` initially:** Router interfaces are **administratively shut down** by default. They stay red until you enter `Router1` CLI and run `no shutdown`.

---

## 3. Step 1 — Set Static IPs & Default Gateway on PCs (GUI)
1. Click **`PC0`** &rarr; **Desktop** &rarr; **IP Configuration** &rarr; **Static**:
   - **IPv4 Address:** `192.168.1.1`
   - **Subnet Mask:** `255.255.255.0`
   - **Default Gateway:** `192.168.1.254`
2. Click **`PC1`** &rarr; **Desktop** &rarr; **IP Configuration** &rarr; **Static**:
   - **IPv4 Address:** `192.168.1.2`
   - **Subnet Mask:** `255.255.255.0`
   - **Default Gateway:** `192.168.1.254`

---

## 4. Step 2 — Configure `Switch0` via IOS CLI

Click **`Switch0`** &rarr; **CLI** tab &rarr; press **Enter** until you see `Switch>`. Paste or type the exact commands below:

### Option A: Default VLAN 1 Access Port Setup (Matches Lab Screenshot)
**Use & Logic:** Sets `Fa0/1` (`PC0`), `Fa0/2` (`PC1`), and `Fa0/24` (`Router1` uplink) explicitly to **access** mode (single-VLAN host mode, no trunk negotiation) inside VLAN `1`, activates them with `no shutdown`, and saves to NVRAM.

```cisco
enable
configure terminal
hostname Switch0
interface fastEthernet 0/1
 switchport mode access
 switchport access vlan 1
 no shutdown
 exit
interface fastEthernet 0/2
 switchport mode access
 switchport access vlan 1
 no shutdown
 exit
interface fastEthernet 0/24
 switchport mode access
 switchport access vlan 1
 no shutdown
 exit
end
write memory
```

![Switch0 IOS CLI Configuration](switch_cli.png)

### Option B: Optional VLAN 10 (`IT_Dept`) & Trunk Port Assignment
**Use & Logic:** If asked to demonstrate VLAN segmentation and trunking, create `vlan 10`, assign `Fa0/1` to it, and set an uplink port (e.g., `GigabitEthernet0/1` or `FastEthernet0/24`) as an IEEE **802.1Q trunk** so multiple VLANs can cross one cable.

```cisco
enable
configure terminal
hostname Switch0
vlan 10
 name IT_Dept
 exit
interface FastEthernet0/1
 switchport mode access
 switchport access vlan 10
 no shutdown
 exit
interface GigabitEthernet0/1
 switchport mode trunk
 no shutdown
 exit
end
write memory
```

---

## 5. Step 3 — Configure `Router1` via IOS CLI

Click **`Router1`** &rarr; **CLI** tab. If prompted `Would you like to enter the initial configuration dialog? [yes/no]:`, type **`no`** and press **Enter** until `Router>`.

**Use & Logic:** Moves to `GigabitEthernet0/0` (the port wired to `Switch0 Fa0/24`), assigns the LAN's Default Gateway IP `192.168.1.254/24`, and runs `no shutdown` so the link triangles turn **green** (`up/up`).

```cisco
enable
configure terminal
hostname Router1
interface gigabitEthernet 0/0
 ip address 192.168.1.254 255.255.255.0
 no shutdown
 exit
end
write memory
```

> **Note:** Type `end` only while inside `(config)#` or `(config-if)#` mode (if typed at `Router#`, IOS tries DNS lookup `Translating "end"...`).

![Router1 IOS CLI Configuration](router_cli.png)

---

## 6. Step 4 — Verification Commands & Ping Output

All commands are saved in [switch_router_config.txt](switch_router_config.txt).

1. **In `Switch0` CLI (`Switch0#`):** Verify all wired ports show `connected` in VLAN `1`:
   ```cisco
   show interfaces status
   show vlan brief
   ```
2. **In `Router1` CLI (`Router1#`):** Confirm `GigabitEthernet0/0` is `192.168.1.254` with `Status = up` and `Protocol = up`:
   ```cisco
   show ip interface brief
   ```
3. **In `PC0` &rarr; Desktop &rarr; Command Prompt (`C:\>`):** Ping both peer `PC1` (`TTL=128`) and gateway `Router1` (`TTL=255`):
   ```text
   ping 192.168.1.2
   ping 192.168.1.254
   ```

![Host Command Prompt Ping Verification](ping_cli.png)

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, IOS Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Think of a company building with many rooms:
- **A Switch (`Switch0`)** is the **hallway receptionist** on one floor: it knows which desk (`PC0`, `PC1`) is plugged into which wall jack (`Fa0/1`, `Fa0/2`) and hands local notes directly between desks on the same floor.
- **A VLAN (Virtual LAN)** is like putting colored badges on desks (`VLAN 1` vs `VLAN 10 IT_Dept`)—even though everyone plugs into the same physical switch, people with different colored badges cannot hear each other's broadcasts.
- **A Router (`Router1`)** is the **main lobby security desk / exit door** (`Default Gateway 192.168.1.254`): whenever a PC wants to send traffic *outside* its own floor/subnet, it hands the packet to `Router1`.
- **Port Assignment** is telling the switch which wall jacks belong to single PCs (**Access ports**) and which uplink cables carry traffic for multiple VLANs at once (**Trunk ports**).

---

### 2. Beginner's Glossary (Every Term & Acronym Decoded)
| Term / Acronym | Plain-English Meaning |
| :--- | :--- |
| **Cisco IOS** | Internetwork Operating System—the command-line OS running inside Cisco routers (`1941`) and switches (`2960-24TT`). |
| **CLI (Command Line Interface)** | Text-based terminal inside Packet Tracer where you configure switches and routers. |
| **Default Gateway** | The router's LAN IP (`192.168.1.254`) that PCs send traffic to whenever the destination IP is outside their own subnet. |
| **Access Port** | A switch port belonging to **one** VLAN only, connected to an end device like `PC0` or `PC1` (`switchport mode access`). |
| **Trunk Port** | A switch port that carries frames from **multiple** VLANs over one cable using IEEE `802.1Q` tags (`switchport mode trunk`). |
| **VLAN (Virtual LAN)** | A logical broadcast domain inside a switch; `VLAN 1` is the factory default, while `VLAN 10` (`IT_Dept`) isolates a group. |
| **IEEE 802.1Q** | The industry standard that inserts a 4-byte VLAN ID tag into Ethernet frames crossing a trunk link. |
| **NVRAM & `write memory`** | Non-Volatile RAM on Cisco devices; `write memory` copies `running-config` (RAM) to `startup-config` (NVRAM) so settings survive reboot. |
| **Administratively Down** | A port turned off in software (`shutdown`); router interfaces start this way until you run `no shutdown`. |
| **`up/up` State** | In `show ip interface brief`: first `up` = physical cable/signal OK; second `up` = Layer 2 line protocol OK. |
| **Copper Straight-Through** | Cable wired identically at both ends (`T568B–T568B`), used for **unlike** devices (`PC` &harr; `Switch`, `Switch` &harr; `Router`). |
| **Copper Cross-Over** | Cable with `TX`/`RX` pairs swapped, used for **like** devices (`Router` &harr; `Router`, `Switch` &harr; `Switch`, `PC` &harr; `PC`). |

---

### 3. Cisco IOS Crash Course & Cable Rules

#### Cisco IOS Prompt Modes (Read the Prompt Like a GPS!)
| Prompt | Mode Name | How You Enter / Exit | What You Do Here |
| :--- | :--- | :--- | :--- |
| `Switch>` / `Router>` | **User EXEC** | Default on boot (`exit` to log out) | Limited view-only commands (`ping`, basic `show`). |
| `Switch#` / `Router#` | **Privileged EXEC** | Type `enable` from `>` (`disable` to go back) | Full `show` commands (`show vlan brief`, `show ip interface brief`), `write memory`, `ping`. |
| `Switch(config)#` | **Global Config** | Type `configure terminal` from `#` (`end` or `exit` to return to `#`) | Device-wide settings: `hostname`, creating `vlan 10`, or entering an interface. |
| `Switch(config-if)#` | **Interface Config** | Type `interface Fa0/1` or `interface Gig0/0` (`exit` goes up to `(config)#`, `end` jumps straight to `#`) | Port-specific settings: `switchport mode access`, `ip address`, `no shutdown`. |
| `Switch(config-vlan)#` | **VLAN Config** | Type `vlan 10` from `(config)#` (`exit` returns to `(config)#`) | Name the VLAN (`name IT_Dept`) and create it in the VLAN database. |

#### Essential Commands Decoded
- **`enable` / `configure terminal`:** Unlock admin mode, then open configuration mode.
- **`hostname Switch0`:** Renames the device prompt from `Switch` to `Switch0` so you never mix up consoles.
- **`no shutdown`:** Turns on an interface (clears red triangles on `Router1 Gig0/0`).
- **`ip address 192.168.1.254 255.255.255.0`:** Assigns a Layer 3 IP and mask to a router port (cannot be placed directly on a Layer 2 switch physical port like `Fa0/1`).
- **`switchport mode access` & `switchport access vlan 1`:** Locks a switch port into host mode and puts it in VLAN 1 (or VLAN 10 in Option B).
- **`switchport mode trunk`:** Allows multiple VLANs across an uplink (`Gig0/1` or `Fa0/24`).
- **`ip default-gateway` (FYI for Switch Remote Management):** While end hosts (`PC0`, `PC1`) get their Default Gateway (`192.168.1.254`) in Desktop IP Configuration, if you ever want to Telnet/SSH into `Switch0` from *another* subnet, you add `ip default-gateway 192.168.1.254` in `Switch0(config)#`.

#### Straight-Through vs. Cross-Over Cables
- **Use Copper Straight-Through** when devices operate at *different* pinout roles: `PC` &harr; `Switch` (`Fa0` to `Fa0/1`, `Fa0/2`) and `Switch` &harr; `Router` (`Fa0/24` to `Gig0/0`).
- **Use Copper Cross-Over** when connecting two *identical-role* devices directly without a switch in between (`Router` &harr; `Router`, `Switch` &harr; `Switch`, or `PC` &harr; `PC`).

---

### 4. Step-by-Step Walkthrough of `switch_router_config.txt`

1. **Part 1A — `Switch0` Default VLAN 1 Access Ports (lines 18–37):**
   - Enters Privileged (`enable`) &rarr; Global Config (`configure terminal`) &rarr; names switch `Switch0`.
   - Configures `fastEthernet 0/1` (`PC0`), `fastEthernet 0/2` (`PC1`), and `fastEthernet 0/24` (`Router1` uplink) identically: locks each to `access` mode, binds it to `vlan 1`, enables it (`no shutdown`), and exits back to `(config)#`.
   - `end` jumps to `Switch0#` and `write memory` saves to NVRAM.
2. **Part 1B — `Switch0` Segmented VLAN 10 & Trunk Uplink (lines 50–66):**
   - `vlan 10` &rarr; `name IT_Dept` creates an isolated broadcast domain.
   - `Fa0/1` (`PC0`) is moved into `vlan 10`, isolating it from ports still in `vlan 1`.
   - `GigabitEthernet0/1` is set to `switchport mode trunk` so it can carry tagged `802.1Q` frames for both VLAN 1 and VLAN 10 toward a router or another switch.
3. **Part 2 — `Router1` Gateway Setup (lines 80–88):**
   - Enters `interface gigabitEthernet 0/0`, sets `ip address 192.168.1.254 255.255.255.0`, and runs `no shutdown`—turning the red link triangles between `Switch0 Fa0/24` and `Router1 Gig0/0` green (`up/up`).
   - Notice the warning: never type `end` when you are already at `Router#`, or IOS treats `end` as a hostname and freezes trying `Translating "end"...`.
4. **Part 3 — Verification Commands (lines 101–110):**
   - `Switch0# show vlan brief` confirms VLAN 1 (or VLAN 10) lists the expected ports (`Fa0/1`, `Fa0/2`, `Fa0/24`).
   - `Switch0# show interfaces status` confirms each wired port is `connected` with valid duplex/speed.
   - `Router1# show ip interface brief` confirms `GigabitEthernet0/0` has `192.168.1.254` and `Status = up`, `Protocol = up`.
   - `PC0` pings `192.168.1.2` (`TTL=128`, Windows/PC host) and `192.168.1.254` (`TTL=255`, Cisco IOS router).

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Modification Recipes
- **Recipe 1: Add a 3rd PC (`PC2`) in VLAN 20 (`HR_Dept`) on `Switch0 Fa0/3`**
  ```cisco
  configure terminal
  vlan 20
   name HR_Dept
   exit
  interface fastEthernet 0/3
   switchport mode access
   switchport access vlan 20
   no shutdown
   end
  write memory
  ```
- **Recipe 2: Change `Router1`'s Default Gateway IP from `.254` to `.1`**
  On `Router1`:
  ```cisco
  configure terminal
  interface gigabitEthernet 0/0
   ip address 192.168.1.1 255.255.255.0
   end
  write memory
  ```
  Then update `PC0` (`192.168.1.2`) and `PC1` (`192.168.1.3`) in Desktop &rarr; IP Configuration so their IP doesn't collide with `.1` and their **Default Gateway** is `192.168.1.1`.
- **Recipe 3: Assign a range of ports (`Fa0/5` to `Fa0/10`) to VLAN 10 in one command**
  Use `interface range`:
  ```cisco
  configure terminal
  interface range fastEthernet 0/5 - 10
   switchport mode access
   switchport access vlan 10
   no shutdown
   end
  ```
- **Recipe 4: Shut down an unused port for security**
  ```cisco
  configure terminal
  interface fastEthernet 0/15
   shutdown
   end
  ```

#### Viva Questions & Answers
1. **Q: Why are the link triangles between `Switch0` and `Router1` red at first, while `PC`–`Switch` links turn green?**
   **A:** Switch ports on a `2960-24TT` are enabled (`no shutdown`) by default, whereas Cisco router interfaces (`1941 Gig0/0`) are administratively `shutdown` by default until you run `no shutdown`.
2. **Q: What happens if you type `end` when you are already at `Router#`?**
   **A:** IOS does not recognize `end` in Privileged EXEC mode, assumes it is a hostname, and pauses while attempting `Translating "end"...` (press `Ctrl+Shift+6` to abort).
3. **Q: Why does `ping 192.168.1.2` show `TTL=128` while `ping 192.168.1.254` shows `TTL=255`?**
   **A:** Windows/PC hosts start IP packets with a default `TTL` of `128`, whereas Cisco IOS routers start packets with a default `TTL` of `255`.
4. **Q: What is the difference between an access port and a trunk port?**
   **A:** An access port carries untagged traffic for only **one** VLAN (connected to PCs), while a trunk port carries `802.1Q`-tagged traffic for **multiple** VLANs (connected between switches or to a router).
5. **Q: Why do we use Copper Straight-Through between `Switch0` and `Router1`?**
   **A:** A switch and a router are *unlike* devices in pinout convention (just like PC and switch), so straight-through wiring connects transmit pins to receive pins properly.
6. **Q: Why won't `PC0` (in VLAN 10) be able to ping `PC1` (in VLAN 1) without routing?**
   **A:** VLANs split a switch into separate Layer 2 broadcast domains. Traffic cannot cross between VLAN 10 and VLAN 1 without passing through a Layer 3 router (or Layer 3 switch).
7. **Q: What is the difference between `running-config` and `startup-config`, and what does `write memory` do?**
   **A:** `running-config` lives in volatile RAM (lost on power-off); `startup-config` lives in NVRAM. `write memory` (or `copy running-config startup-config`) saves your changes to NVRAM.
