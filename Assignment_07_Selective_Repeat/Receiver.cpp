#include <iostream>
#include <string>
#include <vector>
#include <random>
#include <chrono>
#include <thread>
#include <winsock2.h>
#include <ws2tcpip.h>

#pragma comment(lib, "ws2_32.lib")
using namespace std;

const int PORT = 9000;
const int SENDER_PORT = 9001;
const int BUFFER_SIZE = 2048;

void sendMessage(SOCKET sock, const string &msg,
                 const sockaddr_in &address)
{
    sendto(sock, msg.c_str(), (int)msg.size(), 0,
           (const sockaddr *)&address, sizeof(address));
}

int main()
{
    WSADATA wsa;
    if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0)
    {
        cerr << "Winsock initialization failed.\n";
        return 1;
    }

    SOCKET sock = socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP);
    if (sock == INVALID_SOCKET)
    {
        cerr << "Socket creation failed.\n";
        WSACleanup();
        return 1;
    }

    sockaddr_in server{};
    server.sin_family = AF_INET;
    server.sin_port = htons(PORT);
    server.sin_addr.s_addr = htonl(INADDR_ANY);

    if (bind(sock, (sockaddr *)&server, sizeof(server)) == SOCKET_ERROR)
    {
        cerr << "Bind failed. Port 9000 may already be in use.\n";
        closesocket(sock);
        WSACleanup();
        return 1;
    }

    int lossPercent;
    cout << "Enter simulated data-frame loss percentage (0-100): ";
    cin >> lossPercent;

    if (lossPercent < 0 || lossPercent > 100)
    {
        cerr << "Loss percentage must be between 0 and 100.\n";
        closesocket(sock);
        WSACleanup();
        return 1;
    }

    random_device rd;
    mt19937 rng(rd());
    uniform_int_distribution<int> chance(1, 100);

    vector<bool> received;
    int totalFrames = 0;
    int windowSize = 0;
    int base = 0;
    int receivedCount = 0;
    bool initialized = false;

    char buffer[BUFFER_SIZE];

    cout << "\nSelective Repeat Receiver started on UDP port "
         << PORT << ".\n";
    cout << "Simulated data loss: " << lossPercent << "%\n";
    cout << "Waiting for sender...\n\n";

    while (true)
    {
        sockaddr_in sender{};
        int senderLen = sizeof(sender);

        int n = recvfrom(sock, buffer, BUFFER_SIZE - 1, 0,
                         (sockaddr *)&sender, &senderLen);

        if (n == SOCKET_ERROR)
        {
            continue;
        }

        buffer[n] = '\0';
        string message(buffer);

        if (message.rfind("META|", 0) == 0)
        {
            int total = 0, win = 0;
            size_t separator = message.find('|', 5);

            if (separator == string::npos)
                continue;

            try
            {
                total = stoi(message.substr(5, separator - 5));
                win = stoi(message.substr(separator + 1));
            }
            catch (...)
            {
                continue;
            }

            if (total <= 0 || win <= 0)
                continue;

            if (!initialized)
            {
                totalFrames = total;
                windowSize = win;
                received.assign(totalFrames, false);
                base = 0;
                receivedCount = 0;
                initialized = true;

                cout << "Transfer initialized.\n";
                cout << "Total frames: " << totalFrames
                     << ", Window size: " << windowSize << "\n\n";
            }
            else if (total != totalFrames || win != windowSize)
            {
                continue;
            }

            sendMessage(sock, "META_ACK", sender);
            continue;
        }

        if (!initialized)
            continue;

        if (message.rfind("FIN|", 0) == 0)
        {
            if (receivedCount == totalFrames)
            {
                sendMessage(sock, "FIN_ACK", sender);
                cout << "\nAll frames received. Transfer completed.\n";
                break;
            }
            continue;
        }

        if (message.rfind("DATA|", 0) != 0)
            continue;

        size_t separator = message.find('|', 5);
        if (separator == string::npos)
            continue;

        int seq;
        try
        {
            seq = stoi(message.substr(5, separator - 5));
        }
        catch (...)
        {
            continue;
        }

        string payload = message.substr(separator + 1);

        if (seq < 0 || seq >= totalFrames)
            continue;

        if (chance(rng) <= lossPercent)
        {
            cout << "SIMULATED LOSS: Frame " << seq
                 << " dropped; no ACK sent.\n";
            continue;
        }

        if (received[seq])
        {
            cout << "Duplicate frame " << seq
                 << " received; sending ACK again.\n";
            sendMessage(sock, "ACK|" + to_string(seq), sender);
            continue;
        }

        if (seq >= base && seq < base + windowSize)
        {
            received[seq] = true;
            receivedCount++;

            cout << "Accepted frame " << seq
                 << " | Data: " << payload << "\n";

            sendMessage(sock, "ACK|" + to_string(seq), sender);
            cout << "Sent ACK " << seq << "\n";

            while (base < totalFrames && received[base])
            {
                base++;
            }

            cout << "Receiver window base: " << base << "\n\n";
        }
        else
        {
            cout << "Frame " << seq
                 << " is outside the receiver window; discarded.\n";

            if (seq < base)
            {
                sendMessage(sock, "ACK|" + to_string(seq), sender);
            }
        }
    }

    closesocket(sock);
    WSACleanup();
    return 0;
}