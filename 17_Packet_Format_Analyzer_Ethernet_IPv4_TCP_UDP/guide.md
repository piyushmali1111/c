# Experiment 17: Packet Format Analyzer (Ethernet, IPv4, TCP, UDP)

## Objective
Decode raw Ethernet II, IPv4, TCP, and UDP packet headers byte-by-byte in Java (`PacketAnalysis.java`) without needing an active server, and cross-check the decoded header fields against Wireshark.

## Java Code
- [PacketAnalysis.java](PacketAnalysis.java) — Standalone offline packet analyzer containing a 62-byte TCP SYN frame (to `93.184.216.34:80`) and a 64-byte UDP DNS query frame (to `8.8.8.8:53`).

### Menu Options
1. Analyze TCP Packet Frame
2. Analyze UDP Packet Frame
3. Analyze Both Packet Frames
4. Exit

### Run in VS Code Terminal
```powershell
javac PacketAnalysis.java
java PacketAnalysis
```

---

## What It Decodes

| Layer | Decoded Fields |
| :--- | :--- |
| **Ethernet II (14 bytes)** | Destination MAC, Source MAC, EtherType (`0x0800` IPv4 / `0x0806` ARP / `0x86DD` IPv6) |
| **IPv4 (20+ bytes)** | Version, Header Length & IHL, Type of Service, Total Length, Identification, Flags (`DF`, `MF`), Fragment Offset, TTL, Protocol (`TCP`/`UDP`/`ICMP`), Header Checksum, Source IP, Destination IP |
| **TCP (20+ bytes)** | Source Port, Destination Port, Sequence Number, Acknowledge Number, Header Length & Offset, Flags (`[ URG ACK PSH RST SYN FIN ]`), Window Size, Checksum, Urgent Pointer, Payload Length |
| **UDP (8 bytes)** | Source Port, Destination Port, Length, Checksum, Payload Length |

---

## Sample Decoded Output

### Option 1: TCP Packet Frame
```text
=== ETHERNET FRAME HEADER ===
Destination MAC : 00:0C:29:4F:8E:35
Source MAC      : 00:50:56:C0:00:08
EtherType       : 0x0800 (IPv4)

=== IPV4 HEADER ===
Version         : 4
Header Length   : 20 bytes (IHL=5)
Type of Service : 0x00
Total Length    : 60 bytes
Identification  : 0x1C6B
Flags           : DF=1, MF=0
Fragment Offset : 0
Time to Live    : 64
Protocol        : 6 (TCP)
Header Checksum : 0x72C2
Source IP       : 192.168.1.105
Destination IP  : 93.184.216.34

=== TCP HEADER ===
Source Port     : 50000
Destination Port: 80
Sequence Number : 1
Acknowledge Num : 0
Header Length   : 28 bytes (Offset=7)
Flags           : [ SYN ]
Window Size     : 64240
Checksum        : 0x2794
Urgent Pointer  : 0
Payload Length  : 12 bytes
```

### Option 2: UDP Packet Frame
```text
=== ETHERNET FRAME HEADER ===
Destination MAC : 00:0C:29:4F:8E:35
Source MAC      : 00:50:56:C0:00:08
EtherType       : 0x0800 (IPv4)

=== IPV4 HEADER ===
Version         : 4
Header Length   : 20 bytes (IHL=5)
Type of Service : 0x00
Total Length    : 46 bytes
Identification  : 0x2D4E
Flags           : DF=0, MF=0
Fragment Offset : 0
Time to Live    : 64
Protocol        : 17 (UDP)
Header Checksum : 0x8E14
Source IP       : 192.168.1.105
Destination IP  : 8.8.8.8

=== UDP HEADER ===
Source Port     : 50176
Destination Port: 53
Length          : 26 bytes
Checksum        : 0xE2C8
Payload Length  : 18 bytes
```

---

## Wireshark Cross-Check
- **Wireshark Filters:** `eth`, `ip`, `tcp`, `udp`, and `tcp.port == 5000`.
- **Cross-Check:** Compare the same Ethernet, IPv4, TCP, and UDP header fields (MACs, IPs, ports, flags, lengths, checksums) in Wireshark's packet details pane.

