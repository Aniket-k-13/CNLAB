#include <iostream>
#include <map>
#include <string>
#include <winsock2.h>
using namespace std;

const int PORT = 5000;
const int MAX_FRAME = 4096;

bool receiveAll(SOCKET sock, string &message) {
    char buffer[512];
    while (true) {
        int n = recv(sock, buffer, sizeof(buffer), 0);
        if (n == 0) return true;
        if (n == SOCKET_ERROR) return false;
        message.append(buffer, n);
        if (message.size() > MAX_FRAME) return false;
    }
}

string crcRemainder(string bits, const string &generator) {
    int n = static_cast<int>(generator.size());
    for (int i = 0; i <= static_cast<int>(bits.size()) - n; i++) {
        if (bits[i] == '1') {
            for (int j = 0; j < n; j++) {
                bits[i + j] = (bits[i + j] == generator[j]) ? '0' : '1';
            }
        }
    }
    return bits.substr(bits.size() - n + 1);
}

bool isBinary(const string &s) {
    return !s.empty() && s.find_first_not_of("01") == string::npos;
}

bool validGenerator(const string &g) {
    return g.size() >= 2 && g[0] == '1' && g.find('1', 1) != string::npos && isBinary(g);
}

int main() {
    WSADATA wsa;
    if (WSAStartup(MAKEWORD(2, 2), &wsa) != 0) {
        cerr << "Winsock initialization failed.\n";
        return 1;
    }

    SOCKET serverSocket = socket(AF_INET, SOCK_STREAM, IPPROTO_TCP);
    if (serverSocket == INVALID_SOCKET) {
        WSACleanup();
        return 1;
    }

    sockaddr_in server{};
    server.sin_family = AF_INET;
    server.sin_port = htons(PORT);
    server.sin_addr.s_addr = htonl(INADDR_ANY);

    if (bind(serverSocket, reinterpret_cast<sockaddr *>(&server), sizeof(server)) == SOCKET_ERROR ||
        listen(serverSocket, 5) == SOCKET_ERROR) {
        cerr << "Bind/Listen failed. Error: " << WSAGetLastError() << '\n';
        closesocket(serverSocket);
        WSACleanup();
        return 1;
    }

    cout << "CRC receiver listening on TCP port " << PORT << ".\nWaiting for sender...\n";
    SOCKET client = accept(serverSocket, nullptr, nullptr);
    if (client == INVALID_SOCKET) {
        closesocket(serverSocket);
        WSACleanup();
        return 1;
    }

    string message;
    bool received = receiveAll(client, message);
    shutdown(client, SD_SEND);
    closesocket(client);
    closesocket(serverSocket);
    WSACleanup();

    if (!received) {
        cerr << "Receive failed.\n";
        return 1;
    }

    size_t p1 = message.find('|');
    size_t p2 = (p1 == string::npos) ? string::npos : message.find('|', p1 + 1);
    if (p1 == string::npos || p2 == string::npos || message.find('|', p2 + 1) != string::npos) {
        cerr << "Invalid frame format.\n";
        return 1;
    }

    string data = message.substr(0, p1);
    string generator = message.substr(p1 + 1, p2 - p1 - 1);
    string codeword = message.substr(p2 + 1);

    cout << "\n----- RECEIVER -----\n";
    cout << "Original data: " << data << '\n';
    cout << "Generator:     " << generator << '\n';
    cout << "Received codeword: " << codeword << '\n';

    if (!isBinary(data) || !validGenerator(generator) || !isBinary(codeword) ||
        codeword.size() != data.size() + generator.size() - 1) {
        cout << "Invalid frame or binary input.\n";
        return 1;
    }

    string remainder = crcRemainder(codeword, generator);
    cout << "CRC remainder: " << remainder << '\n';

    if (remainder.find('1') == string::npos) {
        cout << "Result: CRC check passed. No error detected.\n";
        cout << "Recovered data: " << codeword.substr(0, data.size()) << '\n';
    } else {
        cout << "Result: CRC check failed. Error detected.\n";
        // Attempt single-bit error correction via syndrome table
        map<string, int> synPos;
        map<string, int> synCount;
        for (size_t i = 0; i < codeword.size(); i++) {
            string err(codeword.size(), '0');
            err[i] = '1';
            string syn = crcRemainder(err, generator);
            synPos[syn] = static_cast<int>(i);
            synCount[syn]++;
        }
        if (synPos.count(remainder) && synCount[remainder] == 1) {
            int pos = synPos[remainder];
            codeword[pos] = (codeword[pos] == '0') ? '1' : '0';
            cout << "Single-bit error corrected at 1-based position " << (pos + 1) << ".\n";
            cout << "Corrected codeword: " << codeword << '\n';
            cout << "Recovered data: " << codeword.substr(0, data.size()) << '\n';
        } else {
            cout << "Multi-bit or ambiguous syndrome error; cannot uniquely correct single bit.\n";
        }
    }
    return 0;
}
