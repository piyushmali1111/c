#include <iostream>
#include <string>
using namespace std;

// Perform modulo-2 division (XOR division)
string modulo2Division(string data, string generator)
{
    int n = generator.length();

    for (int i = 0; i <= data.length() - n; i++)
    {
        if (data[i] == '1')
        {
            for (int j = 0; j < n; j++)
            {
                data[i + j] =
                    (data[i + j] == generator[j]) ? '0' : '1';
            }
        }
    }

    // Return remainder
    return data.substr(data.length() - n + 1);
}

// Generate CRC code
string generateCRC(string data, string generator)
{
    int r = generator.length() - 1;

    // Append r zeros
    string appendedData = data + string(r, '0');

    // Find remainder
    string remainder = modulo2Division(appendedData, generator);

    // CRC code = data + remainder
    return data + remainder;
}

// Check received CRC code
bool checkCRC(string received, string generator)
{
    string remainder = modulo2Division(received, generator);

    // If remainder contains only zeros → no error
    for (char bit : remainder)
    {
        if (bit == '1')
            return false;
    }

    return true;
}

int main()
{
    string data;
    string generator;
    string transmitted;
    string received;

    cout << "CRC Error Detection\n";

    cout << "\nEnter 7-bit or 8-bit ASCII code: ";
    cin >> data;

    // Validate ASCII length
    if (data.length() != 7 && data.length() != 8)
    {
        cout << "Invalid input! Enter exactly 7 or 8 bits.\n";
        return 0;
    }

    // Validate binary input
    for (char bit : data)
    {
        if (bit != '0' && bit != '1')
        {
            cout << "Invalid input! Enter only 0 and 1.\n";
            return 0;
        }
    }

    cout << "Enter generator polynomial in binary: ";
    cin >> generator;

    // Generate CRC
    transmitted = generateCRC(data, generator);

    cout << "\nOriginal Data: " << data << endl;
    cout << "Generator:     " << generator << endl;
    cout << "Transmitted CRC Code: " << transmitted << endl;

    // Receiver
    cout << "\nEnter received CRC code: ";
    cin >> received;

    if (checkCRC(received, generator))
    {
        cout << "\nNo Error Detected." << endl;
    }
    else
    {
        cout << "\nError Detected!" << endl;
    }

    return 0;
}
