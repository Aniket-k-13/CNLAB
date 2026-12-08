#include <iostream>
#include <string>
#include <winsock2.h>
using namespace std;

#pragma comment(lib, "ws2_32.lib")

const int PORT = 5001;
const int MAX_ATTEMPTS = 5;
const int TIMEOUT_SECONDS = 3;

bool isBit(const string &s)
{
    return s == "0" || s == "1";
}

bool sendReliable(SOCKET sock, sockaddr_in &receiver,
                  const string &payload, int seq)
{
    string packet = "DATA|" + to_string(seq) + "|" + payload;

    for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++)
    {
        int sent = sendto(sock, packet.c_str(),
                          static_cast<int>(packet.size()), 0,
                          (sockaddr *)&receiver, sizeof(receiver));

        if (sent == SOCKET_ERROR)
        {
            cerr << "sendto failed. Error: "
                 << WSAGetLastError() << '\n';
            return false;
        }

        cout << "\nSent frame: " << packet
             << " (attempt " << attempt << ")\n";
        cout << "Waiting for ACK...\n";

        fd_set readSet;
        FD_ZERO(&readSet);
        FD_SET(sock, &readSet);

        timeval timeout{};
        timeout.tv_sec = TIMEOUT_SECONDS;

        int ready = select(0, &readSet, nullptr, nullptr, &timeout);

        if (ready == SOCKET_ERROR)
        {
            cerr << "select failed.\n";
            return false;
        }

        if (ready == 0)
        {
            cout << "Timeout. Retransmitting frame...\n";
            continue;
        }

        char buffer[512];
        sockaddr_in from{};
        int fromLen = sizeof(from);

        int n = recvfrom(sock, buffer, sizeof(buffer) - 1, 0,
                         (sockaddr *)&from, &fromLen);

        if (n == SOCKET_ERROR)
        {
            cout << "ACK receive failed; retrying if possible.\n";
            continue;
        }

        string ack(buffer, n);
        cout << "Received: " << ack << '\n';

        if (from.sin_addr.s_addr != receiver.sin_addr.s_addr ||
            from.sin_port != receiver.sin_port)
        {
            cout << "ACK from unexpected endpoint ignored.\n";
            continue;
        }

        if (ack == "ACK|" + to_string(seq))
        {
            cout << "Correct ACK received for frame "
                 << seq << ".\n";
            return true;
        }

        cout << "Unexpected ACK; waiting for the correct ACK.\n";
    }

    cout << "Maximum attempts reached. Transmission failed.\n";
    return false;
}

int main()
{
    WSADATA wsa;

    if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0)
    {
        cerr << "WSAStartup failed.\n";
        return 1;
    }

    SOCKET sock = socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP);

    if (sock == INVALID_SOCKET)
    {
        cerr << "Socket creation failed.\n";
        WSACleanup();
        return 1;
    }

    string ip;
    cout << "Enter receiver IPv4 address "
         << "(127.0.0.1 for same PC): ";
    cin >> ip;

    unsigned long address = inet_addr(ip.c_str());

    if (address == INADDR_NONE && ip != "255.255.255.255")
    {
        cerr << "Invalid IPv4 address.\n";
        closesocket(sock);
        WSACleanup();
        return 1;
    }

    sockaddr_in receiver{};
    receiver.sin_family = AF_INET;
    receiver.sin_port = htons(PORT);
    receiver.sin_addr.s_addr = address;

    int seq = 0;
    cin.ignore(10000, '\n');

    cout << "\nOne-Bit ARQ sender started.\n";
    cout << "Type EXIT to finish.\n";

    while (true)
    {
        string payload;

        cout << "\nEnter message: ";
        if (!getline(cin, payload))
            break;

        if (payload.empty())
        {
            cout << "Empty messages are not allowed.\n";
            continue;
        }

        if (!sendReliable(sock, receiver, payload, seq))
        {
            cout << "Stopping sender because delivery was not confirmed.\n";
            break;
        }

        if (payload == "EXIT")
        {
            cout << "Chat ended successfully.\n";
            break;
        }

        seq = 1 - seq;
    }

    closesocket(sock);
    WSACleanup();
    return 0;
}
