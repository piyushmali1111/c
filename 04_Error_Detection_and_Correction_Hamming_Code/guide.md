# Experiment 4: Error Detection and Correction using Hamming Code

## Objective
Implement **Hamming Code (12, 8)** in C++ to encode 8-bit ASCII characters with 4 parity bits, inject a single-bit error, compute the syndrome vector, and correct the corrupted bit.

## Theory
- **Redundancy Bound:** $2^r \ge m + r + 1$. For $m = 8$ data bits, $r = 4$ parity bits are required (12-bit codeword).
- **Placement:** Parity bits sit at power-of-2 positions (`1, 2, 4, 8`); data bits occupy positions `3, 5, 6, 7, 9, 10, 11, 12`.
- **Syndrome Decoding:** If $S = (s_8 s_4 s_2 s_1)_2 > 0$, its decimal value identifies the exact corrupted bit position to flip.

## C++ Code
- [hamming.cpp](hamming.cpp)

### Run in VS Code Terminal
```powershell
g++ -std=c++11 hamming.cpp -o hamming.exe
.\hamming.exe
```


---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Code Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Imagine sending an 8-letter secret message across a noisy room where **one letter might accidentally get smudged** on the way. If you only send the message, the receiver has no idea a letter changed—or which one!

Now imagine arranging those letters into a **mini puzzle grid with overlapping check-rows** (parity checks). Each check-row counts the `1`s in its assigned spots and adds one helper bit so the total is always **even**. If one bit flips during transit:
- Every check-row that *includes* that flipped bit suddenly becomes **odd** (a mismatch!).
- Check-rows that *don't* include it stay **even** (no mismatch!).
- By looking at *which* check-rows failed, their binary combination points straight to the **exact 1-based seat number** of the corrupted bit—so the receiver simply flips it back and heals the message automatically!

That is **Hamming Code (12, 8)**: 8 data bits + 4 parity bits = 12 bits transmitted, capable of **detecting up to 2-bit errors** and **automatically correcting any 1-bit error**.

---

### 2. Beginner's Glossary (Every Term & Acronym Decoded)
- **Bit:** The smallest unit of digital data: either `0` or `1`.
- **Parity Bit:** An extra check bit added to data to make error detection possible.
- **Even Parity:** Choosing the parity bit (`0` or `1`) so that the total count of `1`s in the checked group is an **even** number (`0, 2, 4, ...`). *(Odd parity would aim for an odd count instead.)*
- **XOR (`^`, Exclusive OR):** A binary operator that outputs `1` when two bits are **different** (`1 ^ 0 = 1`, `0 ^ 1 = 1`) and `0` when they are the **same** (`0 ^ 0 = 0`, `1 ^ 1 = 0`). Fun shortcut: XORing a list of bits equals `1` if there is an **odd** number of `1`s, and `0` if there is an **even** number of `1`s!
- **Redundancy Bound ($2^r \ge m + r + 1$):** The formula to find the minimum number of parity bits $r$ needed to protect $m$ data bits. For $m = 8$:
  - Try $r = 3$: $2^3 = 8$, while $8 + 3 + 1 = 12$ ($8 \ge 12$ is false).
  - Try $r = 4$: $2^4 = 16$, while $8 + 4 + 1 = 13$ ($16 \ge 13$ is **true**!).
  - Why "$+ 1$"? The $r$ syndrome bits give $2^r$ possible patterns: `0000` means "no error", and the remaining $2^r - 1$ patterns must cover every single one of the $m + r$ bit positions!
- **Power-of-2 Positions (`1, 2, 4, 8`):** Parity bits sit at positions $2^0=1, 2^1=2, 2^2=4, 2^3=8$ because each position's binary representation has only **one** `1` bit (`0001`, `0010`, `0100`, `1000`), making each parity bit independent when checking groups.
- **Syndrome ($S = s_8 s_4 s_2 s_1$):** The 4-bit diagnostic result calculated at the receiver by re-XORing each parity group. If $S = 0$, no error was detected; if $S > 0$, its decimal value equals the **exact 1-based position** of the flipped bit.
- **Bit Flip (`h[pos] ^= 1`):** Toggling `0` to `1` or `1` to `0`.

---

### 3. Language Basics Used Here (`C++` in `hamming.cpp`)
Even if you have never written C++ before, here is every piece of syntax used in [hamming.cpp](hamming.cpp):

