# Experiment 16: DNS Lookup Program — Hostname & IP Resolution

## Objective
Implement a menu-driven DNS Lookup program in Java (`java.net.InetAddress`, following Assignment 16 of the course PDF) that resolves hostnames/URLs to all `IPv4` and `IPv6` addresses and performs reverse lookup from an IP address to its hostname.

## Java Code
- [DNSLookup.java](DNSLookup.java) — Provides a loop menu with:
  1. **Hostname to IP:** Strips `http://`, `https://`, trailing `/path`, and optional `:port`, then prints all resolved `IPv4` (`Inet4Address`) and `IPv6` (`Inet6Address`) addresses using `InetAddress.getAllByName()`.
  2. **IP to Hostname:** Validates IP syntax, looks up the hostname via `getCanonicalHostName()`, and reports if no reverse DNS (PTR) record is found.
  3. **Exit**

### Run in VS Code Terminal
```powershell
javac DNSLookup.java
java DNSLookup
```

### Sample Output
```text
1. Hostname to IP
2. IP to Hostname
3. Exit
Enter choice: 1
Enter Hostname/URL: https://www.google.com:443/search
IP Addresses for www.google.com:
IPv4: 142.250.193.100
IPv6: 2404:6800:4009:82b:0:0:0:2004
1. Hostname to IP
2. IP to Hostname
3. Exit
Enter choice: 2
Enter IP Address: 8.8.8.8
Hostname: dns.google
1. Hostname to IP
2. IP to Hostname
3. Exit
Enter choice: 3
```

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Java/Wireshark Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Think of **DNS (Domain Name System)** as the **Internet's automated phonebook**:
- Humans remember names easily (`www.google.com`), whereas computers and routers only know how to route traffic to numerical addresses (`142.250.193.100` or `2404:6800:...`).
- **Forward DNS Lookup (`Hostname -> IP`):** You type a contact's name (`www.google.com`) into your phone and it looks up their phone numbers (both **IPv4** and **IPv6**).
- **Reverse DNS Lookup (`IP -> Hostname`):** You see a missed call from an unknown number (`8.8.8.8`) and look up who owns that number (`dns.google`).

---

### 2. Beginner's Glossary (Every Term & Keyword Decoded)

| Term / Symbol | Plain-English Meaning |
| :--- | :--- |
| **DNS (`Domain Name System`)** | Distributed directory that translates human-readable domain names into IP addresses (and vice versa). |
| **`A` Record (`IPv4`)** | DNS record mapping a hostname to a 32-bit IPv4 address (e.g., `142.250.193.100`), represented in Java by `Inet4Address`. |
| **`AAAA` Record (`IPv6`)** | DNS record mapping a hostname to a 128-bit IPv6 address (e.g., `2404:6800:...`), represented in Java by `Inet6Address`. |
| **`PTR` Record (Reverse DNS)** | DNS pointer record mapping an IP address back to its canonical hostname (using `.in-addr.arpa` for IPv4 or `.ip6.arpa` for IPv6). |
| **`InetAddress`** | Java's built-in class in `java.net` representing an IP address + optional hostname. It has no public constructor; you create it via static methods. |
| **`getByName(host)`** | Returns **one** `InetAddress` for a hostname or parses an IP string without throwing away syntax. |
| **`getAllByName(host)`** | Returns an **array (`InetAddress[]`)** of *all* IPv4 and IPv6 addresses configured for that hostname. |
| **`getCanonicalHostName()`** | Actively asks the DNS resolver for the full, official domain name (FQDN) of an IP address via reverse lookup. |
| **`getHostAddress()`** | Returns the raw text IP string (like `"8.8.8.8"`) without triggering any network query. |
| **`UnknownHostException`** | Java exception thrown when a hostname cannot be resolved or the DNS lookup fails. |
| **`Pattern` / Regex** | Regular expression rules (`IPV4_PATTERN` and `IPV6_CHARS_PATTERN`) used in `DNSLookup.java` to verify that user input looks like a valid IP before querying. |

---

### 3. Java & Networking Crash Course for This Lab

1. **Why does `DNSLookup.java` clean the input before calling `InetAddress.getAllByName(host)`?**
   - DNS only resolves pure **hostnames** (like `www.google.com`), **not** full URLs. If you pass `https://www.google.com:443/search` directly to `getAllByName()`, Java treats the whole string as a domain name and fails!
   - So `resolveHostname()` performs 3 surgical cleanups:
     1. `host.replaceFirst("(?i)^https?://", "")` — strips `http://` or `https://` (`(?i)` means case-insensitive).
     2. `if (slash != -1) host = host.substring(0, slash);` — cuts off `/search` and anything after `/`.
     3. `if (colon != -1 && host.indexOf(':', colon + 1) == -1)` — cuts off `:443` **only when there is a single colon**, so multi-colon IPv6 strings aren't accidentally chopped!

2. **`getByName()` vs `getAllByName()`:**
   - Large websites use multiple servers (load balancing) and support both IPv4 (`A`) and IPv6 (`AAAA`). `getAllByName(host)` captures every returned record, and `instanceof Inet4Address` / `instanceof Inet6Address` separates them cleanly.

