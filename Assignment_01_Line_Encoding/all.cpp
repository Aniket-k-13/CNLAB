#include <iostream>
#include <vector>
using namespace std;

const int ROWS = 5;

void drawWave(vector<int> level)
{
    int n = level.size();

    for (int r = 0; r < ROWS; r++)
    {
        switch (r)
        {
        case 0:
            cout << " + ";
            break;
        case 1:
            cout << "   ";
            break;
        case 2:
            cout << " 0 ";
            break;
        case 3:
            cout << "   ";
            break;
        case 4:
            cout << " - ";
            break;
        }

        for (int i = 0; i < n; i++)
        {
            int row;

            if (level[i] == 1)
                row = 0;
            else if (level[i] == 0)
                row = 2;
            else
                row = 4;

            if (r == row)
                cout << "_____";
            else
                cout << "     ";
        }

        cout << endl;

        if (r == 1 || r == 3)
        {
            if (r == 1)
                cout << "   ";
            else
                cout << "   ";

            for (int i = 0; i < n - 1; i++)
            {
                if (level[i] != level[i + 1])
                    cout << "    |";
                else
                    cout << "     ";
            }
            cout << endl;
        }
    }

    cout << "-----------------------------------------------> Time\n";

    cout << "    ";
    for (int i = 0; i < n; i++)
        cout << "  " << i + 1 << "  ";
    cout << endl
         << endl;
}

void unipolar(string bits)
{
    vector<int> level;

    for (char b : bits)
    {
        if (b == '1')
            level.push_back(1);
        else
            level.push_back(0);
    }

    cout << "\nUNIPOLAR NRZ\n\n";
    drawWave(level);
}

void polar_NRZL(string bits)
{
    vector<int> level;

    for (char b : bits)
    {
        if (b == '1')
            level.push_back(1);
        else
            level.push_back(-1);
    }

    cout << "\nPOLAR NRZ-L\n\n";
    drawWave(level);
}

void polar_NRZI(string bits)
{
    vector<int> level;

    int current = -1;

    for (char b : bits)
    {
        if (b == '1')
            current = -current;

        level.push_back(current);
    }

    cout << "\nPOLAR NRZ-I\n\n";
    drawWave(level);
}

void bipolar_AMI(string bits)
{
    vector<int> level;

    int mark = 1;

    for (char b : bits)
    {
        if (b == '1')
        {
            level.push_back(mark);
            mark = -mark;
        }
        else
            level.push_back(0);
    }

    cout << "\nBIPOLAR AMI\n\n";
    drawWave(level);
}

void manchester(string bits)
{
    vector<int> level;

    for (char b : bits)
    {
        if (b == '1')
        {
            level.push_back(-1);
            level.push_back(1);
        }
        else
        {
            level.push_back(1);
            level.push_back(-1);
        }
    }

    cout << "\nMANCHESTER ENCODING\n\n";
    drawWave(level);
}

void differential_Manchester(string bits)
{
    vector<int> level;

    int current = 1;

    for (char b : bits)
    {
        if (b == '0')
            current = -current;

        level.push_back(current);

        current = -current;

        level.push_back(current);
    }

    cout << "\nDIFFERENTIAL MANCHESTER\n\n";
    drawWave(level);
}

int main()
{
    string bits;
    int choice;

    cout << "Enter Binary Data : ";
    cin >> bits;

    do
    {
        cout << "\n=================================\n";
        cout << "      LINE ENCODING MENU\n";
        cout << "=================================\n";
        cout << "1. Unipolar NRZ\n";
        cout << "2. Polar NRZ-L\n";
        cout << "3. Polar NRZ-I\n";
        cout << "4. Bipolar AMI\n";
        cout << "5. Manchester\n";
        cout << "6. Differential Manchester\n";
        cout << "7. Exit\n";

        cout << "\nEnter Choice : ";
        cin >> choice;

        switch (choice)
        {
        case 1:
            unipolar(bits);
            break;

        case 2:
            polar_NRZL(bits);
            break;

        case 3:
            polar_NRZI(bits);
            break;

        case 4:
            bipolar_AMI(bits);
            break;

        case 5:
            manchester(bits);
            break;

        case 6:
            differential_Manchester(bits);
            break;

        case 7:
            cout << "\nProgram Ended.\n";
            break;

        default:
            cout << "\nInvalid Choice!\n";
        }

    } while (choice != 7);

    return 0;
}