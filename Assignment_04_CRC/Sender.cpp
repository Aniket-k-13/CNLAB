
#include <iostream>
#include <string>
#include <winsock2.h>
using namespace std;

const int PORT = 5000;
const int MAX_DATA = 1500;
const int MAX_GENERATOR = 128;

bool isBinary(const string &s)
{
    return !s.empty() &&
           s.find_first_not_of("01") == string::npos;
}

bool validGenerator(const string &g)
{
    return g.size() >= 2 &&
           g.size() <= MAX_GENERATOR &&
           g[0] == '1' &&
           g.find('1', 1) != string::npos &&
           isBinary(g);
}

string crcRemainder(string bits, const string &generator)
{
    int n = static_cast<int>(generator.size());

    for (int i = 0; i < static_cast<int>(bits.size()) - n + 1; i++)
    {
        if (bits[i] == '1')
        {
            for (int j = 0; j < n; j++)
            {
                bits[i + j] =
                    (bits[i + j] == generator[j]) ? '0' : '1';
            }
        }
    }

    return bits.substr(bits.size() - n + 1);
}

bool sendAll(SOCKET sock, const string &message)
{
    size_t total = 0;

    while (total < message.size())
    {
        int n = send(sock, message.data() + total,
                     static_cast<int>(message.size() - total), 0);

        if (n == SOCKET_ERROR || n == 0)
            return false;

        total += n;
    }

    return true;
}

int main()
{
    WSADATA wsa;

    if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0)
    {
        cerr << "Winsock initialization failed.\n";
        return 1;
    }

    string data, generator, receiverIP;

    cout << "Enter binary data: ";
    cin >> data;

    cout << "Enter generator polynomial in binary: ";
    cin >> generator;

    if (!isBinary(data) || data.size() > MAX_DATA ||
        !validGenerator(generator))
    {
        cerr << "Invalid data or generator polynomial.\n";
        WSACleanup();
        return 1;
    }

    string padded = data + string(generator.size() - 1, '0');
    string remainder = crcRemainder(padded, generator);
    string codeword = data + remainder;

    cout << "\n----- SENDER -----\n";
    cout << "Original data: " << data << '\n';
    cout << "Generator:     " << generator << '\n';
    cout << "CRC remainder: " << remainder << '\n';
    cout << "Generated codeword: " << codeword << '\n';

    int errorPosition;

    cout << "Bit position to flip (0 = no error, 1-"
         << codeword.size() << " = introduce error): ";
    cin >> errorPosition;

    if (cin.fail() || errorPosition < 0 ||
        errorPosition > static_cast<int>(codeword.size()))
    {
        cerr << "Invalid bit position.\n";
        WSACleanup();
        return 1;
    }

    if (errorPosition > 0)
    {
        codeword[errorPosition - 1] =
            (codeword[errorPosition - 1] == '0') ? '1' : '0';

        cout << "Corrupted codeword: " << codeword << '\n';
    }
    else
    {
        cout << "No error introduced.\n";
    }

    cout << "Enter receiver IPv4 address (127.0.0.1 for same PC): ";
    cin >> receiverIP;

    unsigned long ip = inet_addr(receiverIP.c_str());

    if (ip == INADDR_NONE && receiverIP != "255.255.255.255")
    {
        cerr << "Invalid IPv4 address.\n";
        WSACleanup();
        return 1;
    }

    sockaddr_in server{};
    server.sin_family = AF_INET;
    server.sin_port = htons(PORT);
    server.sin_addr.s_addr = ip;

    SOCKET sock = socket(AF_INET, SOCK_STREAM, IPPROTO_TCP);

    if (sock == INVALID_SOCKET)
    {
        cerr << "Socket creation failed.\n";
        WSACleanup();
        return 1;
    }

    if (connect(sock, (sockaddr *)&server, sizeof(server)) == SOCKET_ERROR)
    {
        cerr << "Connection failed. Start receiver first. Error: "
             << WSAGetLastError() << '\n';
        closesocket(sock);
        WSACleanup();
        return 1;
    }

    string message = data + "|" + generator + "|" + codeword;

    bool success = sendAll(sock, message);

    shutdown(sock, SD_SEND);
    closesocket(sock);
    WSACleanup();

    if (success)
    {
        cout << "Frame transmitted successfully.\n";
    }
    else
    {
        cerr << "Transmission failed.\n";
        return 1;
    }

    return 0;
}
