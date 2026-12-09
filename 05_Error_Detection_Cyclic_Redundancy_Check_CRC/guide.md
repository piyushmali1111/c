# Experiment 5: Error Detection using Cyclic Redundancy Check (CRC)

## Objective
Implement **CRC-16-CCITT** using Modulo-2 polynomial division (XOR) in C++ to append the Frame Check Sequence (FCS) at the sender and verify zero-syndrome integrity at the receiver.

## Theory
- **Generator Polynomial:** $G(x) = x^{16} + x^{12} + x^5 + 1$ (`10001000000100001`).
- **Encoding & Verification:** Append 16 zeros to the dataword, divide by $G(x)$ via Modulo-2 XOR to obtain the FCS remainder, transmit `data + FCS`, and verify zero remainder at the receiver.

## C++ Code
- [crc.cpp](crc.cpp)

### Run in VS Code Terminal
```powershell
g++ -std=c++11 crc.cpp -o crc.exe
.\crc.exe
```


---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Code Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Imagine mailing a huge stack of bills along with a **tamper-proof checksum seal**: you run all the digits through a secret math division rule (`generator`) and write the **remainder** on the envelope (`FCS` = Frame Check Sequence).

When the envelope arrives, the receiver puts the **entire message + remainder** through the exact same division rule:
- If the message arrived intact, the remainder divides out cleanly to **`000...` (zero)**!
- If even a **single bit flipped** along the wire, the division fails to cancel out and leaves a **non-zero remainder**, immediately alerting the receiver: *"This frame was corrupted in transit—discard it and ask for a resend!"*

Unlike Hamming Code (which fixes 1-bit errors on the spot), **CRC only detects errors**—but it catches burst errors (whole streaks of corrupted bits) using very few extra bits, which is why Ethernet, Wi-Fi, and ZIP files rely on it!

> **Note on `crc.cpp` vs Theory Header:** The theory summary mentions the 17-bit **CRC-16-CCITT** generator (`10001000000100001`), while [crc.cpp](crc.cpp) sets `string generator = "1101";` ($x^3 + x^2 + 1$, 4 bits $\rightarrow$ 3-bit CRC) by default so hand-tracing is fast. You can swap that single string to test CRC-16-CCITT directly!

---

### 2. Beginner's Glossary (Every Term & Acronym Decoded)
- **CRC (Cyclic Redundancy Check):** A powerful error-detection technique that treats binary data as a polynomial and computes a division remainder.
- **Generator Polynomial ($G(x)$):** The agreed-upon binary divisor shared by sender and receiver. Every `1` in the binary string represents a present power of $x$: e.g., `"1101"` = $1\cdot x^3 + 1\cdot x^2 + 0\cdot x^1 + 1\cdot x^0 = x^3 + x^2 + 1$.
- **FCS (Frame Check Sequence):** Another name for the CRC remainder appended to the end of the original data bits. If the generator has length $L$ (degree $L-1$), the FCS has length **$L - 1$ bits**.
- **Modulo-2 Division:** Binary long division where **subtraction and addition are both replaced by XOR (`^`)**, meaning there are **no carries and no borrows**!
- **XOR (`^`, Exclusive OR):** Outputs `'0'` if two bits match (`'0'` & `'0'`, or `'1'` & `'1'`) and `'1'` if they differ (`'0'` & `'1'`, or `'1'` & `'0'`).
- **Appended Zeros:** Before dividing at the sender, we pad `genLen - 1` zeros (`'0'`) to the right of the data so the data bits get shifted up by the degree of $G(x)$ to make room for the remainder.
- **Zero-Syndrome Check:** At the receiver, dividing `data + remainder` by `generator` produces all `'0'`s if there was no error (because subtracting/XORing the remainder from the padded dividend made it an exact multiple of the divisor).

---

### 3. Language Basics Used Here (`C++` in `crc.cpp`)
Every C++ construct used in [crc.cpp](crc.cpp) explained from scratch:

