package uas.voltswap.datastructures;

import uas.voltswap.datastructures.BatteryBST.BatteryNode;

/**
 * P09 — Kumpulan method rekursif dengan base case yang jelas:
 * 1. Flood Fill pada peta grid kota 8x8 untuk menghitung luas zona defisit/gangguan listrik.
 * 2. Agregasi total energi efektif (kWh) dari subtree BatteryBST.
 * 3. Perhitungan jumlah unit baterai kritis (SoH di bawah ambang) dari subtree BatteryBST.
 */
public final class RecursionAnalytics {

    private RecursionAnalytics() {
    }

    /**
     * Rekursi 1 (Flood Fill 4 arah): menghitung jumlah sel gangguan yang terhubung dari (r, c).
     * Base case: koordinat keluar batas grid, sel sudah dikunjungi, atau sel bernilai 0 (normal).
     */
    public static int floodFillOutageZone(int[][] grid, boolean[][] visited, int r, int c) {
        if (grid == null || visited == null || grid.length == 0 || grid[0].length == 0) {
            return 0;
        }
        if (r < 0 || r >= grid.length || c < 0 || c >= grid[0].length) {
            return 0; // base case: di luar batas peta
        }
        if (visited[r][c] || grid[r][c] == 0) {
            return 0; // base case: sudah dikunjungi atau area normal
        }
        visited[r][c] = true;
        return 1
                + floodFillOutageZone(grid, visited, r - 1, c) // atas
                + floodFillOutageZone(grid, visited, r + 1, c) // bawah
                + floodFillOutageZone(grid, visited, r, c - 1) // kiri
                + floodFillOutageZone(grid, visited, r, c + 1); // kanan
    }

    /**
     * Variasi flood fill rekursif yang turut merekam daftar koordinat sel zona terdampak.
     */
    public static int collectOutageZoneCells(int[][] grid, boolean[][] visited, int r, int c,
                                             int[][] outCells, int[] countHolder) {
        if (grid == null || visited == null || grid.length == 0 || grid[0].length == 0) {
            return 0;
        }
        if (r < 0 || r >= grid.length || c < 0 || c >= grid[0].length) {
            return 0;
        }
        if (visited[r][c] || grid[r][c] == 0) {
            return 0;
        }
        visited[r][c] = true;
        if (outCells != null && countHolder != null && countHolder[0] < outCells.length) {
            outCells[countHolder[0]][0] = r;
            outCells[countHolder[0]][1] = c;
            countHolder[0]++;
        }
        return 1
                + collectOutageZoneCells(grid, visited, r - 1, c, outCells, countHolder)
                + collectOutageZoneCells(grid, visited, r + 1, c, outCells, countHolder)
                + collectOutageZoneCells(grid, visited, r, c - 1, outCells, countHolder)
                + collectOutageZoneCells(grid, visited, r, c + 1, outCells, countHolder);
    }

    /**
     * Rekursi 2: menjumlahkan kapasitas energi efektif (kWh) seluruh baterai dalam BST.
     * Base case: node == null mengembalikan 0.0.
     */
    public static double sumEffectiveEnergyRecursive(BatteryNode node) {
        if (node == null) {
            return 0.0; // base case
        }
        return node.data.effectiveEnergyKwh()
                + sumEffectiveEnergyRecursive(node.left)
                + sumEffectiveEnergyRecursive(node.right);
    }

    /**
     * Rekursi 3: menghitung banyaknya baterai dengan SoH di bawah ambang kritis dalam BST.
     * Base case: node == null mengembalikan 0.
     */
    public static int countCriticalSoHRecursive(BatteryNode node, int minSohThreshold) {
        if (node == null) {
            return 0; // base case
        }
        int selfCount = node.data.isCritical(minSohThreshold) ? 1 : 0;
        return selfCount
                + countCriticalSoHRecursive(node.left, minSohThreshold)
                + countCriticalSoHRecursive(node.right, minSohThreshold);
    }
}
