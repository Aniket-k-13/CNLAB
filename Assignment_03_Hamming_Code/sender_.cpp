#include <iostream>
#include <sstream>
#include <string>
#include <vector>
#include <winsock2.h>
#include <ws2tcpip.h>

#pragma comment(lib, "Ws2_32.lib")
using namespace std;

static bool sendAll(SOCKET sock, const char *data, int length) {
    int total = 0;
    while (total < length) {
        int n = send(sock, data + total, length - total, 0);
        if (n <= 0) return false;
        total += n;
    }
    return true;
}

static int parityCount(int m) {
    int r = 0;
    while ((1 << r) < (m + r + 1)) r++;
    return r;
}

static string encodeHammingBits(const string &bits) {
    int m = static_cast<int>(bits.size());
    int r = parityCount(m);
    int total = m + r;
    string code(total, '0');
    int j = 0;
    for (int pos = 1; pos <= total; pos++) {
        if ((pos & (pos - 1)) != 0) {
            code[pos - 1] = bits[j++];
        }
    }
    for (int p = 1; p <= total; p *= 2) {
        int parity = 0;
        for (int pos = 1; pos <= total; pos++) {
            if (pos != p && (pos & p) != 0) {
                parity ^= (code[pos - 1] - '0');
            }
        }
        code[p - 1] = parity ? '1' : '0';
    }
    return code;
}

static string charToBits(unsigned char ch, int width) {
    string out;
    for (int b = width - 1; b >= 0; b--) {
        out.push_back(((ch >> b) & 1) ? '1' : '0');
    }
    return out;
}

int main() {
    WSADATA wsa;
    if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0) {
        cerr << "WSAStartup failed.\n";
        return 1;
    }

    int mode = 8;
    cout << "Select mode (7 = 7-bit ASCII, 8 = 8-bit ASCII, 4 = 4-bit binary): ";
    cin >> mode;
    cin.ignore(10000, '\n');

    vector<string> codewords;
    if (mode == 7 || mode == 8) {
        string text;
        cout << "Enter ASCII string: ";
        getline(cin, text);
        if (text.empty()) {
            cerr << "Empty input.\n";
            WSACleanup();
            return 1;
        }
        for (size_t i = 0; i < text.size(); i++) {
            unsigned char ch = static_cast<unsigned char>(text[i]);
            if (mode == 7) ch &= 0x7F;
            string cw = encodeHammingBits(charToBits(ch, mode));
            cout << "Char[" << i << "] '" << static_cast<char>(ch) << "' -> Hamming(" << cw.size() << "," << mode << "): " << cw << '\n';
            codewords.push_back(cw);
        }
    } else if (mode == 4) {
        string data;
        cout << "Enter 4 data bits (e.g. 1011): ";
        cin >> data;
        if (data.size() != 4 || data.find_first_not_of("01") != string::npos) {
            cerr << "Invalid 4-bit input.\n";
            WSACleanup();
            return 1;
        }
        string cw = encodeHammingBits(data);
        cout << "Generated Hamming(7,4): " << cw << '\n';
        codewords.push_back(cw);
    } else {
        cerr << "Unsupported mode.\n";
        WSACleanup();
        return 1;
    }

    int charIdx = 0;
    if (codewords.size() > 1) {
        cout << "Character index to corrupt (0-" << codewords.size() - 1 << ", or -1 for no error): ";
        cin >> charIdx;
    }
    int bitPos = 0;
    if (charIdx >= 0 && charIdx < static_cast<int>(codewords.size())) {
        cout << "Bit position to flip (0 = no error, 1-" << codewords[charIdx].size() << " = error): ";
        cin >> bitPos;
        if (bitPos >= 1 && bitPos <= static_cast<int>(codewords[charIdx].size())) {
            codewords[charIdx][bitPos - 1] = (codewords[charIdx][bitPos - 1] == '0') ? '1' : '0';
            cout << "Corrupted codeword[" << charIdx << "]: " << codewords[charIdx] << '\n';
        }
    }

    string receiverIP;
    cout << "Enter receiver IPv4 address (127.0.0.1 for same PC): ";
    cin >> receiverIP;

    unsigned long ip = inet_addr(receiverIP.c_str());
    if (ip == INADDR_NONE && receiverIP != "255.255.255.255") {
        cerr << "Invalid IPv4 address.\n";
        WSACleanup();
        return 1;
    }

    sockaddr_in server{};
    server.sin_family = AF_INET;
    server.sin_port = htons(54000);
    server.sin_addr.s_addr = ip;

    SOCKET sock = socket(AF_INET, SOCK_STREAM, IPPROTO_TCP);
    if (sock == INVALID_SOCKET) {
        cerr << "Socket creation failed.\n";
        WSACleanup();
        return 1;
    }
    if (connect(sock, reinterpret_cast<sockaddr *>(&server), sizeof(server)) == SOCKET_ERROR) {
        cerr << "Connection failed. Error: " << WSAGetLastError() << '\n';
        closesocket(sock);
        WSACleanup();
        return 1;
    }

    ostringstream frame;
    frame << mode << "|";
    for (size_t i = 0; i < codewords.size(); i++) {
        if (i > 0) frame << ",";
        frame << codewords[i];
    }
    string payload = frame.str();
    if (sendAll(sock, payload.c_str(), static_cast<int>(payload.size()))) {
        cout << "Transmitted Hamming frame successfully.\n";
    } else {
        cerr << "Transmission failed.\n";
    }

    shutdown(sock, SD_SEND);
    closesocket(sock);
    WSACleanup();
    return 0;
}
