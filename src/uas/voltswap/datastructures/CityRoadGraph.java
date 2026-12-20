package uas.voltswap.datastructures;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * P15 — Graf Berbobot Tak Berarah (Adjacency List menggunakan ArrayList yang diizinkan panduan).
 * Mendukung BFS, DFS, Dijkstra memakai MinHeapPriorityQueue buatan sendiri,
 * serta fitur pengayaan deteksi graf tak terhubung (simpul terisolasi).
 */
public class CityRoadGraph {
    public static class RoadEdge {
        public final int from;
        public final int to;
        public final int travelMinutes;
        public final String roadName;
        public boolean blocked;

        public RoadEdge(int from, int to, int travelMinutes, String roadName) {
            this.from = from;
            this.to = to;
            this.travelMinutes = travelMinutes;
            this.roadName = roadName;
            this.blocked = false;
        }
    }

    public static class RouteResult {
        public final boolean reachable;
        public final int totalMinutes;
        public final int[] pathVertices;

        public RouteResult(boolean reachable, int totalMinutes, int[] pathVertices) {
            this.reachable = reachable;
            this.totalMinutes = totalMinutes;
            this.pathVertices = pathVertices;
        }
    }

    private final int vertexCount;
    private final String[] vertexNames;
    private final int[] mapX;
    private final int[] mapY;
    private final boolean[] vertexBlocked;
    private final ArrayList<RoadEdge>[] adjacencyList;
    private final ArrayList<RoadEdge> uniqueEdges;

    @SuppressWarnings("unchecked")
    public CityRoadGraph(int vertexCount) {
        this.vertexCount = vertexCount;
        this.vertexNames = new String[vertexCount];
        this.mapX = new int[vertexCount];
        this.mapY = new int[vertexCount];
        this.vertexBlocked = new boolean[vertexCount];
        this.adjacencyList = new ArrayList[vertexCount];
        this.uniqueEdges = new ArrayList<>();
        for (int i = 0; i < vertexCount; i++) {
            adjacencyList[i] = new ArrayList<>();
            vertexNames[i] = "Koridor-" + i;
        }
    }

    public void setVertexInfo(int id, String name, int x, int y) {
        validateVertex(id);
        vertexNames[id] = name;
        mapX[id] = x;
        mapY[id] = y;
    }

    /** Menambahkan jalan dua arah berbobot waktu tempuh (menit). */
    public void addEdge(int u, int v, int travelMinutes, String roadName) {
        validateVertex(u);
        validateVertex(v);
        if (travelMinutes < 0) {
            throw new IllegalArgumentException("Bobot jalan tidak boleh negatif");
        }
        RoadEdge uv = new RoadEdge(u, v, travelMinutes, roadName);
        RoadEdge vu = new RoadEdge(v, u, travelMinutes, roadName);
        adjacencyList[u].add(uv);
        adjacencyList[v].add(vu);
        uniqueEdges.add(uv);
    }

    /** Menutup atau membuka satu ruas jalan pada kedua arahnya. */
    public boolean setEdgeBlocked(int u, int v, boolean blocked) {
        if (!isValidVertex(u) || !isValidVertex(v)) {
            return false;
        }
        boolean found = false;
        for (RoadEdge e : adjacencyList[u]) {
            if (e.to == v) {
                e.blocked = blocked;
                found = true;
            }
        }
        for (RoadEdge e : adjacencyList[v]) {
            if (e.to == u) {
                e.blocked = blocked;
            }
        }
        for (RoadEdge e : uniqueEdges) {
            if ((e.from == u && e.to == v) || (e.from == v && e.to == u)) {
                e.blocked = blocked;
            }
        }
        return found;
    }

    public boolean isEdgeBlocked(int u, int v) {
        if (!isValidVertex(u) || !isValidVertex(v)) {
            return true;
        }
        for (RoadEdge e : adjacencyList[u]) {
            if (e.to == v) {
                return e.blocked;
            }
        }
        return true;
    }

    public void setVertexBlocked(int v, boolean blocked) {
        if (isValidVertex(v)) {
            vertexBlocked[v] = blocked;
        }
    }

    public boolean isVertexBlocked(int v) {
        return !isValidVertex(v) || vertexBlocked[v];
    }

    /** Breadth-First Search (BFS) hanya melewati koridor dan jalan aktif — O(V + E). */
    public int[] bfsOrder(int startVertex) {
        if (!isValidVertex(startVertex) || vertexBlocked[startVertex]) {
            return new int[0];
        }
        boolean[] visited = new boolean[vertexCount];
        int[] queueArr = new int[vertexCount];
        int qFront = 0;
        int qRear = 0;
        int[] order = new int[vertexCount];
        int count = 0;

        visited[startVertex] = true;
        queueArr[qRear++] = startVertex;

        while (qFront < qRear) {
            int curr = queueArr[qFront++];
            order[count++] = curr;
            for (RoadEdge edge : adjacencyList[curr]) {
                if (!edge.blocked && !vertexBlocked[edge.to] && !visited[edge.to]) {
                    visited[edge.to] = true;
                    queueArr[qRear++] = edge.to;
                }
            }
        }
        return Arrays.copyOf(order, count);
    }

