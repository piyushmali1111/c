#include <iostream>
#include <string>
using namespace std;

// Performs bitwise XOR on two equal-length binary strings, skipping index 0
// (since the leading bit always cancels out during modulo-2 division)
string xorOperation(string a, string b) {
    string result = "";
    for (size_t i = 1; i < b.length(); i++) {
        result += (a[i] == b[i]) ? '0' : '1';
    }
    return result;
}

// Performs modulo-2 binary division and returns the (divisor.length() - 1)-bit remainder
string modulo2Division(string dividend, string divisor) {
    int divLen = divisor.length();
    int pick = divLen;
    string tmp = dividend.substr(0, pick);
    int n = dividend.length();

    while (pick < n) {
        if (tmp[0] == '1') {
            tmp = xorOperation(divisor, tmp) + dividend[pick];
        } else {
            tmp = xorOperation(string(divLen, '0'), tmp) + dividend[pick];
        }
        pick += 1;
    }

    // Final XOR step for the last window
    if (tmp[0] == '1') {
        tmp = xorOperation(divisor, tmp);
    } else {
        tmp = xorOperation(string(divLen, '0'), tmp);
    }

    return tmp;
}

void encodeAndCheck(string data, string generator) {
    cout << "Binary Data: " << data << endl;
    cout << "CRC Generator: " << generator << endl;

    int genLen = generator.length();

    // Append (genLen - 1) zeros to the data before division
    string appendedData = data + string(genLen - 1, '0');
    string remainder = modulo2Division(appendedData, generator);
    cout << "Calculated CRC: " << remainder << endl;

    // Transmitted codeword = original data + CRC remainder
    string transmittedPacket = data + remainder;
    cout << "Transmitted Packet: " << transmittedPacket << endl;

    // Receiver verification on uncorrupted packet
    string receiverCheck = modulo2Division(transmittedPacket, generator);
    cout << "Receiver Check Remainder: " << receiverCheck << endl;

    if (receiverCheck.find('1') == string::npos) {
        cout << "Status: No Error Detected." << endl;
    } else {
        cout << "Status: Error Detected! Data is corrupted." << endl;
    }

    // Simulate a 1-bit transmission error
    cout << "\n--- Simulating 1-bit Transmission Error ---" << endl;
    string corruptedPacket = transmittedPacket;
    size_t errIdx = (corruptedPacket.length() > 3) ? 3 : 0;
    corruptedPacket[errIdx] = (corruptedPacket[errIdx] == '0') ? '1' : '0';

    cout << "Corrupted Packet: " << corruptedPacket << endl;
    string corruptedCheck = modulo2Division(corruptedPacket, generator);
    cout << "Receiver Check Remainder: " << corruptedCheck << endl;

    if (corruptedCheck.find('1') == string::npos) {
        cout << "Status: No Error Detected." << endl;
    } else {
        cout << "Status: Error Detected! Data is corrupted." << endl;
    }
}

int main() {
    string data;
    string generator = "1101"; // Change or read via cin if you want custom generators

    cout << "Enter binary data: ";
    cin >> data;

    // Validate binary input
    if (data.empty() || data.find_first_not_of("01") != string::npos) {
        cout << "Invalid input! Enter only 0s and 1s." << endl;
        return 1;
    }

    encodeAndCheck(data, generator);
    return 0;
}