![Wireshark Capture - TCP Handshake and Teardown on Port 5000](packet_analysis_wireshark.png)

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Java/Wireshark Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
In Experiment 14, Wireshark acted like a magic X-ray machine that decoded network packets for us. In Experiment 17, **we build our own miniature Wireshark inside Java (`PacketAnalysis.java`) without using any external libraries!**

Think of `tcpFrame` and `udpFrame` as **raw binary shipping manifests** stored in a `byte[]` array—just a flat row of hexadecimal bytes like `00 0C 29 ...`. By knowing the exact blueprint (offset + size) of each protocol header, our Java program reads specific byte positions, stitches multi-byte numbers together, flips individual flag bits, and prints human-readable MAC addresses, IP addresses, ports, and TCP flags.

---

### 2. Beginner's Glossary (Every Term & Keyword Decoded)

| Term / Expression | Plain-English Meaning |
| :--- | :--- |
| **Signed `byte` (`-128..127`)** | In Java, every `byte` is signed (two's complement). For example, `0xC0` (`192` in IP `192.168.1.105`) is stored in Java as `-64`! |
| **Unsigned Mask (`& 0xFF`)** | Bitwise AND with `0xFF` (`00000000 11111111` in `int`) clears the negative sign bits so `-64` becomes `192` (`0..255`). |
| **Big-Endian (Network Byte Order)** | Multi-byte network fields store the **most significant byte first** (leftmost byte at the lowest index). |
| **Bit-Shift (`<< 8`, `>> 4`)** | `<< 8` slides a byte 8 bits left (multiplying by `256`) to make room for the next byte; `>> 4` slides the upper 4 bits down to the bottom. |
| **Nibble (`4 bits`)** | Half a byte. IPv4 byte `14` packs **two** nibbles together: `Version` (upper 4 bits) and `IHL` (lower 4 bits). |
| **IHL (`Internet Header Length`)** | Number of **32-bit (4-byte) words** in the IPv4 header. `IHL = 5` means `5 * 4 = 20` bytes (minimum IPv4 header). |
| **Data Offset (TCP)** | Same idea as IHL, but for TCP: upper 4 bits of TCP byte `12`, multiplied by `4` (`7 * 4 = 28` bytes in `tcpFrame`). |
| **`DF` / `MF` / `Fragment Offset`** | IPv4 fragmentation controls packed into 2 bytes (`flagsFrag`): `DF` = Don't Fragment (`0x4000`), `MF` = More Fragments (`0x2000`), lower 13 bits (`0x1FFF`) = offset. |
| **TCP Flags (`URG`..`FIN`)** | 6 control bits inside TCP byte `13`: `URG (0x20)`, `ACK (0x10)`, `PSH (0x08)`, `RST (0x04)`, `SYN (0x02)`, `FIN (0x01)`. |

---

### 3. Java & Bitwise Crash Course for This Lab

1. **Reconstructing Unsigned Numbers (`u8`, `u16`, `u32`):**
   - **`u8(pkt, i)` -> `pkt[i] & 0xFF`:** Converts one signed Java `byte` into an unsigned `int` (`0..255`). Without `& 0xFF`, `0xC0` would print `-64.168.1.105` instead of `192.168.1.105`!
   - **`u16(pkt, i)` -> `((pkt[i] & 0xFF) << 8) | (pkt[i + 1] & 0xFF)`:** Joins 2 bytes into a 16-bit integer (`0..65535`) for EtherType, Total Length, Ports, Window Size, and Checksums. Example: `0x08` and `0x00` -> `(0x08 << 8) | 0x00 = 0x0800`.
   - **`u32(pkt, i)`:** Shifts 4 bytes by `24`, `16`, `8`, and `0` into a `long` using **`0xFFL`** (`long` mask) so 32-bit TCP Sequence/Acknowledge numbers (up to `4,294,967,295`) never overflow into negative Java `int` values.

2. **Splitting Packed Bits (`>> 4`, `& 0x0F`, `& 0x4000`):**
   - **IPv4 Byte 0 (`verIhl = 0x45`):**
     - `version = (verIhl >> 4) & 0x0F` -> `0x45 >> 4` gives `4`.
     - `ihl = verIhl & 0x0F` -> `0x45 & 0x0F` gives `5` -> `ipHeaderLen = 5 * 4 = 20` bytes.
   - **IPv4 Flags & Fragment Offset (`flagsFrag = u16(packet, 20)`):**
     - `df = (flagsFrag & 0x4000) != 0` tests bit 14 (`0100 0000 0000 0000`).
     - `mf = (flagsFrag & 0x2000) != 0` tests bit 13 (`0010 0000 0000 0000`).
     - `fragOffset = flagsFrag & 0x1FFF` keeps only the lower 13 bits.
   - **Dynamic Transport Offset (`transportOffset = ipOffset + ipHeaderLen`):**
     - Because an IPv4 header can have options (`IHL > 5`, i.e., `20–60` bytes), we **never hardcode `34`**—we calculate `14 + (ihl * 4)`.

3. **Computing Payload Length:**
   - **TCP:** `totalLen - ipHeaderLen - tcpHeaderLen` (for `tcpFrame`: `60 - 20 - 28 = 12` bytes).
   - **UDP:** `udpLen - 8` (for `udpFrame`: `26 - 8 = 18` bytes).

---

### 4. Step-by-Step Byte-Offset Map & Walkthrough

Every field read by `PacketAnalysis.analyzePacket(byte[] packet)` maps to these exact byte indices (assuming standard 20-byte IPv4 where `IHL=5`, so `transportOffset = 34`):

| Layer | Byte Offset | Size | Field in `PacketAnalysis.java` | Example (`tcpFrame`) | Example (`udpFrame`) |
| :--- | :---: | :---: | :--- | :--- | :--- |
| **Ethernet** | `0..5` | 6 B | Destination MAC (`formatMac(packet, 0)`) | `00:0C:29:4F:8E:35` | `00:0C:29:4F:8E:35` |
| **Ethernet** | `6..11` | 6 B | Source MAC (`formatMac(packet, 6)`) | `00:50:56:C0:00:08` | `00:50:56:C0:00:08` |
| **Ethernet** | `12..13` | 2 B | EtherType (`u16(packet, 12)`) | `0x0800` (IPv4) | `0x0800` (IPv4) |
| **IPv4** | `14` | 1 B | Version (`>> 4`) & IHL (`& 0x0F`) | `0x45` (`Ver=4, IHL=5`) | `0x45` (`Ver=4, IHL=5`) |
| **IPv4** | `15` | 1 B | Type of Service (`u8`) | `0x00` | `0x00` |
| **IPv4** | `16..17` | 2 B | Total Length (`u16`) | `60` bytes (`0x003C`) | `46` bytes (`0x002E`) |
| **IPv4** | `18..19` | 2 B | Identification (`u16`) | `0x1C6B` | `0x2D4E` |
| **IPv4** | `20..21` | 2 B | Flags (`DF/MF`) & Frag Offset | `0x4000` (`DF=1, MF=0`) | `0x0000` (`DF=0, MF=0`) |
| **IPv4** | `22` | 1 B | Time to Live (`u8`) | `64` (`0x40`) | `64` (`0x40`) |
| **IPv4** | `23` | 1 B | Protocol (`u8`) | `6` (`TCP`) | `17` (`UDP`) |
| **IPv4** | `24..25` | 2 B | Header Checksum (`u16`) | `0x72C2` | `0x8E14` |
| **IPv4** | `26..29` | 4 B | Source IP (`formatIp(packet, 26)`) | `192.168.1.105` | `192.168.1.105` |
| **IPv4** | `30..33` | 4 B | Destination IP (`formatIp(packet, 30)`) | `93.184.216.34` | `8.8.8.8` |
| **TCP** | `34..35` / `36..37` | 2+2 B | Src Port / Dst Port | `50000` / `80` | — |
| **TCP** | `38..41` / `42..45` | 4+4 B | Seq Num / Ack Num (`u32`) | `1` / `0` | — |
| **TCP** | `46` | 1 B | Data Offset (`>> 4`) | `0x70` (`Offset=7 -> 28 B`) | — |
| **TCP** | `47` | 1 B | Control Flags (`u8`) | `0x02` (`[ SYN ]`) | — |
| **TCP** | `48..49` / `50..51` / `52..53` | 2+2+2 B | Window / Checksum / Urgent Ptr | `64240` / `0x2794` / `0` | — |
| **UDP** | `34..35` / `36..37` | 2+2 B | Src Port / Dst Port | — | `50176` / `53` (DNS) |
| **UDP** | `38..39` / `40..41` | 2+2 B | UDP Length / Checksum | — | `26` bytes / `0xE2C8` |

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Modification Recipes
1. **Decode ICMP (`protocol == 1`) packets instead of ignoring them:**
   - In `analyzePacket()`, add `else if (protocol == 1)` checking `packet.length < transportOffset + 4`, then read `int type = u8(packet, transportOffset);`, `int code = u8(packet, transportOffset + 1);`, and `int icmpChecksum = u16(packet, transportOffset + 2);` (Type `8` = Echo Request, Type `0` = Echo Reply).
2. **Hex-dump the payload bytes after the TCP/UDP header:**
   - Compute `int payloadOffset = (protocol == 6) ? (transportOffset + tcpHeaderLen) : (transportOffset + 8);` and loop from `payloadOffset` to `Math.min(packet.length, payloadOffset + payloadSize)` printing `String.format("%02X ", u8(packet, i))`.
3. **Decode ARP (`EtherType == 0x0806`) basic fields instead of stopping early:**
   - Before `if (etherType != 0x0800)`, add `if (etherType == 0x0806)` to print ARP Operation (`u16(packet, 20)` -> `1`=Request, `2`=Reply), Sender MAC (`formatMac(packet, 22)`), Sender IP (`formatIp(packet, 28)`), and Target IP (`formatIp(packet, 38)`).
4. **Accept a custom hex string from the user at runtime:**
   - Add menu option `4` that reads a space-separated hex line via `sc.nextLine().trim().split("\\s+")`, parses each token with `(byte) Integer.parseInt(tok, 16)`, and passes the resulting `byte[]` to `analyzePacket()`.

#### Viva Q&A
1. **Q: Why do we write `pkt[i] & 0xFF` in `u8()`?**
   **A:** Java `byte` is signed (`-128` to `127`). Bitwise `& 0xFF` promotes it to an `int` and masks out the upper sign-extension bits so values like `0xC0` become `192` instead of `-64`.
2. **Q: Why does `u32()` use `0xFFL` instead of `0xFF`?**
   **A:** `0xFF` is a 32-bit `int`. If the top bit is `1`, shifting `<< 24` produces a negative `int`. Using `0xFFL` promotes the math to 64-bit `long` so unsigned 32-bit Sequence/Ack numbers stay positive.
3. **Q: Why do we multiply `ihl` and `dataOffset` by `4`?**
   **A:** Both fields measure header length in **32-bit words** (4 bytes per word). When `IHL = 5`, the IPv4 header is `5 * 4 = 20` bytes; when `Offset = 7`, the TCP header is `7 * 4 = 28` bytes (`20` fixed + `8` bytes of TCP options).
4. **Q: Why do we compute `transportOffset = ipOffset + ipHeaderLen` instead of hardcoding `34`?**
   **A:** Although Ethernet is always `14` bytes, IPv4 can include optional fields making it `20` to `60` bytes (`IHL` from `5` to `15`). Using `ipHeaderLen` keeps the decoder accurate even with IPv4 options.
5. **Q: How does `PacketAnalysis.java` check if a TCP packet has the `SYN` flag set?**
   **A:** It reads TCP byte `13` (`transportOffset + 13`) and checks `(flags & 0x02) != 0`. In `tcpFrame`, that byte is `0x02`, so only `SYN` is set.
6. **Q: What does `EtherType = 0x0800` tell us, and what are `0x0806` and `0x86DD`?**
   **A:** `0x0800` means the Ethernet payload is an **IPv4** packet; `0x0806` means **ARP**; `0x86DD` means **IPv6**.
7. **Q: Why is `udpLen` (`26` bytes) equal to `8 + 18` while `IPv4 Total Length` is `46` bytes?**
   **A:** IPv4 Total Length (`46`) includes the `20`-byte IPv4 header + `26`-byte UDP datagram (`8`-byte UDP header + `18`-byte payload). Ethernet's `14`-byte header is *outside* IPv4 Total Length.
