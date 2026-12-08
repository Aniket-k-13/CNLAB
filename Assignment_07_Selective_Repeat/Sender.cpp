#include <iostream>
#include <sstream>
#include <string>
#include <vector>
#include <winsock2.h>
#include <ws2tcpip.h>
#include <windows.h>

#pragma comment(lib, "ws2_32.lib")
using namespace std;

const int RECEIVER_PORT = 9000;
const int TIMEOUT_MS = 800;
const int MAX_RETRIES = 10;
const int BUFFER_SIZE = 2048;

int main() {
    WSADATA wsa;
    if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0) {
        cerr << "Winsock initialization failed.\n";
        return 1;
    }

    SOCKET sock = socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP);
    if (sock == INVALID_SOCKET) {
        WSACleanup();
        return 1;
    }

    DWORD tv = 100;
    setsockopt(sock, SOL_SOCKET, SO_RCVTIMEO, reinterpret_cast<const char*>(&tv), sizeof(tv));

    string ip;
    cout << "Enter receiver IPv4 address (127.0.0.1 for same PC): ";
    cin >> ip;

    sockaddr_in receiver{};
    receiver.sin_family = AF_INET;
    receiver.sin_port = htons(RECEIVER_PORT);
    receiver.sin_addr.s_addr = inet_addr(ip.c_str());
    if (receiver.sin_addr.s_addr == INADDR_NONE && ip != "255.255.255.255") {
        cerr << "Invalid IP address.\n";
        closesocket(sock);
        WSACleanup();
        return 1;
    }

    int totalFrames = 0, windowSize = 0;
    cout << "Enter total number of frames: ";
    cin >> totalFrames;
    cout << "Enter window size: ";
    cin >> windowSize;
    cin.ignore(10000, '\n');

    if (totalFrames <= 0 || windowSize <= 0) {
        cerr << "Invalid frame count or window size.\n";
        closesocket(sock);
        WSACleanup();
        return 1;
    }

    vector<string> frames(totalFrames);
    for (int i = 0; i < totalFrames; i++) {
        cout << "Enter data for frame " << i << ": ";
        getline(cin, frames[i]);
    }

    // Handshake META|<total>|<win>
    ostringstream meta;
    meta << "META|" << totalFrames << "|" << windowSize;
    string metaStr = meta.str();
    char buf[BUFFER_SIZE];
    bool metaAcked = false;

    for (int attempt = 1; attempt <= MAX_RETRIES && !metaAcked; attempt++) {
        sendto(sock, metaStr.c_str(), static_cast<int>(metaStr.size()), 0,
               reinterpret_cast<sockaddr*>(&receiver), sizeof(receiver));
        sockaddr_in from{};
        int flen = sizeof(from);
        int n = recvfrom(sock, buf, sizeof(buf) - 1, 0, reinterpret_cast<sockaddr*>(&from), &flen);
        if (n > 0) {
            buf[n] = '\0';
            if (string(buf) == "META_ACK") metaAcked = true;
        }
    }
    if (!metaAcked) {
        cerr << "Receiver did not acknowledge META.\n";
        closesocket(sock);
        WSACleanup();
        return 1;
    }

    vector<bool> acked(totalFrames, false);
    vector<bool> sent(totalFrames, false);
    vector<DWORD> sentTime(totalFrames, 0);
    vector<int> retries(totalFrames, 0);
    int base = 0, nextSeq = 0;

    while (base < totalFrames) {
        while (nextSeq < totalFrames && nextSeq < base + windowSize) {
            ostringstream pkt;
            pkt << "DATA|" << nextSeq << "|" << frames[nextSeq];
            string p = pkt.str();
            sendto(sock, p.c_str(), static_cast<int>(p.size()), 0,
                   reinterpret_cast<sockaddr*>(&receiver), sizeof(receiver));
            cout << "[TX] Sent frame " << nextSeq << " | Data: " << frames[nextSeq] << "\n";
            sent[nextSeq] = true;
            sentTime[nextSeq] = GetTickCount();
            nextSeq++;
        }

        sockaddr_in from{};
        int flen = sizeof(from);
        int n = recvfrom(sock, buf, sizeof(buf) - 1, 0, reinterpret_cast<sockaddr*>(&from), &flen);
        if (n > 0) {
            buf[n] = '\0';
            string msg(buf);
            if (msg.rfind("ACK|", 0) == 0) {
                int seq = atoi(msg.substr(4).c_str());
                if (seq >= 0 && seq < totalFrames && !acked[seq]) {
                    acked[seq] = true;
                    cout << "[TX] Received ACK " << seq << "\n";
                    while (base < totalFrames && acked[base]) base++;
                }
            }
        }

        DWORD now = GetTickCount();
        for (int i = base; i < nextSeq; i++) {
            if (sent[i] && !acked[i] && (now - sentTime[i]) >= static_cast<DWORD>(TIMEOUT_MS)) {
                if (++retries[i] > MAX_RETRIES) {
                    cerr << "Max retries exceeded for frame " << i << ".\n";
                    closesocket(sock);
                    WSACleanup();
                    return 1;
                }
                ostringstream pkt;
                pkt << "DATA|" << i << "|" << frames[i];
                string p = pkt.str();
                sendto(sock, p.c_str(), static_cast<int>(p.size()), 0,
                       reinterpret_cast<sockaddr*>(&receiver), sizeof(receiver));
                cout << "[TX] Timeout -> Retransmitted ONLY frame " << i << "\n";
                sentTime[i] = now;
            }
        }
    }

    string fin = "FIN|" + to_string(totalFrames);
    for (int attempt = 1; attempt <= 5; attempt++) {
        sendto(sock, fin.c_str(), static_cast<int>(fin.size()), 0,
               reinterpret_cast<sockaddr*>(&receiver), sizeof(receiver));
        sockaddr_in from{};
        int flen = sizeof(from);
        int n = recvfrom(sock, buf, sizeof(buf) - 1, 0, reinterpret_cast<sockaddr*>(&from), &flen);
        if (n > 0) {
            buf[n] = '\0';
            if (string(buf) == "FIN_ACK") break;
        }
    }

    cout << "\nAll " << totalFrames << " frames transferred successfully via Selective Repeat!\n";
    closesocket(sock);
    WSACleanup();
    return 0;
}