- **`#include <iostream>` & `<string>`:** Imports terminal I/O (`cin`, `cout`, `endl`) and the `string` text class.
- **`string xorOperation(string a, string b)`:** A helper function that takes two binary strings and returns a new `string`.
  - Notice the loop starts at `size_t i = 1` (skipping index `0`): in binary long division, when the leading bit is `'1'`, XORing with the generator's leading `'1'` always cancels index `0` to `'0'`, so skipping index `0` both cancels it and shifts the window left by 1 bit!
  - `(a[i] == b[i]) ? '0' : '1'` is the **ternary operator** (a compact `if/else`): if the two characters match, produce `'0'`, else `'1'`.
- **`dividend.substr(0, pick)`:** Extracts a substring of length `pick` starting at index `0`.
- **`string(genLen - 1, '0')`:** Builds a string consisting of `'0'` repeated `genLen - 1` times (e.g., `string(3, '0')` creates `"000"`).
- **`string::npos` & `.find(...)`:**
  - `data.find_first_not_of("01") != string::npos` ensures the user typed only `'0'` and `'1'`.
  - `receiverCheck.find('1') == string::npos` checks whether `'1'` appears *anywhere* in the remainder; if not found (`npos`), the remainder is all `'0'`s!
- **`void encodeAndCheck(...)`:** `void` means this function performs actions and prints results without returning a value.
- **`size_t`:** An unsigned integer type commonly used for string indices and lengths.

---

### 4. Step-by-Step Code Logic & Worked Dry-Run Example

#### How `crc.cpp` Executes Step-by-Step
1. **`main()` (lines 83–98):** Sets `generator = "1101"`, reads binary `data`, verifies it is non-empty and contains only `'0'`/`'1'`, and calls `encodeAndCheck(data, generator)`.
2. **Sender Encoding (`encodeAndCheck`, lines 45–54):**
   - Computes `genLen = generator.length()` (`4`).
   - Creates `appendedData = data + string(genLen - 1, '0')` (adds `3` zeros).
   - Calls `modulo2Division(appendedData, generator)` to get `remainder`.
   - Builds `transmittedPacket = data + remainder`.
3. **Modulo-2 Division (`modulo2Division`, lines 16–39):**
   - Takes the first `divLen` bits of `dividend` into `tmp`.
   - While bits remain (`pick < n`), looks at `tmp[0]`:
     - If `tmp[0] == '1'`, XORs `tmp` (indices `1..divLen-1`) with `divisor` and brings down `dividend[pick]`.
     - If `tmp[0] == '0'`, XORs `tmp` with all zeros `string(divLen, '0')` and brings down `dividend[pick]`.
   - After the loop, performs one final XOR step without pulling a new bit, leaving the `(divLen - 1)`-bit remainder.
4. **Receiver Check & Error Simulation (lines 57–80):**
   - Divides `transmittedPacket` by `generator` $\rightarrow$ remainder is all `'0'`s $\rightarrow$ `Status: No Error Detected.`
   - Flips 1 bit at `errIdx = (corruptedPacket.length() > 3) ? 3 : 0` and divides `corruptedPacket` by `generator` $\rightarrow$ non-zero remainder $\rightarrow$ `Status: Error Detected! Data is corrupted.`

#### Concrete Worked Example: `data = "1011"`, `generator = "1101"`
1. **Pad zeros:** `genLen = 4`, so append `4 - 1 = 3` zeros $\rightarrow$ `appendedData = "1011000"`.
2. **Modulo-2 Division (`"1011000"` $\div$ `"1101"`):**
   - Initial window `tmp = "1011"` (`pick = 4`):
     - `tmp[0] == '1'` $\rightarrow$ XOR `"1011"` with `"1101"` (drop leading bit $\rightarrow$ `"110"`), bring down `'0'` $\rightarrow$ `tmp = "1100"`.
   - `pick = 5`: `tmp[0] == '1'` $\rightarrow$ XOR `"1100"` with `"1101"` ($\rightarrow$ `"001"`), bring down `'0'` $\rightarrow$ `tmp = "0010"`.
   - `pick = 6`: `tmp[0] == '0'` $\rightarrow$ XOR `"0010"` with `"0000"` ($\rightarrow$ `"010"`), bring down `'0'` $\rightarrow$ `tmp = "0100"`.
   - Final step (`pick = 7`): `tmp[0] == '0'` $\rightarrow$ XOR `"0100"` with `"0000"` $\rightarrow$ **`remainder = "100"`**.
