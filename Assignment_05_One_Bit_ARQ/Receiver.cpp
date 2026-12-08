#include <iostream>
#include <string>
#include <winsock2.h>
using namespace std;

#pragma comment(lib, "ws2_32.lib")

const int PORT = 5001;
const int BUFFER_SIZE = 2048;

bool isBit(const string &s)
{
    return s == "0" || s == "1";
}

int main()
{
    WSADATA wsa;

    if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0)
    {
        cerr << "WSAStartup failed.\n";
        return 1;
    }

    SOCKET serverSocket = socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP);

    if (serverSocket == INVALID_SOCKET)
    {
        cerr << "Socket creation failed.\n";
        WSACleanup();
        return 1;
    }

    sockaddr_in server{};
    server.sin_family = AF_INET;
    server.sin_port = htons(PORT);
    server.sin_addr.s_addr = htonl(INADDR_ANY);

    if (bind(serverSocket, (sockaddr *)&server, sizeof(server)) == SOCKET_ERROR)
    {
        cerr << "Bind failed. Error: " << WSAGetLastError() << '\n';
        closesocket(serverSocket);
        WSACleanup();
        return 1;
    }

    cout << "One-Bit ARQ receiver listening on UDP port "
         << PORT << ".\n";
    cout << "Waiting for frames...\n";

    int expected = 0;
    bool running = true;

    while (running)
    {
        char buffer[BUFFER_SIZE];
        sockaddr_in client{};
        int clientLen = sizeof(client);

        int n = recvfrom(serverSocket, buffer, BUFFER_SIZE - 1, 0,
                         (sockaddr *)&client, &clientLen);

        if (n == SOCKET_ERROR)
        {
            cerr << "Receive failed. Error: "
                 << WSAGetLastError() << '\n';
            continue;
        }

        string message(buffer, n);

        size_t p1 = message.find('|');
        size_t p2 = (p1 == string::npos)
                        ? string::npos
                        : message.find('|', p1 + 1);

        if (p1 == string::npos || p2 == string::npos ||
            message.substr(0, p1) != "DATA")
        {
            cout << "Invalid frame discarded.\n";
            continue;
        }

        string seqText = message.substr(p1 + 1, p2 - p1 - 1);
        string payload = message.substr(p2 + 1);

        if (!isBit(seqText))
        {
            cout << "Invalid sequence number. Frame discarded.\n";
            continue;
        }

        int seq = seqText[0] - '0';

        cout << "\nReceived frame: " << message << '\n';

        if (seq == expected)
        {
            cout << "Frame accepted. Sequence number: "
                 << seq << '\n';

            expected = 1 - expected;
        }
        else
        {
            cout << "Duplicate frame " << seq
                 << " discarded.\n";
        }

        string ack = "ACK|" + to_string(seq);

        int sent = sendto(serverSocket, ack.c_str(),
                          static_cast<int>(ack.size()), 0,
                          (sockaddr *)&client, clientLen);

        if (sent == SOCKET_ERROR)
        {
            cerr << "Failed to send ACK.\n";
            continue;
        }

        cout << "Sent " << ack << '\n';

        if (seq == (1 - expected) && payload == "EXIT")
        {
            cout << "Exit message received. Receiver shutting down.\n";
            running = false;
        }
    }

    closesocket(serverSocket);
    WSACleanup();
    return 0;
}