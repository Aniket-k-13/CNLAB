#include <iostream>
#include <winsock2.h>
#include <string>

#pragma comment(lib, "ws2_32.lib")

using namespace std;

#define PORT 8080
#define BUFFER_SIZE 1024

int main()
{
    WSADATA wsaData;

    if (WSAStartup(MAKEWORD(2, 2), &wsaData) != 0)
    {
        cout << "WSAStartup failed!" << endl;
        return 1;
    }

    SOCKET serverSocket =
        socket(AF_INET, SOCK_STREAM, 0);

    if (serverSocket == INVALID_SOCKET)
    {
        cout << "Socket creation failed!" << endl;
        WSACleanup();
        return 1;
    }

    sockaddr_in serverAddress{};

    serverAddress.sin_family = AF_INET;
    serverAddress.sin_port = htons(PORT);
    serverAddress.sin_addr.s_addr = INADDR_ANY;

    if (bind(serverSocket,
             (sockaddr *)&serverAddress,
             sizeof(serverAddress)) == SOCKET_ERROR)
    {
        cout << "Bind failed!" << endl;
        closesocket(serverSocket);
        WSACleanup();
        return 1;
    }

    listen(serverSocket, 1);

    cout << "Receiver waiting for Sender..." << endl;

    SOCKET clientSocket =
        accept(serverSocket, NULL, NULL);

    if (clientSocket == INVALID_SOCKET)
    {
        cout << "Accept failed!" << endl;
        closesocket(serverSocket);
        WSACleanup();
        return 1;
    }

    cout << "Sender connected." << endl;

    int expectedSequence = 0;

    while (true)
    {
        char buffer[BUFFER_SIZE] = {0};

        int bytesReceived =
            recv(clientSocket,
                 buffer,
                 BUFFER_SIZE - 1,
                 0);

        if (bytesReceived <= 0)
            break;

        buffer[bytesReceived] = '\0';

        string message(buffer);

        if (message == "END")
            break;

        size_t first = message.find('|');
        size_t second = message.find('|', first + 1);

        string type =
            message.substr(0, first);

        int sequence =
            stoi(message.substr(
                first + 1,
                second - first - 1));

        string data =
            message.substr(second + 1);

        cout << "\nReceived Frame"
             << endl;

        cout << "Sequence Number: "
             << sequence
             << endl;

        cout << "Data: "
             << data
             << endl;

        if (sequence == expectedSequence)
        {
            cout << "Frame accepted." << endl;

            string ack =
                "ACK|" +
                to_string(sequence);

            send(clientSocket,
                 ack.c_str(),
                 ack.length(),
                 0);

            expectedSequence =
                1 - expectedSequence;
        }
        else
        {
            cout << "Duplicate Frame!" << endl;

            int previousSequence =
                1 - expectedSequence;

            string ack =
                "ACK|" +
                to_string(previousSequence);

            send(clientSocket,
                 ack.c_str(),
                 ack.length(),
                 0);
        }
    }

    cout << "\nTransmission completed." << endl;

    closesocket(clientSocket);
    closesocket(serverSocket);

    WSACleanup();

    return 0;
}