- **`#include <iostream>`, `<vector>`, `<string>`:** Loads built-in C++ libraries for console input/output (`cin`, `cout`), resizable arrays (`vector`), and text strings (`string`).
- **`using namespace std;`:** Lets us write `cout` and `string` directly instead of `std::cout` and `std::string`.
- **`cin >> bin;` and `cout << ...;`:** `cin` reads text typed by the user into variable `bin`; `cout` prints output to the terminal.
- **`bin.length()` & `bin.find_first_not_of("01") != string::npos`:**
  - `bin.length()` checks that the input has exactly `8` characters.
  - `find_first_not_of("01")` searches for any character that is *not* `'0'` or `'1'`. If none is found, it returns the special constant `string::npos` ("not found").
- **`vector<int> d(8);` and `vector<int> h(13, 0);`:**
  - Creates dynamic integer arrays. `h(13, 0)` creates 13 integers (indices `0` through `12`), all initialized to `0`. Index `0` is left unused so array indices `1..12` match textbook 1-based Hamming positions.
- **`d[i] = bin[i] - '0';`:** Converts a character `'0'` (ASCII 48) or `'1'` (ASCII 49) into the math integer `0` or `1`.
- **Bitwise XOR (`^` and `^=`):**
  - `a ^ b` computes XOR of `a` and `b`.
  - `h[5] ^= 1;` is shorthand for `h[5] = h[5] ^ 1;`—which flips `0` to `1` or `1` to `0` to simulate (or fix) a single-bit error.

---

### 4. Step-by-Step Code Logic & Worked Dry-Run Example

#### How `hamming.cpp` Executes Step-by-Step
1. **Input & Validation (lines 7–21):** Reads an 8-character binary string `bin`, verifies length `8` and only `'0'`/`'1'` characters, and converts each character to `0`/`1` inside `d[0..7]`.
2. **Codeword Mapping (lines 26–34):** Places `d[0..7]` into `h` at non-power-of-2 slots:
   - `h[3]=d[0]`, `h[5]=d[1]`, `h[6]=d[2]`, `h[7]=d[3]`, `h[9]=d[4]`, `h[10]=d[5]`, `h[11]=d[6]`, `h[12]=d[7]`.
3. **Even Parity Calculation (lines 37–40):** Computes `h[1]`, `h[2]`, `h[4]`, `h[8]` using XOR (`^`) over the positions whose binary numbers share that bit (`1` checks odd positions `3,5,7,9,11`; `2` checks `3,6,7,10,11`; `4` checks `5,6,7,12`; `8` checks `9,10,11,12`).
4. **Error Injection (line 47):** Intentionally flips bit 5 (`h[5] ^= 1;`).
5. **Syndrome Calculation & Correction (lines 53–68):** Recomputes `s1, s2, s4, s8` (including the parity bit itself in each XOR), converts $(s_8 s_4 s_2 s_1)_2$ to decimal via `s1*1 + s2*2 + s4*4 + s8*8`, and flips `h[errorPos] ^= 1` if `1 <= errorPos <= 12`.

#### Concrete Worked Example: Input = `10110010`
- **Step 1 — Data bits (`d[0..7]`):** `1, 0, 1, 1, 0, 0, 1, 0`
- **Step 2 — Place data into `h[1..12]` (`_` = parity slot):**

| Position | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **Role** | $P_1$ | $P_2$ | $D_0$ | $P_4$ | $D_1$ | $D_2$ | $D_3$ | $P_8$ | $D_4$ | $D_5$ | $D_6$ | $D_7$ |
| **Before Parity** | `_` | `_` | `1` | `_` | `0` | `1` | `1` | `_` | `0` | `0` | `1` | `0` |

- **Step 3 — Calculate Parity Bits:**
  - `h[1] = h[3]^h[5]^h[7]^h[9]^h[11] = 1 ^ 0 ^ 1 ^ 0 ^ 1 = 1`
  - `h[2] = h[3]^h[6]^h[7]^h[10]^h[11] = 1 ^ 1 ^ 1 ^ 0 ^ 1 = 0`
  - `h[4] = h[5]^h[6]^h[7]^h[12] = 0 ^ 1 ^ 1 ^ 0 = 0`
  - `h[8] = h[9]^h[10]^h[11]^h[12] = 0 ^ 0 ^ 1 ^ 0 = 1`
  - **Encoded 12-bit Hamming Code:** `101001110010`
