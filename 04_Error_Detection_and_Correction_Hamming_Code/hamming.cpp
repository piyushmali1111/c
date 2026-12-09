#include <iostream>
#include <vector>
#include <string>
using namespace std;

int main() {
    string bin;
    cout << "Enter 8-bit binary data: ";
    cin >> bin;

    // Ensure the input is exactly 8 bits containing only 0s and 1s
    if (bin.length() != 8 || bin.find_first_not_of("01") != string::npos) {
        cout << "Invalid input! Enter exactly 8 binary bits (0 or 1).\n";
        return 1;
    }

    // Convert each character ('0' or '1') into integer 0 or 1
    vector<int> d(8);
    for (int i = 0; i < 8; ++i) {
        d[i] = bin[i] - '0';
    }

    // 1-based 12-bit Hamming codeword (index 0 is unused)
    // Parity bits go at powers of 2: 1, 2, 4, 8
    // Data bits go at the remaining positions: 3, 5, 6, 7, 9, 10, 11, 12
    vector<int> h(13, 0);
    h[3] = d[0];
    h[5] = d[1];
    h[6] = d[2];
    h[7] = d[3];
    h[9] = d[4];
    h[10] = d[5];
    h[11] = d[6];
    h[12] = d[7];

    // Compute even parity bits using XOR
    h[1] = h[3] ^ h[5] ^ h[7] ^ h[9] ^ h[11];
    h[2] = h[3] ^ h[6] ^ h[7] ^ h[10] ^ h[11];
    h[4] = h[5] ^ h[6] ^ h[7] ^ h[12];
    h[8] = h[9] ^ h[10] ^ h[11] ^ h[12];

    cout << "Encoded 12-bit Hamming Code: ";
    for (int i = 1; i <= 12; ++i) cout << h[i];
    cout << "\n";

    // Simulate a single-bit error at position 5
    h[5] ^= 1;
    cout << "Received Code with Error injected at bit 5: ";
    for (int i = 1; i <= 12; ++i) cout << h[i];
    cout << "\n";

    // Recalculate parity checks at the receiver to get syndrome bits (s8 s4 s2 s1)
    int s1 = h[1] ^ h[3] ^ h[5] ^ h[7] ^ h[9] ^ h[11];
    int s2 = h[2] ^ h[3] ^ h[6] ^ h[7] ^ h[10] ^ h[11];
    int s4 = h[4] ^ h[5] ^ h[6] ^ h[7] ^ h[12];
    int s8 = h[8] ^ h[9] ^ h[10] ^ h[11] ^ h[12];

    // Combine syndrome bits into the 1-based decimal error position
    int errorPos = s1 * 1 + s2 * 2 + s4 * 4 + s8 * 8;
    cout << "Calculated Syndrome Error Position: Bit " << errorPos << "\n";

    // Flip the corrupted bit back if an error was found
    if (errorPos > 0 && errorPos <= 12) {
        h[errorPos] ^= 1;
        cout << "Corrected Hamming Code: ";
        for (int i = 1; i <= 12; ++i) cout << h[i];
        cout << "\n";
    } else {
        cout << "No error detected.\n";
    }

    return 0;
}