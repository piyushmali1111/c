#include <iostream>
#include <vector>
#include <string>

using namespace std;

void unipolarNRZ(const vector<int>& bits) {
    cout << "Unipolar NRZ:\n+V | ";
    for (int b : bits) cout << (b == 1 ? "---- " : "     ");
    cout << "\n 0 | ";
    for (int b : bits) cout << (b == 0 ? "---- " : "     ");
    cout << "\n";
}

void polarNRZL(const vector<int>& bits) {
    cout << "Polar NRZ-L:\n+V | ";
    for (int b : bits) cout << (b == 0 ? "---- " : "     ");
    cout << "\n-V | ";
    for (int b : bits) cout << (b == 1 ? "---- " : "     ");
    cout << "\n";
}

void polarNRZI(const vector<int>& bits) {
    cout << "Polar NRZ-I:\n";
    int currentLevel = 1;
    vector<int> levels;
    for (int b : bits) {
        if (b == 1) currentLevel = (currentLevel == 1) ? -1 : 1;
        levels.push_back(currentLevel);
    }
    cout << "+V | ";
    for (int lvl : levels) cout << (lvl == 1 ? "---- " : "     ");
    cout << "\n-V | ";
    for (int lvl : levels) cout << (lvl == -1 ? "---- " : "     ");
    cout << "\n";
}

void bipolarAMI(const vector<int>& bits) {
    cout << "Bipolar AMI:\n";
    int lastPolarity = -1;
    vector<int> levels;
    for (int b : bits) {
        if (b == 0) {
            levels.push_back(0);
        } else {
            lastPolarity = (lastPolarity == 1) ? -1 : 1;
            levels.push_back(lastPolarity);
        }
    }
    cout << "+V | ";
    for (int lvl : levels) cout << (lvl == 1 ? "---- " : "     ");
    cout << "\n 0 | ";
    for (int lvl : levels) cout << (lvl == 0 ? "---- " : "     ");
    cout << "\n-V | ";
    for (int lvl : levels) cout << (lvl == -1 ? "---- " : "     ");
    cout << "\n";
}

void manchester(const vector<int>& bits) {
    cout << "Manchester:\n";
    cout << "+V | ";
    for (int b : bits) cout << (b == 0 ? "--   " : "  -- ");
    cout << "\n-V | ";
    for (int b : bits) cout << (b == 0 ? "  -- " : "--   ");
    cout << "\n";
}

void diffManchester(const vector<int>& bits) {
    cout << "Differential Manchester:\n";
    int current = 1;
    vector<int> levels;
    for (int b : bits) {
        if (b == 1) current = -current;
        levels.push_back(current);
    }
    cout << "+V | ";
    for (int lvl : levels) cout << (lvl == 1 ? "--   " : "  -- ");
    cout << "\n-V | ";
    for (int lvl : levels) cout << (lvl == 1 ? "  -- " : "--   ");
    cout << "\n";
}

int main() {
    vector<int> bits = {1, 0, 1, 1, 0, 0, 1};
    cout << "Input Bits: ";
    for (int b : bits) cout << b << " ";
    cout << "\n\n";

    unipolarNRZ(bits);
    cout << "\n";
    polarNRZL(bits);
    cout << "\n";
    polarNRZI(bits);
    cout << "\n";
    bipolarAMI(bits);
    cout << "\n";
    manchester(bits);
    cout << "\n";
    diffManchester(bits);

    return 0;
}
