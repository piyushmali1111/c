#include <iostream>
#include <vector>

using namespace std;

int main() {
    int n;
    cout << "Enter number of routers: ";
    if (!(cin >> n) || n <= 0) {
        return 0;
    }

    int cost[20][20];
    for (int i = 0; i < n; i++) {
        for (int j = 0; j < n; j++) {
            if (i == j) {
                cost[i][j] = 0;
            } else {
                cost[i][j] = 999999;
            }
        }
    }

    int mode;
    cout << "\nSelect Cost Input Mode:\n";
    cout << "1. Calculate Cost from Bandwidth (bps) [OSPF Cost = 10^8 / Bandwidth]\n";
    cout << "2. Enter Link Cost directly\n";
    cout << "Enter choice (1 or 2): ";
    cin >> mode;

    int links;
    cout << "Enter number of bidirectional links: ";
    cin >> links;

    for (int k = 0; k < links; k++) {
        int u, v;
        if (mode == 1) {
            long long bw;
            cout << "Enter Link " << k + 1 << " (u v bandwidth_bps): ";
            cin >> u >> v >> bw;
            if (u >= 0 && u < n && v >= 0 && v < n && bw > 0) {
                int c = 100000000LL / bw;
                if (c < 1) {
                    c = 1;
                }
                cost[u][v] = c;
                cost[v][u] = c;
            }
        } else {
            int c;
            cout << "Enter Link " << k + 1 << " (u v cost): ";
            cin >> u >> v >> c;
            if (u >= 0 && u < n && v >= 0 && v < n && c >= 0) {
                cost[u][v] = c;
                cost[v][u] = c;
            }
        }
    }

    int src;
    cout << "\nEnter Source Router (0 to " << n - 1 << "): ";
    cin >> src;

    int dist[20];
    bool visited[20];
    int parent[20];

    for (int i = 0; i < n; i++) {
        dist[i] = cost[src][i];
        visited[i] = false;
        if (cost[src][i] != 999999 && i != src) {
            parent[i] = src;
        } else {
            parent[i] = -1;
        }
    }

    dist[src] = 0;
    visited[src] = true;
    parent[src] = -1;

    for (int count = 0; count < n - 1; count++) {
        int minDist = 999999;
        int u = -1;

        for (int i = 0; i < n; i++) {
            if (!visited[i] && dist[i] < minDist) {
                minDist = dist[i];
                u = i;
            }
        }

        if (u == -1) {
            break;
        }
        visited[u] = true;

        for (int v = 0; v < n; v++) {
            if (!visited[v] && cost[u][v] != 999999) {
                if (dist[u] + cost[u][v] < dist[v]) {
                    dist[v] = dist[u] + cost[u][v];
                    parent[v] = u;
                }
            }
        }
    }

    cout << "\n------------------------------------------------------------\n";
    cout << "OSPF ROUTING TABLE (Source Router: R" << src << ")\n";
    cout << "Cost Metric: Sum of Link Costs (Cost = 10^8 / Bandwidth)\n";
    cout << "------------------------------------------------------------\n";
    cout << "Destination\tTotal Cost\tShortest Path\n";
    cout << "------------------------------------------------------------\n";

    for (int i = 0; i < n; i++) {
        cout << "R" << i << "\t\t";
        if (dist[i] == 999999) {
            cout << "INF\t\tUnreachable\n";
        } else {
            cout << dist[i] << "\t\t";
            vector<int> path;
            int curr = i;
            while (curr != -1) {
                path.push_back(curr);
                curr = parent[curr];
            }
            for (int j = (int)path.size() - 1; j >= 0; j--) {
                cout << "R" << path[j];
                if (j > 0) {
                    cout << " -> ";
                }
            }
            cout << "\n";
        }
    }
    cout << "------------------------------------------------------------\n";

    return 0;
}