    /** Depth-First Search (DFS) rekursif hanya melewati koridor dan jalan aktif — O(V + E). */
    public int[] dfsOrder(int startVertex) {
        if (!isValidVertex(startVertex) || vertexBlocked[startVertex]) {
            return new int[0];
        }
        boolean[] visited = new boolean[vertexCount];
        int[] order = new int[vertexCount];
        int[] countHolder = new int[]{0};
        dfsRec(startVertex, visited, order, countHolder);
        return Arrays.copyOf(order, countHolder[0]);
    }

    private void dfsRec(int curr, boolean[] visited, int[] order, int[] countHolder) {
        visited[curr] = true;
        order[countHolder[0]++] = curr;
        for (RoadEdge edge : adjacencyList[curr]) {
            if (!edge.blocked && !vertexBlocked[edge.to] && !visited[edge.to]) {
                dfsRec(edge.to, visited, order, countHolder);
            }
        }
    }

    /**
     * Algoritma Dijkstra menggunakan MinHeapPriorityQueue buatan sendiri — O((V + E) log V).
     * Menghindari jalan maupun koridor yang sedang ditutup/terganggu.
     */
    public RouteResult dijkstra(int startVertex, int targetVertex) {
        if (!isValidVertex(startVertex) || !isValidVertex(targetVertex)) {
            return new RouteResult(false, -1, new int[0]);
        }
        if (vertexBlocked[startVertex] || vertexBlocked[targetVertex]) {
            return new RouteResult(false, -1, new int[0]);
        }
        if (startVertex == targetVertex) {
            return new RouteResult(true, 0, new int[]{startVertex});
        }

        int[] dist = new int[vertexCount];
        int[] prev = new int[vertexCount];
        boolean[] settled = new boolean[vertexCount];
        Arrays.fill(dist, Integer.MAX_VALUE);
        Arrays.fill(prev, -1);

        MinHeapPriorityQueue pq = new MinHeapPriorityQueue(vertexCount * 2);
        dist[startVertex] = 0;
        pq.insert(startVertex, 0);

        while (!pq.isEmpty()) {
            MinHeapPriorityQueue.HeapEntry current = pq.extractMin();
            int u = current.vertexId;
            if (settled[u]) {
                continue;
            }
            settled[u] = true;
            if (u == targetVertex) {
                break;
            }
            for (RoadEdge edge : adjacencyList[u]) {
                if (edge.blocked || vertexBlocked[edge.to]) {
                    continue;
                }
                int v = edge.to;
                int newDist = dist[u] + edge.travelMinutes;
                if (newDist < dist[v]) {
                    dist[v] = newDist;
                    prev[v] = u;
                    pq.insert(v, newDist);
                }
            }
        }

        if (dist[targetVertex] == Integer.MAX_VALUE) {
            return new RouteResult(false, -1, new int[0]);
        }

        // Rekonstruksi jalur mundur dari target ke asal
        int[] reversed = new int[vertexCount];
        int len = 0;
        for (int curr = targetVertex; curr != -1; curr = prev[curr]) {
            reversed[len++] = curr;
        }
        int[] path = new int[len];
        for (int i = 0; i < len; i++) {
            path[i] = reversed[len - 1 - i];
        }
        return new RouteResult(true, dist[targetVertex], path);
    }

    /**
     * Fitur pengayaan: mendeteksi simpul koridor yang terputus/tak terjangkau dari Charging Hub.
     */
    public int[] findUnreachableVertices(int hubVertex) {
        boolean[] reachable = new boolean[vertexCount];
        int[] bfs = bfsOrder(hubVertex);
        for (int v : bfs) {
            reachable[v] = true;
        }
        int[] isolated = new int[vertexCount];
        int count = 0;
        for (int i = 0; i < vertexCount; i++) {
            if (!reachable[i]) {
                isolated[count++] = i;
            }
        }
        return Arrays.copyOf(isolated, count);
    }

    public String formatPath(RouteResult result) {
        if (!result.reachable || result.pathVertices.length == 0) {
            return "(TIDAK ADA RUTE TERJANGKAU)";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < result.pathVertices.length; i++) {
            if (i > 0) {
                sb.append(" -> ");
            }
            int v = result.pathVertices[i];
            sb.append("[").append(v).append("] ").append(vertexNames[v]);
        }
        return sb.toString();
    }

    public int getVertexCount() {
        return vertexCount;
    }

    public int getEdgeCount() {
        return uniqueEdges.size();
    }

    public String getVertexName(int id) {
        return isValidVertex(id) ? vertexNames[id] : "?";
    }

    public int getMapX(int id) {
        return isValidVertex(id) ? mapX[id] : 0;
    }

    public int getMapY(int id) {
        return isValidVertex(id) ? mapY[id] : 0;
    }

    public RoadEdge[] getAllEdges() {
        return uniqueEdges.toArray(new RoadEdge[0]);
    }

    private boolean isValidVertex(int id) {
        return id >= 0 && id < vertexCount;
    }

    private void validateVertex(int id) {
        if (!isValidVertex(id)) {
            throw new IllegalArgumentException("ID simpul di luar rentang: " + id);
        }
    }
}
