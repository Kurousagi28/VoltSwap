package uas.voltswap.io;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import uas.voltswap.datastructures.BatteryBST;
import uas.voltswap.datastructures.CityRoadGraph;
import uas.voltswap.datastructures.StationLinkedList;
import uas.voltswap.datastructures.TechnicianCircularList;
import uas.voltswap.model.BatteryPack;
import uas.voltswap.model.SwapStation;
import uas.voltswap.model.Technician;

/**
 * Pengelola pembacaan & penyimpanan ulang (CSV write-back — fitur pengayaan)
 * seluruh data awal VoltSwap menggunakan Java NIO UTF-8.
 */
public class CsvStorage {
    private final Path dataDir;

    public CsvStorage(Path dataDir) {
        this.dataDir = dataDir;
    }

    public Path getDataDir() {
        return dataDir;
    }

    public StationLinkedList loadStations() throws IOException {
        StationLinkedList list = new StationLinkedList();
        Path file = dataDir.resolve("stations.csv");
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            boolean headerSkipped = false;
            while ((line = reader.readLine()) != null) {
                line = cleanLine(line);
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (!headerSkipped && line.toLowerCase().startsWith("stationid,")) {
                    headerSkipped = true;
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 8) {
                    continue;
                }
                SwapStation st = new SwapStation(
                        parts[0].trim(),
                        parts[1].trim(),
                        Integer.parseInt(parts[2].trim()),
                        Integer.parseInt(parts[3].trim()),
                        Integer.parseInt(parts[4].trim()),
                        Integer.parseInt(parts[5].trim()),
                        Integer.parseInt(parts[6].trim()),
                        Boolean.parseBoolean(parts[7].trim()));
                list.insertLast(st);
            }
        }
        return list;
    }

    public BatteryBST loadBatteries() throws IOException {
        BatteryBST bst = new BatteryBST();
        Path file = dataDir.resolve("batteries.csv");
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            boolean headerSkipped = false;
            while ((line = reader.readLine()) != null) {
                line = cleanLine(line);
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (!headerSkipped && line.toLowerCase().startsWith("batteryid,")) {
                    headerSkipped = true;
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 6) {
                    continue;
                }
                BatteryPack bp = new BatteryPack(
                        Integer.parseInt(parts[0].trim()),
                        parts[1].trim(),
                        parts[2].trim(),
                        Integer.parseInt(parts[3].trim()),
                        Double.parseDouble(parts[4].trim()),
                        Integer.parseInt(parts[5].trim()));
                bst.insert(bp);
            }
        }
        return bst;
    }

    public TechnicianCircularList loadTechnicians() throws IOException {
        TechnicianCircularList cll = new TechnicianCircularList();
        Path file = dataDir.resolve("technicians.csv");
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            boolean headerSkipped = false;
            while ((line = reader.readLine()) != null) {
                line = cleanLine(line);
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (!headerSkipped && line.toLowerCase().startsWith("techid,")) {
                    headerSkipped = true;
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 5) {
                    continue;
                }
                Technician tech = new Technician(
                        parts[0].trim(),
                        parts[1].trim(),
                        parts[2].trim(),
                        Integer.parseInt(parts[3].trim()),
                        Integer.parseInt(parts[4].trim()));
                cll.insert(tech);
            }
        }
        return cll;
    }

    public CityRoadGraph loadGraph() throws IOException {
        Path file = dataDir.resolve("roads.csv");
        int maxNodeId = -1;
        // Pass 1: cari jumlah simpul
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = cleanLine(line);
                if (line.startsWith("NODE,")) {
                    String[] parts = line.split(",");
                    if (parts.length >= 5) {
                        int id = Integer.parseInt(parts[1].trim());
                        if (id > maxNodeId) {
                            maxNodeId = id;
                        }
                    }
                }
            }
        }
        if (maxNodeId < 0) {
            throw new IOException("File roads.csv tidak memiliki definisi NODE yang valid.");
        }

        CityRoadGraph graph = new CityRoadGraph(maxNodeId + 1);
        // Pass 2: isi data simpul dan sisi
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = cleanLine(line);
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(",");
                if ("NODE".equalsIgnoreCase(parts[0].trim()) && parts.length >= 5) {
                    graph.setVertexInfo(
                            Integer.parseInt(parts[1].trim()),
                            parts[2].trim(),
                            Integer.parseInt(parts[3].trim()),
                            Integer.parseInt(parts[4].trim()));
                } else if ("EDGE".equalsIgnoreCase(parts[0].trim()) && parts.length >= 5) {
                    graph.addEdge(
                            Integer.parseInt(parts[1].trim()),
                            Integer.parseInt(parts[2].trim()),
                            Integer.parseInt(parts[3].trim()),
                            parts[4].trim());
                }
            }
        }
        return graph;
    }

    public int[][] loadGrid() throws IOException {
        Path file = dataDir.resolve("city_grid.csv");
        int rows = 0;
        int cols = 0;
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = cleanLine(line);
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(",");
                if (cols == 0) {
                    cols = parts.length;
                }
                rows++;
            }
        }
        int[][] grid = new int[rows][cols];
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int r = 0;
            while ((line = reader.readLine()) != null) {
                line = cleanLine(line);
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split(",");
                for (int c = 0; c < Math.min(cols, parts.length); c++) {
                    grid[r][c] = Integer.parseInt(parts[c].trim()) == 0 ? 0 : 1;
                }
                r++;
            }
        }
        return grid;
    }

    /** Fitur pengayaan: menyimpan kembali data stasiun, baterai, teknisi, dan grid ke CSV. */
    public void saveAll(StationLinkedList stations, BatteryBST batteries,
                        TechnicianCircularList technicians, int[][] grid) throws IOException {
        Files.createDirectories(dataDir);
        saveStations(stations);
        saveBatteries(batteries);
        saveTechnicians(technicians);
        saveGrid(grid);
    }

    public void saveStations(StationLinkedList stations) throws IOException {
        Path file = dataDir.resolve("stations.csv");
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("stationId,name,corridorNodeId,chargedCount,slotCapacity,gridRow,gridCol,active");
            writer.newLine();
            for (SwapStation st : stations.toArray()) {
                writer.write(st.toCsvRow());
                writer.newLine();
            }
        }
    }

    public void saveBatteries(BatteryBST batteries) throws IOException {
        Path file = dataDir.resolve("batteries.csv");
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("batteryId,serialCode,stationId,sohPercent,capacityKwh,cycleCount");
            writer.newLine();
            for (BatteryPack bp : batteries.toInorderArray()) {
                writer.write(bp.toCsvRow());
                writer.newLine();
            }
        }
    }

    public void saveTechnicians(TechnicianCircularList technicians) throws IOException {
        Path file = dataDir.resolve("technicians.csv");
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write("techId,name,vehiclePlate,carryCapacity,totalAssignedTasks");
            writer.newLine();
            for (Technician tech : technicians.toArray()) {
                writer.write(tech.toCsvRow());
                writer.newLine();
            }
        }
    }

    public void saveGrid(int[][] grid) throws IOException {
        Path file = dataDir.resolve("city_grid.csv");
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            for (int[] row : grid) {
                StringBuilder sb = new StringBuilder();
                for (int c = 0; c < row.length; c++) {
                    if (c > 0) {
                        sb.append(",");
                    }
                    sb.append(row[c]);
                }
                writer.write(sb.toString());
                writer.newLine();
            }
        }
    }

    private String cleanLine(String line) {
        if (line == null) {
            return "";
        }
        if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
            line = line.substring(1);
        }
        return line.trim();
    }
}
