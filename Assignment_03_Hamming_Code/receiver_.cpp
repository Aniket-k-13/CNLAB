#include <cstdlib>
#include <iostream>
#include <sstream>
#include <string>
#include <winsock2.h>
#include <ws2tcpip.h>

#pragma comment(lib, "Ws2_32.lib")
using namespace std;

static bool receiveAll(SOCKET sock, string &out) {
    char buf[512];
    while (true) {
        int n = recv(sock, buf, sizeof(buf), 0);
        if (n == 0) return true;
        if (n == SOCKET_ERROR) return false;
        out.append(buf, n);
    }
}

static string decodeCodeword(string code) {
    int total = static_cast<int>(code.size());
    int errorPos = 0;
    for (int p = 1; p <= total; p *= 2) {
        int parity = 0;
        for (int pos = 1; pos <= total; pos++) {
            if ((pos & p) != 0) parity ^= (code[pos - 1] - '0');
        }
        if (parity != 0) errorPos += p;
    }
    if (errorPos == 0) {
        cout << "  No error detected.\n";
    } else if (errorPos <= total) {
        cout << "  Error detected at bit position: " << errorPos << " -> corrected.\n";
        code[errorPos - 1] = (code[errorPos - 1] == '0') ? '1' : '0';
    } else {
        cout << "  Invalid syndrome.\n";
    }
    string bits;
    for (int pos = 1; pos <= total; pos++) {
        if ((pos & (pos - 1)) != 0) bits.push_back(code[pos - 1]);
    }
    return bits;
}

int main() {
    WSADATA wsa;
    if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0) {
        cerr << "WSAStartup failed.\n";
        return 1;
    }

    SOCKET serverSock = socket(AF_INET, SOCK_STREAM, IPPROTO_TCP);
    if (serverSock == INVALID_SOCKET) {
        WSACleanup();
        return 1;
    }

    sockaddr_in server{};
    server.sin_family = AF_INET;
    server.sin_port = htons(54000);
    server.sin_addr.s_addr = htonl(INADDR_ANY);

    if (bind(serverSock, reinterpret_cast<sockaddr *>(&server), sizeof(server)) == SOCKET_ERROR ||
        listen(serverSock, 5) == SOCKET_ERROR) {
        cerr << "Bind/Listen failed.\n";
        closesocket(serverSock);
        WSACleanup();
        return 1;
    }

    cout << "Hamming receiver listening on TCP port 54000...\n";
    SOCKET clientSock = accept(serverSock, nullptr, nullptr);
    if (clientSock == INVALID_SOCKET) {
        closesocket(serverSock);
        WSACleanup();
        return 1;
    }

    string payload;
    if (!receiveAll(clientSock, payload) || payload.empty()) {
        cerr << "Failed to receive payload.\n";
        closesocket(clientSock);
        closesocket(serverSock);
        WSACleanup();
        return 1;
    }

    size_t sep = payload.find('|');
    if (sep == string::npos) {
        // Legacy 7-bit raw Hamming(7,4) fallback
        string dataBits = decodeCodeword(payload);
        cout << "Recovered data: " << dataBits << '\n';
    } else {
        int mode = atoi(payload.substr(0, sep).c_str());
        string body = payload.substr(sep + 1);
        stringstream ss(body);
        string cw;
        string recoveredText;
        int idx = 0;
        while (getline(ss, cw, ',')) {
            if (cw.empty()) continue;
            cout << "Codeword[" << idx++ << "]: " << cw << '\n';
            string bits = decodeCodeword(cw);
            if (mode == 7 || mode == 8) {
                unsigned int ch = 0;
                for (char b : bits) ch = (ch << 1) | static_cast<unsigned int>(b - '0');
                recoveredText.push_back(static_cast<char>(ch));
            } else {
                recoveredText += bits;
            }
        }
        cout << "Recovered data: " << recoveredText << '\n';
    }

    closesocket(clientSock);
    closesocket(serverSock);
    WSACleanup();
    return 0;
}
