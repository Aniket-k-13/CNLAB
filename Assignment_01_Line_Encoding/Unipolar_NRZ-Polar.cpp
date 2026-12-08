#include <iostream>
using namespace std;

int main()
{
    string data;
    int ch;
    cout << "Enter Binary Data: ";
    cin >> data;
    cout << "\n1. Unipolar NRZ";
    cout << "\n2. Polar NRZ-L";
    cout << "\n3. Polar NRZ-I";
    cout << "\n\nEnter Choice: ";
    cin >> ch;
    cout << "\nEntered Data: ";
    
    for (int i = 0; i < data.length(); i++)
        cout << data[i] << " ";
    cout << "\n\n";
    switch (ch)
    {
    case 1:
        cout << "Unipolar NRZ\n\n";
        cout << "+V ";
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '1')
                cout << "___ ";
            else
                cout << " ";
        }
        cout << "\n";
        cout << " ";
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '1')
                cout << "| ";
            else
                cout << " ";
        }
        cout << "\n";
        cout << "0V ";
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '1')
                cout << "|___";
            else
                cout << "____";
        }
        break;
    case 2:
        cout << "Polar NRZ-L\n\n";
        cout << "+V ";
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '1')
                cout << "____";
            else
                cout << " ";
        }
        cout << "\n";
        cout << "0 ";
        for (int i = 0; i < data.length(); i++)
            cout << "| ";
        cout << "\n";
        cout << "-V ";
        for (int i = 0; i < data.length(); i++)
        {
            if (data[i] == '0')
                cout << "____";
            else
                cout << " ";
        }
        break;
    case 3:
    {
        cout << "Polar NRZ-I\n\n";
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
        cout << "\n";
        cout << "0 ";
        for (int i = 0; i < data.length(); i++)
            cout << "| ";
        cout << "\n";
        level = 1;
        cout << "-V ";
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
    default:
        cout << "Invalid Choice";
    }
    return 0;
}