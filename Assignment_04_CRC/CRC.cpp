
#include <iostream>
using namespace std;

string Divide_CRC(string dividend, const string &divisor)
{
    int n = divisor.length();

    for (int i = 0; i <= (int)dividend.length() - n; i++)
    {
        if (dividend[i] == '1')
        {
            for (int j = 0; j < n; j++)
            {
                dividend[i + j] =
                    (dividend[i + j] == divisor[j]) ? '0' : '1';
            }
        }
    }

    return dividend.substr(dividend.length() - n + 1);
}

bool Is_Binary(const string &s)
{
    for (char c : s)
    {
        if (c != '0' && c != '1')
            return false;
    }
    return !s.empty();
}

int main()
{
    string data, generator;

    cout << "Enter binary data: ";
    cin >> data;

    cout << "Enter generator polynomial in binary: ";
    cin >> generator;

    if (!Is_Binary(data) || !Is_Binary(generator) ||
        generator.length() < 2 || generator[0] != '1' ||
        generator.find('1', 1) == string::npos)
    {
        cout << "Invalid binary data or generator polynomial.\n";
        return 1;
    }

    int r = generator.length() - 1;

    string augmented = data + string(r, '0');
    string remainder = Divide_CRC(augmented, generator);
    string transmitted = data + remainder;

    cout << "\n//------ SENDER ------//\n";
    cout << "Original data:       " << data << '\n';
    cout << "Generator:           " << generator << '\n';
    cout << "Augmented data:      " << augmented << '\n';
    cout << "CRC remainder:       " << remainder << '\n';
    cout << "Transmitted codeword:" << transmitted << '\n';

    string received = transmitted;
    int bit;

    cout << "\nEnter bit position to flip (1 to "
         << received.length()
         << ", or 0 for no error): ";
    cin >> bit;

    if (bit < 0 || bit > (int)received.length())
    {
        cout << "Invalid bit position.\n";
        return 1;
    }

    if (bit > 0)
    {
        received[bit - 1] =
            (received[bit - 1] == '0') ? '1' : '0';
    }

    string check = Divide_CRC(received, generator);

    cout << "\n//------ RECEIVER ------//\n";
    cout << "Received codeword: " << received << '\n';
    cout << "Receiver remainder: " << check << '\n';

    bool errorDetected = check.find('1') != string::npos;

    if (errorDetected)
        cout << "Result: ERROR DETECTED in received data.\n";
    else
        cout << "Result: NO ERROR DETECTED by CRC.\n";

    return 0;
}
