# Experiment 1: Line Coding Schemes

## Objective
Implement a C++ program to encode a binary bit stream into digital electrical waveform representations across six standard line coding schemes and visualize them in the terminal.

## Theory
1. **Unipolar NRZ:** Binary `1` $\rightarrow$ `+V`, Binary `0` $\rightarrow$ `0V`.
2. **Polar NRZ-L (Level):** Binary `0` $\rightarrow$ `+V`, Binary `1` $\rightarrow$ `-V`.
3. **Polar NRZ-I (Invert):** Binary `1` inverts the current signal level at the start of the bit interval; Binary `0` maintains the previous level.
4. **Bipolar AMI (Alternate Mark Inversion):** Binary `0` $\rightarrow$ `0V`; Binary `1` alternates between `+V` and `-V` (eliminates DC component).
5. **Manchester Encoding:** Mid-bit transition in every bit (`+V -> -V` for `1`, `-V -> +V` for `0`).
6. **Differential Manchester:** Always transitions at mid-bit; Binary `0` has an additional transition at the start of the bit period, while Binary `1` does not.

## C++ Code
- [line_coding.cpp](line_coding.cpp)

### Run in VS Code Terminal
```powershell
g++ -std=c++11 line_coding.cpp -o line_coding.exe
.\line_coding.exe
```

---

## Zero-to-Hero Learning Guide (Concepts, Glossary, Code Logic & Viva Prep)

### 1. The Big Picture (Real-World Analogy)
Imagine trying to tap a secret message of `1`s and `0`s across a metal pipe to a friend in the next room. You cannot just send abstract numbers "1" and "0" through copper wire or fiber—you have to turn them into **physical electrical voltage levels** (`+V`, `0V`, `-V`).

**Line Coding** is the exact rulebook both the sender and receiver agree on so they interpret those voltage changes identically:
- If you send five `0`s in a row as `0V` (silence), how does the receiver know whether 4 seconds or 5 seconds passed? That is the **clock synchronization** problem.
- If the wire stays at `+5V` too long, energy builds up as heat/bias on the wire—that is the **DC component** problem.
- Each of the 6 schemes in `line_coding.cpp` solves these problems with different trade-offs.

---

### 2. Beginner's Glossary (Every Term & Acronym Decoded)
| Term / Acronym | Plain-English Meaning |
| :--- | :--- |
| **Line Coding** | Converting a digital bit stream (`0`s and `1`s) into a sequence of voltage levels (`+V`, `0V`, `-V`) for transmission over a physical medium. |
| **Bit Interval / Bit Period** | The fixed slice of time allocated to send a single bit (`0` or `1`). |
| **NRZ (Non-Return-to-Zero)** | Signal stays flat for the entire bit interval without dropping back to `0V` in the middle. |
| **Unipolar** | Uses only one polarity (`+V` and `0V`), never negative voltage (`-V`). |
| **Polar** | Uses both positive (`+V`) and negative (`-V`) voltages. |
| **NRZ-L (Level)** | Voltage *level* directly represents the bit (`0` = `+V`, `1` = `-V`). |
| **NRZ-I (Invert)** | A bit `1` *inverts* (flips) the previous voltage; a bit `0` keeps the voltage unchanged. |
| **Bipolar AMI (Alternate Mark Inversion)** | Uses 3 levels (`+V`, `0V`, `-V`): `0` is `0V`, and successive `1`s alternate between `+V` and `-V` ("mark" = `1`). |
| **Manchester** | Splits every bit interval in half with a mandatory mid-bit jump: `0` goes `+V -> -V`, `1` goes `-V -> +V` (IEEE 802.3 Ethernet convention shown in code). |
| **Differential Manchester** | Splits every bit interval in half (mid-bit jump always happens for clocking); `0` *also* jumps at the start of the bit, while `1` does not jump at the start. |
| **DC Component** | Unwanted average non-zero voltage over time caused by long runs of `+V` or `-V`; transformers and AC-coupled lines block DC. |
| **Self-Synchronization** | When frequent transitions in the waveform let the receiver keep its internal clock aligned with the sender without a separate clock wire. |
| **Baseline Wandering** | Receiver's reference voltage drifts when long stretches of identical voltage occur (e.g., long runs of `0`s in Unipolar NRZ or Bipolar AMI). |

---

### 3. C++ Crash Course for `line_coding.cpp`
If you have never written C++ before, here is every piece used in [line_coding.cpp](line_coding.cpp):

1. **Header Includes (`#include <...>`):**
   - `#include <iostream>` gives access to `cout` (printing text to the terminal) and `cin` (reading keyboard input if you add user input later).
   - `#include <vector>` gives `vector<int>`, a resizable list/array that stores our input bits (`{1, 0, 1, 1, 0, 0, 1}`) and calculated voltage levels.
   - `#include <string>` provides the `string` text type (included in `line_coding.cpp` so you can easily extend the program to read a bit string like `"1011001"` from `cin` or store string waveforms).
