#include <iostream>
#include <string>
using namespace std;

// Find number of parity bits required
int findParityBits(int m)
{
    int r = 0;

    while ((1 << r) < (m + r + 1))
    {
        r++;
    }

    return r;
}

// ---------------- SENDER ----------------

string hammingSender(string data)
{
    int m = data.length();
    int r = findParityBits(m);

    int total = m + r;

    // 1-based indexing
    string code(total + 1, '0');

    int j = 0;

    // Place data bits
    for (int i = 1; i <= total; i++)
    {
        // Non-power-of-2 positions are data positions
        if ((i & (i - 1)) != 0)
        {
            code[i] = data[j];
            j++;
        }
    }

    // Calculate parity bits
    for (int p = 1; p <= total; p *= 2)
    {
        int count = 0;

        // Check all positions containing this parity bit
        for (int i = 1; i <= total; i++)
        {
            if (i & p)
            {
                if (code[i] == '1')
                    count++;
            }
        }

        // Even parity
        if (count % 2 == 0)
            code[p] = '0';
        else
            code[p] = '1';
    }

    return code.substr(1);
}

// ---------------- RECEIVER ----------------

void hammingReceiver(string received)
{
    int total = received.length();

    // 1-based indexing
    string code = " " + received;

    int errorPosition = 0;

    // Calculate syndrome
    for (int p = 1; p <= total; p *= 2)
    {
        int count = 0;

        for (int i = 1; i <= total; i++)
        {
            if (i & p)
            {
                if (code[i] == '1')
                    count++;
            }
        }

        // Wrong parity
        if (count % 2 != 0)
        {
            errorPosition += p;
        }
    }

    // Check result
    if (errorPosition == 0)
    {
        cout << "\nNo error detected." << endl;
    }
    else
    {
        cout << "\nError detected at position: "
             << errorPosition << endl;

        // Correct the bit
        if (code[errorPosition] == '0')
            code[errorPosition] = '1';
        else
            code[errorPosition] = '0';

        cout << "Corrected Hamming code: ";

        for (int i = 1; i <= total; i++)
        {
            cout << code[i];
        }

        cout << endl;
    }

    // Extract original data
    string data = "";

    for (int i = 1; i <= total; i++)
    {
        if ((i & (i - 1)) != 0)
        {
            data += code[i];
        }
    }

    cout << "Recovered data: " << data << endl;
}

// ---------------- MAIN ----------------

int main()
{
    string data;

    cout << "Enter data bits: ";
    cin >> data;

    // Sender
    string code = hammingSender(data);

    cout << "\n--- SENDER ---" << endl;
    cout << "Original data : " << data << endl;
    cout << "Hamming code  : " << code << endl;

    // Introduce an error
    int error;
    cout << "\nEnter error position (0 for no error): ";
    cin >> error;

    if (error != 0 && error <= code.length())
    {
        // Convert position to string index
        int index = error - 1;

        if (code[index] == '0')
            code[index] = '1';
        else
            code[index] = '0';

        cout << "Corrupted code: " << code << endl;
    }

    // Receiver
    cout << "\n--- RECEIVER ---" << endl;

    hammingReceiver(code);

    return 0;
}
