#include <iostream>
#include <winsock2.h>
#include <string>
#include <thread>
#include <chrono>

#pragma comment(lib, "ws2_32.lib")

using namespace std;

#define PORT 8080
#define BUFFER_SIZE 1024
#define TIMEOUT 3

int main()
{
    WSADATA wsaData;

    if (WSAStartup(MAKEWORD(2, 2), &wsaData) != 0)
    {
        cout << "WSAStartup failed!" << endl;
        return 1;
    }

    SOCKET clientSocket = socket(AF_INET, SOCK_STREAM, 0);

    if (clientSocket == INVALID_SOCKET)
    {
        cout << "Socket creation failed!" << endl;
        WSACleanup();
        return 1;
    }

    sockaddr_in serverAddress{};
    serverAddress.sin_family = AF_INET;
    serverAddress.sin_port = htons(PORT);
    serverAddress.sin_addr.s_addr = inet_addr("127.0.0.1");

    cout << "Connecting to Receiver..." << endl;

    if (connect(clientSocket,
                (sockaddr *)&serverAddress,
                sizeof(serverAddress)) == SOCKET_ERROR)
    {
        cout << "Connection failed!" << endl;
        closesocket(clientSocket);
        WSACleanup();
        return 1;
    }

    cout << "Connected to Receiver." << endl;

    int n;

    cout << "Enter number of frames: ";
    cin >> n;

    cin.ignore();

    int sequenceNumber = 0;

    for (int i = 0; i < n; i++)
    {
        string data;

        cout << "\nEnter data for Frame " << i + 1 << ": ";
        getline(cin, data);

        bool acknowledged = false;

        while (!acknowledged)
        {
            string frame =
                "FRAME|" +
                to_string(sequenceNumber) +
                "|" +
                data;

            cout << "\nSending Frame: "
                 << i + 1
                 << "  Sequence Number: "
                 << sequenceNumber
                 << endl;

            send(clientSocket,
                 frame.c_str(),
                 frame.length(),
                 0);

            auto start = chrono::steady_clock::now();

            char buffer[BUFFER_SIZE] = {0};

            while (true)
            {
                fd_set readSet;
                FD_ZERO(&readSet);
                FD_SET(clientSocket, &readSet);

                timeval timeout;
                timeout.tv_sec = TIMEOUT;
                timeout.tv_usec = 0;

                int result = select(
                    0,
                    &readSet,
                    NULL,
                    NULL,
                    &timeout);

                if (result > 0)
                {
                    int bytesReceived =
                        recv(clientSocket,
                             buffer,
                             BUFFER_SIZE - 1,
                             0);

                    if (bytesReceived > 0)
                    {
                        buffer[bytesReceived] = '\0';

                        string ack(buffer);

                        cout << "Received: "
                             << ack
                             << endl;

                        string expectedACK =
                            "ACK|" +
                            to_string(sequenceNumber);

                        if (ack == expectedACK)
                        {
                            acknowledged = true;

                            sequenceNumber =
                                1 - sequenceNumber;
                        }

                        break;
                    }
                }
                else if (result == 0)
                {
                    cout << "Timeout!" << endl;
                    cout << "Retransmitting Frame..." << endl;
                    break;
                }
            }
        }
    }

    string endMessage = "END";

    send(clientSocket,
         endMessage.c_str(),
         endMessage.length(),
         0);

    cout << "\nAll frames transmitted successfully." << endl;

    closesocket(clientSocket);
    WSACleanup();

    return 0;
}