3. **Why does `resolveIP()` check `hostName.equals(addr.getHostAddress()) || hostName.equals(ip)`?**
   - In Java, `addr.getCanonicalHostName()` does **not** throw an exception when no PTR record exists—instead, it silently falls back to returning the IP address string itself! Checking whether the returned string equals the IP detects missing reverse DNS records and prints `"Error: Hostname could not be found for given IP."`.

4. **Why does `isValidIp()` check `IPV4_PATTERN` and `IPV6_CHARS_PATTERN` first?**
   - If you pass a hostname like `"google.com"` to `InetAddress.getByName()`, Java would happily do a *forward* DNS lookup instead of rejecting it as an invalid IP! Checking `IPV4_PATTERN` (4 octets `0–255`) or `ip.contains(":")` + `Inet6Address` ensures Option 2 only accepts real IP addresses.

---

### 4. Step-by-Step Code Walkthrough (`DNSLookup.java`)

1. **Menu Loop (`main`):**
   - Opens `Scanner sc = new Scanner(System.in)` inside `try`-with-resources and prints options `1`, `2`, `3`.
2. **Option 1 — `resolveHostname(String host)`:**
   - Strips protocol (`http://`/`https://`), `/path`, and `:port`.
   - Guards against empty strings (`if (host.isEmpty())`).
   - Calls `InetAddress.getAllByName(host)`, loops through `InetAddress[]`, and prints `IPv4: ...` or `IPv6: ...`.
3. **Option 2 — `resolveIP(String ip)`:**
   - Calls `isValidIp(ip)` to confirm valid IPv4 syntax or valid IPv6 syntax (`instanceof Inet6Address`).
   - Calls `InetAddress.getByName(ip)` (creates an `InetAddress` wrapper from the literal IP without a forward query), then calls `addr.getCanonicalHostName()` to trigger the reverse PTR query.
   - Prints `Hostname: <hostName>` if resolved, or an error if the returned string just echoed the IP.
4. **Option 3 — Exit:** Breaks out of the `while (true)` loop and closes `Scanner`.

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Modification Recipes
1. **Print your own machine's hostname and local IP address (Option 4):**
   - Add menu choice `"4"` calling `InetAddress local = InetAddress.getLocalHost();`, then print `local.getHostName()` and `local.getHostAddress()`.
2. **Accept a hostname directly from command-line arguments (`java DNSLookup google.com`):**
   - At the start of `main`, add `if (args.length > 0) { resolveHostname(args[0].trim()); return; }`.
3. **Test if the resolved IP is reachable (`ping`-style check):**
   - Inside the `for (InetAddress addr : addresses)` loop in `resolveHostname()`, add `System.out.println("  Reachable (2s): " + addr.isReachable(2000));` (wrap in `try/catch (IOException)`).
4. **Show how many IPv4 vs IPv6 addresses were found:**
   - Maintain `int v4Count = 0, v6Count = 0;` inside `resolveHostname()`, increment in each `if`/`else if`, and print `"Total: " + v4Count + " IPv4, " + v6Count + " IPv6"`.

#### Viva Q&A
1. **Q: What is the difference between `InetAddress.getByName()` and `InetAddress.getAllByName()`?**
   **A:** `getByName()` returns only the first IP address found, whereas `getAllByName()` returns an array of all IPv4 and IPv6 addresses mapped to that domain.
2. **Q: Why do some IP addresses work in Option 2 (`8.8.8.8` -> `dns.google`) while others say hostname could not be found?**
   **A:** Reverse DNS requires the IP owner to configure a `PTR` record. Many home/private IPs or cloud endpoints do not have a `PTR` record, so `getCanonicalHostName()` falls back to returning the IP string itself.
3. **Q: What DNS record types correspond to `Inet4Address` and `Inet6Address`?**
   **A:** `A` records store 32-bit IPv4 addresses (`Inet4Address`), and `AAAA` records store 128-bit IPv6 addresses (`Inet6Address`).
4. **Q: Why do we strip `https://`, `/search`, and `:443` before calling `getAllByName()`?**
   **A:** Protocol schemes, paths, and port numbers belong to URLs/HTTP, not DNS. A DNS server only understands pure hostnames like `www.google.com`.
5. **Q: In `resolveHostname()`, why is there a check `host.indexOf(':', colon + 1) == -1` when stripping `:port`?**
   **A:** An IPv4 hostname/IP with a port has only one colon (`example.com:443`), whereas an IPv6 literal has multiple colons (`2001:db8::1`). Checking for a second colon prevents truncating IPv6 addresses.
6. **Q: Which transport protocol and port does DNS normally use?**
   **A:** Standard DNS queries use **UDP port `53`** for speed (and fall back to **TCP port `53`** for large responses or zone transfers).
7. **Q: What happens if you call `InetAddress.getByName("127.0.0.1")`?**
   **A:** It creates an `InetAddress` representing the IPv4 loopback address without needing an external DNS server.