3. **Transmitted Packet:** `"1011" + "100" = "1011100"`.
4. **Clean Receiver Check (`"1011100"` $\div$ `"1101"`):**
   - `"1011" ^ "1101"` $\rightarrow$ `"110"` + `'1'` = `"1101"`
   - `"1101" ^ "1101"` $\rightarrow$ `"000"` + `'0'` = `"0000"`
   - `"0000" ^ "0000"` $\rightarrow$ `"000"` + `'0'` = `"0000"`
   - Final `"0000" ^ "0000"` $\rightarrow$ **`"000"`** (all zeros $\rightarrow$ **No Error Detected**).
5. **Simulated Error (`errIdx = 3`, flips index 3 from `'1'` to `'0'`):**
   - `corruptedPacket = "1010100"`.
   - `"1010" ^ "1101"` $\rightarrow$ `"111"` + `'1'` = `"1111"`
   - `"1111" ^ "1101"` $\rightarrow$ `"010"` + `'0'` = `"0100"`
   - `"0100" ^ "0000"` $\rightarrow$ `"100"` + `'0'` = `"1000"`
   - Final `"1000" ^ "1101"` $\rightarrow$ **`"101"`** (contains `'1'` $\rightarrow$ **Error Detected!**).

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Code Modification Recipes
1. **Use CRC-16-CCITT ($x^{16} + x^{12} + x^5 + 1$) as described in Theory:**
   - Change line 85 in `main()`:
     ```cpp
     string generator = "10001000000100001";
     ```
2. **Read the generator polynomial dynamically from the user:**
   - Replace line 85 with:
     ```cpp
     string generator;
     cout << "Enter CRC generator polynomial (binary): ";
     cin >> generator;
     ```
   - Also validate `generator` (`!generator.empty()`, only `'0'`/`'1'`, `generator[0] == '1'`, and `generator.length() >= 2`).
3. **Simulate a burst error (flip multiple adjacent bits) instead of 1 bit:**
   - Replace lines 69–70 with a small loop flipping bits `2` and `3` (when length allows) to demonstrate CRC catching burst errors.
4. **Accept an integer polynomial or verify an already-encoded codeword directly:**
   - Call `modulo2Division(receivedPacket, generator)` directly and check `.find('1') == string::npos` without appending zeros (appending zeros is only for the *sender*).

#### Crisp Viva Questions & Answers
1. **Why do we append $L - 1$ zeros to the data when the generator has $L$ bits?**
   - Because dividing by a degree-$(L-1)$ polynomial produces a remainder of at most $L-1$ bits. Padding $L-1$ zeros shifts the data left by $L-1$ positions so the final `data + remainder` fits cleanly without overlapping the original data bits.
2. **Does the receiver also append zeros before running `modulo2Division`?**
   - **No!** The sender replaces those $L-1$ zeros with the $L-1$-bit CRC remainder. The receiver divides `data + remainder` directly and expects an all-zero remainder.
3. **Why does CRC use modulo-2 (XOR) arithmetic instead of normal arithmetic division?**
   - Modulo-2 has no carries or borrows, making hardware implementation super fast using simple shift registers and XOR gates, and every bit position stays independent.
4. **Can CRC *correct* errors like Hamming Code?**
   - **No** (in standard data-link usage). CRC is designed for **error detection**—when the remainder is non-zero, the receiver drops the frame and relies on an ARQ protocol (like Stop-and-Wait, Go-Back-N, or Selective Repeat) to retransmit it.
5. **What makes a good generator polynomial $G(x)$?**
   - Its first and last bits should be `1` (so it catches all single-bit errors and burst errors up to length $L-1$), and having $(x+1)$ as a factor (even number of `1`s) guarantees it detects all odd numbers of bit errors.
6. **Why does `xorOperation` in `crc.cpp` start its loop at `i = 1` instead of `i = 0`?**
   - In modulo-2 division, `tmp[0]` always matches the leading bit of the chosen divisor (`'1'` with `divisor`, or `'0'` with all-zeros), so index `0` always XORs to `'0'` and gets shifted off. Starting at `i = 1` discards that leading `'0'` automatically and returns the remaining `divLen - 1` bits ready for the next bit of `dividend`.