- **Step 4 — Inject Error at Bit 5 (`h[5] ^= 1`):**
  - `h[5]` flips `0` $\rightarrow$ `1`. **Received Code:** `101011110010`
- **Step 5 — Calculate Syndrome Bits:**
  - `s1 = 1 ^ 1 ^ 1 ^ 1 ^ 0 ^ 1 = 1` *(mismatch because bit 5 is in $P_1$'s group)*
  - `s2 = 0 ^ 1 ^ 1 ^ 1 ^ 0 ^ 1 = 0` *(no mismatch; bit 5 is NOT in $P_2$'s group)*
  - `s4 = 0 ^ 1 ^ 1 ^ 1 ^ 0 = 1` *(mismatch because bit 5 is in $P_4$'s group)*
  - `s8 = 1 ^ 0 ^ 0 ^ 1 ^ 0 = 0` *(no mismatch; bit 5 is NOT in $P_8$'s group)*
- **Step 6 — Locate & Heal:**
  - `errorPos = 1*1 + 0*2 + 1*4 + 0*8 = 5` (binary `0101` = `5`).
  - Flip `h[5] ^= 1` (`1` $\rightarrow$ `0`) $\rightarrow$ **Corrected Hamming Code:** `101001110010`.

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Quick Code Modification Recipes
1. **Change the injected error position (or let the user pick it):**
   - Replace line 47 (`h[5] ^= 1;`) with:
     ```cpp
     int errPos;
     cout << "Enter bit position to flip (1-12, 0 for no error): ";
     cin >> errPos;
     if (errPos >= 1 && errPos <= 12) h[errPos] ^= 1;
     ```
2. **Switch from Even Parity to Odd Parity:**
   - Append `^ 1` at the end of each parity line (lines 37–40) so every group has an **odd** number of `1`s, and update the syndrome lines (53–56) to also XOR with `^ 1` so `s == 0` still means "valid odd parity".
3. **Accept a character (e.g., `'A'`) instead of typing 8 binary digits:**
   - Read `char ch; cin >> ch;` and fill `d[i]` using bit shifting: `d[i] = (ch >> (7 - i)) & 1;` for `i = 0..7`.
4. **Extract and print the recovered 8-bit data after correction:**
   - After line 67, print `h[3] << h[5] << h[6] << h[7] << h[9] << h[10] << h[11] << h[12]` to confirm the original 8 data bits are restored.

#### Crisp Viva Questions & Answers
1. **Why are parity bits placed at positions `1, 2, 4, 8` instead of at the end?**
   - Each power-of-2 position has a single `1` in its binary index (`0001`, `0010`, `0100`, `1000`), so no parity bit participates in any *other* parity bit's check. That lets the syndrome bits directly form the binary address of any corrupted bit (even if a parity bit itself flipped!).
2. **How many parity bits are needed for 4-bit data vs 8-bit data?**
   - Using $2^r \ge m + r + 1$: for $m=4$, $r=3$ ($2^3=8 \ge 4+3+1=8$, giving a 7-bit Hamming(7,4) code). For $m=8$, $r=4$ ($2^4=16 \ge 8+4+1=13$, giving Hamming(12,8)).
3. **What happens if a *parity* bit itself (say bit 4) gets flipped instead of a data bit?**
   - `s4` becomes `1` while `s1, s2, s8` remain `0`, giving `errorPos = 4`. The code flips `h[4]` back—it handles parity-bit errors identically to data-bit errors!
4. **Can this Hamming(12, 8) code correct 2-bit errors?**
   - **No.** Standard Hamming code has minimum Hamming distance $d_{min} = 3$, meaning it can **correct 1-bit errors** OR **detect up to 2-bit errors**, not both simultaneously. If 2 bits flip, the syndrome becomes non-zero and will point to a *wrong* third bit, making things worse unless an overall extra parity bit (SECDED: Single Error Correction, Double Error Detection) is added.
5. **What does a syndrome of `0` (`0000`) mean?**
   - All four parity groups passed even-parity verification, meaning either zero errors occurred (or an undetectable multi-bit error happened to cancel out all 4 parity checks).
6. **Why does `hamming.cpp` use `vector<int> h(13, 0)` for a 12-bit code?**
   - Index `0` is left unused so that `h[1]` through `h[12]` align 1-to-1 with the 1-based Hamming position numbers (`1, 2, 4, 8` etc.), making the syndrome formula `s1*1 + s2*2 + s4*4 + s8*8` match the array index directly.
