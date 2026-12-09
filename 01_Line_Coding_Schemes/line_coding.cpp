#include <iostream>
#include <string>
#include <vector>
#include <iomanip>

using namespace std;

// Container for a single bit's duration (split into 2 half-bit intervals)
struct SignalLevel {
    int v1; // Voltage during first half of bit period
    int v2; // Voltage during second half of bit period
};

// Represents a full scheme's calculated waveform
struct EncodingResult {
    string name;
    vector<SignalLevel> levels;
};

// Functions to compute each scheme's signal levels
vector<SignalLevel> encodeUnipolarNRZ(const string& data) {
    vector<SignalLevel> levels;
    for (char bit : data) {
        int v = (bit == '1') ? 5 : 0;
        levels.push_back({v, v});
    }
    return levels;
}

vector<SignalLevel> encodePolarNRZL(const string& data) {
    vector<SignalLevel> levels;
    for (char bit : data) {
        int v = (bit == '1') ? 5 : -5;
        levels.push_back({v, v});
    }
    return levels;
}

vector<SignalLevel> encodeNRZI(const string& data) {
    vector<SignalLevel> levels;
    int signal = -5; // Default initial level
    for (char bit : data) {
        if (bit == '1') signal = -signal; // Transition on 1
        levels.push_back({signal, signal});
    }
    return levels;
}

vector<SignalLevel> encodeAMI(const string& data) {
    vector<SignalLevel> levels;
    int signal = -5;
    for (char bit : data) {
        if (bit == '1') {
            signal = -signal; // Alternate polarity on 1
            levels.push_back({signal, signal});
        } else {
            levels.push_back({0, 0});
        }
    }
    return levels;
}

vector<SignalLevel> encodeManchester(const string& data) {
    vector<SignalLevel> levels;
    for (char bit : data) {
        if (bit == '0')
            levels.push_back({5, -5});  // 0 -> High to Low
        else
            levels.push_back({-5, 5});  // 1 -> Low to High
    }
    return levels;
}

vector<SignalLevel> encodeDiffManchester(const string& data) {
    vector<SignalLevel> levels;
    int signal = -5;
    for (char bit : data) {
        if (bit == '0') signal = -signal; // Transition at start if 0
        levels.push_back({signal, -signal}); // Transition mid-bit
        signal = -signal;
    }
    return levels;
}

// Draws all encoding waveforms synchronized on the same time scale
void drawAllWaveforms(const string& data, const vector<EncodingResult>& results) {
    const int labelWidth = 24; // Padding for scheme labels

    // 1. Draw Bit Header & Clock Dividers
    cout << "\n" << string(labelWidth + 2, ' ');
    for (char bit : data) {
        cout << "  " << bit << "    ";
    }
    cout << "\n" << string(labelWidth + 2, ' ');
    for (size_t i = 0; i < data.length(); ++i) {
        cout << "+-----+";
    }
    cout << "\n" << string(75, '-') << "\n";

    // 2. Render Each Encoding Scheme
    for (const auto& res : results) {
        string topRow = "";
        string midRow = "";
        string botRow = "";

        int prevEndVoltage = 0;

        for (size_t i = 0; i < res.levels.size(); ++i) {
            int v1 = res.levels[i].v1;
            int v2 = res.levels[i].v2;

            // Bit boundary vertical line (if voltage changes from previous bit)
            bool boundaryTransition = (i > 0 && v1 != prevEndVoltage);

            if (boundaryTransition) {
                topRow += "|"; midRow += "|"; botRow += "|";
            } else {
                topRow += " "; midRow += " "; botRow += " ";
            }

            // First half of bit
            topRow += (v1 == 5)  ? "---" : "   ";
            midRow += (v1 == 0)  ? "---" : "   ";
            botRow += (v1 == -5) ? "---" : "   ";

            // Mid-bit transition line
            if (v1 != v2) {
                topRow += "|"; midRow += "|"; botRow += "|";
            } else {
                topRow += " "; midRow += " "; botRow += " ";
            }

            // Second half of bit
            topRow += (v2 == 5)  ? "---" : "   ";
            midRow += (v2 == 0)  ? "---" : "   ";
            botRow += (v2 == -5) ? "---" : "   ";

            prevEndVoltage = v2;
        }

        // Output Scheme Name and ASCII Waveform
        cout << left << setw(labelWidth) << (res.name + " (+5V)") << "| " << topRow << "\n";
        cout << left << setw(labelWidth) << " (0V)"                   << "| " << midRow << "\n";
        cout << left << setw(labelWidth) << " (-5V)"                  << "| " << botRow << "\n";
        cout << string(75, '-') << "\n";
    }
}

int main() {
    string data;

    while (true) {
        cout << "\nEnter binary sequence (or type 'exit' to quit): ";
        cin >> data;

        if (data == "exit" || data == "EXIT") {
            cout << "Exiting program. Goodbye!\n";
            break;
        }

        // Input Validation: Ensure string contains only '0' and '1'
        bool valid = true;
        for (char c : data) {
            if (c != '0' && c != '1') {
                valid = false;
                break;
            }
        }

        if (!valid) {
            cout << "Invalid input! Please enter binary digits (0 and 1) only.\n";
            continue;
        }

        // Run all encoding schemes at once
        vector<EncodingResult> results = {
            {"1. Unipolar NRZ",         encodeUnipolarNRZ(data)},
            {"2. Polar NRZ-L",          encodePolarNRZL(data)},
            {"3. NRZI",                 encodeNRZI(data)},
            {"4. Bipolar (AMI)",        encodeAMI(data)},
            {"5. Manchester",           encodeManchester(data)},
            {"6. Diff Manchester",     encodeDiffManchester(data)}
        };

        // Render aligned output
        drawAllWaveforms(data, results);
    }

    return 0;
}
