#include <iostream>
#include <string>
#include <cmath>
using namespace std;

// Find number of parity bits required
int getParityBits(int m) {
    int r = 0;

    while (pow(2, r) < (m + r + 1))
        r++;

    return r;
}

// Generate Hamming code at sender
string generateHamming(string data) {
    int m = data.length();
    int r = getParityBits(m);

    int total = m + r;

    // 1-indexed Hamming array
    string hamming(total + 1, '0');

    int j = 0;

    // Put data bits in non-parity positions
    for (int i = 1; i <= total; i++) {
        if ((i & (i - 1)) != 0) {
            hamming[i] = data[j++];
        }
    }

    // Calculate parity bits
    for (int p = 1; p <= total; p *= 2) {
        int parity = 0;

        for (int i = 1; i <= total; i++) {
            if (i & p) {
                if (hamming[i] == '1')
                    parity++;
            }
        }

        hamming[p] = (parity % 2 == 0) ? '0' : '1';
    }

    // Convert to normal string
    string result = "";

    for (int i = 1; i <= total; i++)
        result += hamming[i];

    return result;
}

// Detect and correct error at receiver
string checkHamming(string received) {
    int n = received.length();

    // Make it 1-indexed
    string hamming = " " + received;

    int errorPosition = 0;

    // Calculate syndrome
    for (int p = 1; p <= n; p *= 2) {
        int parity = 0;

        for (int i = 1; i <= n; i++) {
            if (i & p) {
                if (hamming[i] == '1')
                    parity++;
            }
        }

        if (parity % 2 != 0)
            errorPosition += p;
    }

    if (errorPosition == 0) {
        cout << "\nNo Error Detected.\n";
    }
    else {
        cout << "\nError Detected at position: "
             << errorPosition << endl;

        // Correct the error
        hamming[errorPosition] =
            (hamming[errorPosition] == '0') ? '1' : '0';

        cout << "Corrected Data: ";

        for (int i = 1; i <= n; i++)
            cout << hamming[i];

        cout << endl;
    }

    // Extract original data bits
    string data = "";

    for (int i = 1; i <= n; i++) {
        if ((i & (i - 1)) != 0)
            data += hamming[i];
    }

    return data;
}

int main() {
    int ch;
    string data, transmit, received;

    do {
        cout << "\nHamming Code Error Detection\n";
        cout << "1. Sender\n";
        cout << "2. Receiver\n";
        cout << "3. Exit\n";
        cout << "Enter choice: ";
        cin >> ch;

        switch (ch) {

        case 1: {
            cout << "Enter data bits: ";
            cin >> data;

            transmit = generateHamming(data);

            cout << "\nOriginal Data: " << data << endl;
            cout << "Hamming Code: " << transmit << endl;

            break;
        }

        case 2: {
            cout << "Enter received Hamming code: ";
            cin >> received;

            cout << "\nReceived Data: " << received << endl;

            string correctedData = checkHamming(received);

            cout << "Original Data Bits: "
                 << correctedData << endl;

            break;
        }

        case 3:
            cout << "Exiting\n";
            break;

        default:
            cout << "Invalid Choice\n";
        }

    } while (ch != 3);

    return 0;
}