2. **`using namespace std;`:**
   - Standard C++ tools live inside the `std` namespace (`std::cout`, `std::vector`). Writing `using namespace std;` lets the code write `cout` and `vector` directly without typing `std::` every time.
3. **Helper Functions & `const vector<int>& bits`:**
   - `void unipolarNRZ(const vector<int>& bits)` is a helper function returning nothing (`void`) that prints one waveform.
   - `const vector<int>& bits` passes the `bits` vector by **constant reference**—meaning the function reads the original vector without making a slow copy (`&`) and promises not to modify it (`const`).
4. **C++11 Range-Based `for` Loop:**
   - `for (int b : bits)` means: *"Take each integer in `bits`, one by one from left to right, call it `b`, and run the loop body."* (This C++11 feature is why we compile with `-std=c++11`.)
5. **Ternary Operator (`condition ? val_if_true : val_if_false`) & `if / else`:**
   - Used to draw each 5-character slot of the waveform:
     - `"---- "` = flat voltage across the whole bit period (NRZ / AMI).
     - `"--   "` = voltage present in the **first half** of the bit period.
     - `"  -- "` = voltage present in the **second half** of the bit period.
     - `"     "` = no voltage on that rail during that bit.
6. **The Tricky Part — Why `diffManchester` Flips `current` on `b == 1`!**
   Look closely at lines 68–81 of [line_coding.cpp](line_coding.cpp):
   - When `lvl == 1`, the function prints `+V | --   ` and `-V |   -- `. That means the bit **starts at `+V`** and **ends at `-V`**.
   - When `lvl == -1`, it prints `+V |   -- ` and `-V | --   `. That means the bit **starts at `-V`** and **ends at `+V`**.
   - Now compare two consecutive bits:
     - Suppose the previous bit had `lvl == 1`, so it **ended at `-V`**.
     - If the next bit is **`0`**: `if (b == 1)` is skipped, so `current` stays `1` (`lvl == 1`). The new bit **starts at `+V`**. Going from `-V` (end of old bit) to `+V` (start of new bit) **creates a start-of-bit transition**!
     - If the next bit is **`1`**: `current = -current` flips `lvl` to `-1`. The new bit **starts at `-V`**. Going from `-V` (end of old bit) to `-V` (start of new bit) means **NO start-of-bit transition**!
   - Because every bit already flips in the middle, **keeping the same pattern (`lvl`) causes a boundary jump (`0`), while inverting the pattern (`-current`) keeps the boundary flat (`1`)**.

---

### 4. Line-by-Line Logic Walkthrough (`{1, 0, 1, 1, 0, 0, 1}`)

1. **`main()` (lines 83–102):**
   - Initializes `vector<int> bits = {1, 0, 1, 1, 0, 0, 1};`, prints the header `Input Bits: 1 0 1 1 0 0 1`, then calls all 6 encoder functions in order, separated by blank lines.
2. **`unipolarNRZ(bits)` (lines 7–13):**
   - Prints two rails (`+V` and `0`).
   - On `+V` rail: prints `"---- "` whenever `b == 1`, else spaces.
   - On `0` rail: prints `"---- "` whenever `b == 0`, else spaces.
   - Trace for `1 0 1 1 0 0 1`: `+V` appears at positions 1, 3, 4, 7; `0` appears at positions 2, 5, 6.
3. **`polarNRZL(bits)` (lines 15–21):**
   - Prints two rails (`+V` and `-V`).
   - `+V` gets `"---- "` when `b == 0`; `-V` gets `"---- "` when `b == 1`.
4. **`polarNRZI(bits)` (lines 23–36):**
   - Starts with `currentLevel = 1` (`+V`), creates `vector<int> levels`, and loops through `bits`:
     - If `b == 1`, toggles `currentLevel` between `1` and `-1`.
     - If `b == 0`, leaves `currentLevel` untouched.
     - Saves each resulting level with `levels.push_back(currentLevel)`.
   - Trace for `1 0 1 1 0 0 1` (starting from `1`): `levels = {-1, -1, +1, -1, -1, -1, +1}`.
   - Then prints `+V` rail where `lvl == 1` and `-V` rail where `lvl == -1`.
5. **`bipolarAMI(bits)` (lines 38–57):**
   - Tracks `lastPolarity = -1` (so the very first `1` flips it to `+1`).
   - For `b == 0`: pushes `0` into `levels`.
   - For `b == 1`: toggles `lastPolarity` (`-1 -> +1 -> -1 ...`) and pushes it.
   - Trace for `1 0 1 1 0 0 1`: `levels = {+1, 0, -1, +1, 0, 0, -1}`.
   - Prints three rails: `+V`, `0`, and `-V`. Notice `+1` and `-1` balance each other out (near-zero DC!).
