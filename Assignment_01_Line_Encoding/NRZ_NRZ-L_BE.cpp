#include <iostream>
using namespace std;

int main()
{
    string data;
    int ch;

    cout << "Enter Binary Data: ";
    cin >> data;
    cout << "\n1. NRZ-L";
    cout << "\n2. NRZ-I";
    cout << "\n3. Bipolar AMI";
    cout << "\nEnter Choice: ";
    cin >> ch;
    cout << "\nEntered Data: ";
    for (int i = 0; i < data.length(); i++)
        cout << data[i] << " ";
    cout << "\n\n";

    switch (ch)
    {
    case 1:
        cout << "NRZ-L\n\n";
        cout << "+V ";
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '1')
                cout << "____";
            else
                cout << " ";
        }
        cout << "\n0 ";
        for (int i = 0; i < data.length(); i++)
            cout << "| ";
        cout << "\n-V ";
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '0')
                cout << "____";
            else
                cout << " ";
        }
        break;
    case 2:
    {
        cout << "NRZ-I\n\n";
        int level = 1;
        cout << "+V ";
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '1')
                level = -level;
            if (level == 1)
                cout << "____";
            else
                cout << " ";
        }
        cout << "\n0 ";
        for (int i = 0; i < data.length(); i++)
            cout << "| ";
        cout << "\n-V ";
        level = 1;
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '1')
                level = -level;
            if (level == -1)
                cout << "____";
            else
                cout << " ";
        }
        break;
    }
    case 3:
    {
        cout << "Bipolar AMI\n\n";
        int level = 1;
        cout << "+V ";
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '1' && level == 1)
                cout << "____";
            else
                cout << " ";
            if (data[i] == '1')
                level = -level;
        }
        cout << "\n0V ";
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '0')
                cout << "____";
            else
                cout << " ";
        }
        cout << "\n-V ";
        level = 1;
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '1' && level == -1)
                cout << "____";
            else
                cout << " ";
            if (data[i] == '1')
                level = -level;
        }
        break;
    }
    default:
        cout << "Invalid Choice";
    }
    cout << endl;
    return 0;
}