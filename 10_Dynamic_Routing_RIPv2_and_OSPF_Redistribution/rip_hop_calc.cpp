#include <iostream>

using namespace std;

int main() {
    const int MAX_NODES = 20;
    const int INF = 16;

    int n;
    cout << "Enter number of router nodes (1-20): ";
    if (!(cin >> n) || n <= 0 || n > MAX_NODES) {
        return 0;
    }

    int adj[MAX_NODES][MAX_NODES];
    for (int i = 0; i < n; i++) {
        for (int j = 0; j < n; j++) {
            adj[i][j] = 0;
        }
    }

    int connections;
    cout << "Enter number of adjacency connections (links): ";
    if (!(cin >> connections) || connections < 0) {
        return 0;
    }

    for (int k = 0; k < connections; k++) {
        int u, v;
        cout << "Enter connection " << k + 1 << " (u v): ";
        if (!(cin >> u >> v)) {
            return 0;
        }
        if (u >= 0 && u < n && v >= 0 && v < n && u != v) {
            adj[u][v] = 1;
            adj[v][u] = 1;
        }
    }

    int src;
    cout << "\nEnter Source Router (0 to " << n - 1 << "): ";
    if (!(cin >> src) || src < 0 || src >= n) {
        return 0;
    }

    int dist[MAX_NODES];
    int next_hop[MAX_NODES];
    for (int i = 0; i < n; i++) {
        dist[i] = INF;
        next_hop[i] = -1;
    }

    dist[src] = 0;
    next_hop[src] = src;

    for (int step = 0; step < n - 1; step++) {
        for (int u = 0; u < n; u++) {
            if (dist[u] >= INF) {
                continue;
            }
            for (int v = 0; v < n; v++) {
                if (adj[u][v] == 1 && dist[u] + 1 < dist[v]) {
                    int candidate = dist[u] + 1;
                    if (candidate > 15) {
                        dist[v] = INF;
                        next_hop[v] = -1;
                    } else {
                        dist[v] = candidate;
                        next_hop[v] = (u == src) ? v : next_hop[u];
                    }
                }
            }
        }
    }

    cout << "\n------------------------------------------------------------\n";
    cout << "RIP ROUTING TABLE (Source Router: R" << src << ")\n";
    cout << "Metric: HOP COUNT ONLY (Max: 15 hops, 16 = Infinity/Unreachable)\n";
    cout << "------------------------------------------------------------\n";
    cout << "Destination\tNext Hop\tMetric (Hops)\tStatus\n";
    cout << "------------------------------------------------------------\n";

    for (int i = 0; i < n; i++) {
        cout << "R" << i << "\t\t";
        if (i == src) {
            cout << "Direct\t\t0\t\tConnected\n";
        } else if (dist[i] >= INF || next_hop[i] == -1) {
            cout << "None\t\t16\t\tUnreachable\n";
        } else {
            cout << "R" << next_hop[i] << "\t\t" << dist[i] << "\t\tReachable\n";
        }
    }
    cout << "------------------------------------------------------------\n";

    return 0;
}