6. **`manchester(bits)` (lines 59–66):**
   - No history variable needed because every bit depends only on itself:
     - `b == 0`: `+V` gets `"--   "`, `-V` gets `"  -- "` (`+V` first half, `-V` second half).
     - `b == 1`: `+V` gets `"  -- "`, `-V` gets `"--   "` (`-V` first half, `+V` second half).
7. **`diffManchester(bits)` (lines 68–81):**
   - Starts with `current = 1`, flips `current = -current` when `b == 1`, pushes into `levels`.
   - Trace for `1 0 1 1 0 0 1` (starting from `1`): `levels = {-1, -1, +1, -1, -1, -1, +1}`.
   - Prints half-bit bars so each `lvl == 1` is `+V -> -V` and each `lvl == -1` is `-V -> +V`.

---

### 5. "What If the Examiner Asks You to Change Something?" + Viva Q&A

#### Modification Recipes
- **Recipe 1: Accept a custom bit stream from the keyboard (`cin` & `string`)**
  Replace `vector<int> bits = {1, 0, 1, 1, 0, 0, 1};` in `main()` with:
  ```cpp
  string input;
  cout << "Enter binary string (e.g. 1011001): ";
  cin >> input;
  vector<int> bits;
  for (char c : input) {
      if (c == '0' || c == '1') bits.push_back(c - '0');
  }
  ```
  (`c - '0'` converts character `'0'`/`'1'` into integer `0`/`1`.)
- **Recipe 2: Reverse the Manchester polarity convention (G.E. Thomas vs. IEEE 802.3)**
  In `manchester()`, swap `b == 0` and `b == 1` in the ternary checks so `1` becomes `+V -> -V` and `0` becomes `-V -> +V`:
  ```cpp
  for (int b : bits) cout << (b == 1 ? "--   " : "  -- ");
  ```
- **Recipe 3: Add a new scheme (e.g., Pseudoternary)**
  Pseudoternary is the exact opposite of Bipolar AMI (`1` is `0V`, and `0`s alternate between `+V` and `-V`). Copy `bipolarAMI`, rename it `pseudoternary`, change `if (b == 0)` to `if (b == 1)`, and call `pseudoternary(bits);` in `main()`.
- **Recipe 4: Change initial reference polarity in `polarNRZI` or `diffManchester`**
  Change `int currentLevel = 1;` (line 25) or `int current = 1;` (line 70) to `-1` to start from negative voltage instead of positive voltage.

#### Viva Questions & Answers
1. **Q: Which scheme completely eliminates the DC component for any bit stream, and why?**
   **A:** Manchester and Differential Manchester always eliminate DC because every single bit spends half its time at `+V` and half at `-V`, giving an average voltage of `0V`. Bipolar AMI also reduces/eliminates DC for `1`s by alternating `+V` and `-V`.
2. **Q: Why does Unipolar NRZ fail over long-distance cables?**
   **A:** It has a large DC component (average voltage is always positive) and loses clock synchronization during long strings of `0`s or `1`s because there are no voltage transitions.
3. **Q: What is the key difference between NRZ-L and NRZ-I?**
   **A:** NRZ-L encodes bits directly as voltage levels (`0` = `+V`, `1` = `-V`), whereas NRZ-I encodes bits using transitions (`1` flips the level, `0` keeps the level). NRZ-I also avoids losing sync during long runs of `1`s.
4. **Q: How does Bipolar AMI handle a long string of `0`s?**
   **A:** Poorly—it stays flat at `0V`, which causes loss of clock synchronization (solved in real telecom lines by scrambling schemes like B8ZS or HDB3).
5. **Q: Why is Manchester encoding only 50% bandwidth-efficient compared to NRZ?**
   **A:** Because each bit requires up to 2 signal elements (a transition in the middle of every bit), the modulation rate (baud rate) is twice the bit rate.
6. **Q: Why does `diffManchester()` in `line_coding.cpp` have `if (b == 1) current = -current;` when the theory says `0` causes a transition at the start?**
   **A:** Because every bit ends on the opposite voltage from where it started. Keeping `current` unchanged on `0` makes the new bit start opposite to where the previous bit ended (creating a transition), while flipping `current` on `1` makes the new bit start at the same voltage the previous bit ended on (no start transition).
7. **Q: Why did we pass `const vector<int>& bits` instead of `vector<int> bits`?**
   **A:** Passing by `const` reference avoids copying the whole vector in memory for each function call while preventing accidental modification of the input bits.
