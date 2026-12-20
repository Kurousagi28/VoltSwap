package uas.voltswap.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Path;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import uas.voltswap.datastructures.CityRoadGraph;
import uas.voltswap.datastructures.CityRoadGraph.RoadEdge;
import uas.voltswap.datastructures.CityRoadGraph.RouteResult;
import uas.voltswap.model.ActionLog;
import uas.voltswap.model.BatteryPack;
import uas.voltswap.model.RestockRequest;
import uas.voltswap.model.SwapStation;
import uas.voltswap.model.Technician;
import uas.voltswap.service.VoltSwapService;
import uas.voltswap.service.VoltSwapService.DispatchSummary;
import uas.voltswap.service.VoltSwapService.FloodZoneReport;

/**
 * Dashboard Desktop Visual Java Swing (Fitur Pengayaan & Peluang Bonus +5).
 * Terhubung langsung ke VoltSwapService sehingga berbagi state dengan mode konsol.
 */
public class VoltSwapGuiApp extends JFrame {
    // Palet warna bersih bertema pusat kendali energi EV (kontras tinggi, mudah dibaca)
    private static final Color BG_APP = new Color(244, 246, 249);
    private static final Color BG_SURFACE = Color.WHITE;
    private static final Color BORDER_SUBTLE = new Color(218, 224, 232);
    private static final Color TEXT_PRIMARY = new Color(24, 34, 48);
    private static final Color TEXT_MUTED = new Color(92, 106, 124);
    private static final Color ACCENT_TEAL = new Color(15, 118, 110);
    private static final Color ACCENT_BLUE = new Color(29, 78, 216);
    private static final Color ACCENT_AMBER = new Color(217, 119, 6);
    private static final Color ACCENT_RED = new Color(185, 28, 28);
    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 18);
    private static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_KPI = new Font("Segoe UI", Font.BOLD, 20);
    private static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 12);

    private final VoltSwapService service;

    // Metric Card Labels
    private JLabel lblStationsValue;
    private JLabel lblQueueValue;
    private JLabel lblTechValue;
    private JLabel lblEnergyValue;
    private JLabel lblCriticalValue;
    private JLabel lblStatusBar;

    // Canvas Panels
    private GraphCanvasPanel graphCanvas;
    private GridCanvasPanel gridCanvas;

    // Table Models
    private DefaultTableModel stationTableModel;
    private DefaultTableModel queueTableModel;
    private DefaultTableModel techTableModel;
    private DefaultTableModel stackTableModel;
    private DefaultTableModel batteryTableModel;
    private JTextArea graphAnalysisArea;
    private JTable stationTable;
    private JTable batteryTable;

    public VoltSwapGuiApp(VoltSwapService service, boolean exitOnClose) {
        this.service = service;
        setTitle("VoltSwap Control Center — Banjarmasin-Banjarbaru SPBKLU (P09-P15)");
        setDefaultCloseOperation(exitOnClose ? JFrame.EXIT_ON_CLOSE : JFrame.DISPOSE_ON_CLOSE);
        setSize(1280, 820);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_APP);
        setLayout(new BorderLayout(0, 8));

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildMainSplitPane(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        refreshAll();
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // fallback ke default look and feel
        }
        SwingUtilities.invokeLater(() -> {
            try {
                VoltSwapService service = new VoltSwapService(Path.of("data"));
                VoltSwapGuiApp app = new VoltSwapGuiApp(service, true);
                app.setVisible(true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "Gagal memuat CSV dari folder 'data/':\n" + e.getMessage(),
                        "Kesalahan Inisialisasi", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private JPanel buildHeaderPanel() {
        JPanel container = new JPanel(new BorderLayout(10, 8));
        container.setBackground(BG_SURFACE);
        container.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SUBTLE),
                new EmptyBorder(12, 16, 12, 16)));

        // Baris atas: judul & tombol aksi utama
        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);

        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBox.setOpaque(false);
        JLabel title = new JLabel("VoltSwap — Pusat Operasi & Rebalancing SPBKLU");
        title.setFont(FONT_TITLE);
        title.setForeground(TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Koridor Banjarmasin–Banjarbaru | SDGs 7, 11 & 13 | 7 Struktur Data Buatan Sendiri (P09–P15)");
        subtitle.setFont(FONT_SUBTITLE);
        subtitle.setForeground(TEXT_MUTED);
        titleBox.add(title);
        titleBox.add(subtitle);
        topRow.add(titleBox, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        JButton btnScan = createButton("Scan Stasiun Kritis", ACCENT_AMBER, Color.WHITE);
        JButton btnDispatch = createButton("Proses Restock + Rute", ACCENT_TEAL, Color.WHITE);
        JButton btnUndo = createButton("Undo Aksi (Stack)", new Color(71, 85, 105), Color.WHITE);
        JButton btnSave = createButton("Simpan CSV", ACCENT_BLUE, Color.WHITE);
        JButton btnReset = createButton("Reset Awal", new Color(226, 232, 240), TEXT_PRIMARY);

        btnScan.addActionListener(e -> {
            service.scanAndEnqueueCriticalStations();
            refreshAll();
        });
        btnDispatch.addActionListener(e -> {
            DispatchSummary summary = service.dispatchNextRestock();
            refreshAll();
            if (!summary.success) {
                JOptionPane.showMessageDialog(this, summary.message, "Info Dispatch", JOptionPane.WARNING_MESSAGE);
            }
        });
        btnUndo.addActionListener(e -> {
            service.undoLastAction();
            refreshAll();
        });
        btnSave.addActionListener(e -> {
            try {
                String msg = service.saveToCsv();
                refreshAll();
                JOptionPane.showMessageDialog(this, msg, "CSV Disimpan", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Gagal menyimpan CSV: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        btnReset.addActionListener(e -> {
            try {
                service.reloadFromCsv();
                refreshAll();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Gagal memuat ulang CSV: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        actions.add(btnScan);
        actions.add(btnDispatch);
        actions.add(btnUndo);
        actions.add(btnSave);
        actions.add(btnReset);
        topRow.add(actions, BorderLayout.EAST);

        // Baris bawah: 5 kartu metrik KPI
        JPanel kpiRow = new JPanel(new GridLayout(1, 5, 10, 0));
        kpiRow.setOpaque(false);

        lblStationsValue = new JLabel("-");
        lblQueueValue = new JLabel("-");
        lblTechValue = new JLabel("-");
        lblEnergyValue = new JLabel("-");
        lblCriticalValue = new JLabel("-");

        kpiRow.add(createKpiCard("Stasiun Aktif (Linked List)", lblStationsValue, TEXT_PRIMARY));
        kpiRow.add(createKpiCard("Antrean Restock (Queue)", lblQueueValue, ACCENT_AMBER));
        kpiRow.add(createKpiCard("Giliran Teknisi (Circular LL)", lblTechValue, ACCENT_BLUE));
        kpiRow.add(createKpiCard("Energi Efektif (Rekursi BST)", lblEnergyValue, ACCENT_TEAL));
        kpiRow.add(createKpiCard("Baterai Kritis SoH < 75%", lblCriticalValue, ACCENT_RED));

        container.add(topRow, BorderLayout.NORTH);
        container.add(kpiRow, BorderLayout.CENTER);
        return container;
    }

    private JPanel createKpiCard(String caption, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 4));
        card.setBackground(BG_APP);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                new EmptyBorder(8, 12, 8, 12)));
        JLabel cap = new JLabel(caption);
        cap.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        cap.setForeground(TEXT_MUTED);
        valueLabel.setFont(FONT_KPI);
        valueLabel.setForeground(accent);
        card.add(cap, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JSplitPane buildMainSplitPane() {
        // Bagian atas: Kanvas Graf (kiri) & Kanvas Grid Flood Fill 8x8 (kanan)
        JPanel visualRow = new JPanel(new BorderLayout(10, 0));
        visualRow.setBackground(BG_APP);
        visualRow.setBorder(new EmptyBorder(0, 12, 0, 12));

        graphCanvas = new GraphCanvasPanel();
        JPanel graphWrapper = wrapCard(
                "Peta Rute Koridor — Graf Berbobot & Dijkstra (P15)  |  Klik titik tengah jalan untuk tutup/buka ruas",
                graphCanvas,
                buildGraphQuickToolbar());

        gridCanvas = new GridCanvasPanel();
        JPanel gridWrapper = wrapCard(
                "Grid 8×8 — Flood Fill (P09)",
                gridCanvas,
                buildGridQuickToolbar());
        gridWrapper.setPreferredSize(new Dimension(410, 360));

        visualRow.add(graphWrapper, BorderLayout.CENTER);
        visualRow.add(gridWrapper, BorderLayout.EAST);

        // Bagian bawah: Tab Operasional
        JPanel tabWrapper = new JPanel(new BorderLayout());
        tabWrapper.setBackground(BG_APP);
        tabWrapper.setBorder(new EmptyBorder(0, 12, 4, 12));
        tabWrapper.add(buildTabbedWorkspace(), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, visualRow, tabWrapper);
        split.setResizeWeight(0.56);
        split.setDividerSize(7);
        split.setBorder(null);
        return split;
    }

    private JPanel buildGraphQuickToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        bar.setOpaque(false);
        JButton btnPreviewBjb = createButton("Rute Hub → BJB [9]", ACCENT_TEAL, Color.WHITE);
        btnPreviewBjb.addActionListener(e -> {
            service.previewShortestRoute(9);
            refreshAll();
        });
        bar.add(btnPreviewBjb);
        return bar;
    }

    private JPanel buildGridQuickToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        bar.setOpaque(false);
        JButton btnDemoFlood = createButton("Demo (2,5)", ACCENT_AMBER, Color.WHITE);
        JButton btnClearOutage = createButton("Bersihkan", new Color(226, 232, 240), TEXT_PRIMARY);
        btnDemoFlood.addActionListener(e -> {
            service.triggerOutageFloodFill(2, 5);
            service.previewShortestRoute(9);
            refreshAll();
        });
        btnClearOutage.addActionListener(e -> {
            service.clearAllOutages();
            service.previewShortestRoute(9);
            refreshAll();
        });
        bar.add(btnDemoFlood);
        bar.add(btnClearOutage);
        return bar;
    }

    private JPanel wrapCard(String title, JComponent content, JPanel rightHeaderComponent) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(BG_SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                new EmptyBorder(8, 10, 8, 10)));

        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);
        JLabel lbl = new JLabel(title);
        lbl.setFont(FONT_LABEL);
        lbl.setForeground(TEXT_PRIMARY);
        head.add(lbl, BorderLayout.CENTER);
        if (rightHeaderComponent != null) {
            head.add(rightHeaderComponent, BorderLayout.EAST);
        }
        card.add(head, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JTabbedPane buildTabbedWorkspace() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(FONT_LABEL);
        tabs.addTab("Stasiun SPBKLU (Linked List)", buildStationsTab());
        tabs.addTab("Antrean, Rotasi & Stack Undo", buildOperationsTab());
        tabs.addTab("Audit Baterai (BST + Rekursi)", buildBatteryTab());
        tabs.addTab("Analisis Graf & Konektivitas", buildGraphInfoTab());
        return tabs;
    }

    private JPanel buildStationsTab() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBackground(BG_SURFACE);
        panel.setBorder(new EmptyBorder(6, 8, 6, 8));

        stationTableModel = new DefaultTableModel(
                new String[]{"ID Stasiun", "Nama Stasiun", "Koridor", "Stok Penuh", "Kapasitas", "Grid", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        stationTable = new JTable(stationTableModel);
        stationTable.setFont(FONT_BODY);
        stationTable.setRowHeight(23);
        stationTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(stationTable), BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        controls.setOpaque(false);
        JTextField txtSearch = new JTextField(14);
        JButton btnSearch = createButton("Cari", ACCENT_BLUE, Color.WHITE);
        JButton btnResetSearch = createButton("Tampil Semua", new Color(226, 232, 240), TEXT_PRIMARY);
        JButton btnAdd = createButton("+ Tambah Stasiun", ACCENT_TEAL, Color.WHITE);
        JButton btnEnqueueSel = createButton("Antrekan Restock", ACCENT_AMBER, Color.WHITE);
        JButton btnDeleteSel = createButton("Hapus", ACCENT_RED, Color.WHITE);

        btnSearch.addActionListener(e -> populateStationsTable(txtSearch.getText().trim()));
        btnResetSearch.addActionListener(e -> {
            txtSearch.setText("");
            populateStationsTable("");
        });
        btnAdd.addActionListener(e -> showAddStationDialog());
        btnEnqueueSel.addActionListener(e -> {
            int row = stationTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Pilih salah satu baris stasiun terlebih dahulu.");
                return;
            }
            String stId = (String) stationTableModel.getValueAt(row, 0);
            service.enqueueRestockRequest(stId, 0);
            refreshAll();
        });
        btnDeleteSel.addActionListener(e -> {
            int row = stationTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Pilih stasiun yang ingin dihapus.");
                return;
            }
            String stId = (String) stationTableModel.getValueAt(row, 0);
            service.deleteStation(stId);
            refreshAll();
        });

        controls.add(new JLabel("Cari ID/Nama:"));
        controls.add(txtSearch);
        controls.add(btnSearch);
        controls.add(btnResetSearch);
        controls.add(btnAdd);
        controls.add(btnEnqueueSel);
        controls.add(btnDeleteSel);
        panel.add(controls, BorderLayout.NORTH);
        return panel;
    }

    private JPanel buildOperationsTab() {
        JPanel grid = new JPanel(new GridLayout(1, 3, 10, 0));
        grid.setBackground(BG_SURFACE);
        grid.setBorder(new EmptyBorder(8, 8, 8, 8));

        queueTableModel = new DefaultTableModel(new String[]{"Tiket", "Stasiun", "Butuh", "Waktu"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        techTableModel = new DefaultTableModel(new String[]{"ID", "Nama", "Armada", "Tugas", "Giliran"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        stackTableModel = new DefaultTableModel(new String[]{"Waktu", "Aksi", "Deskripsi"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        JTable qTable = new JTable(queueTableModel);
        JTable tTable = new JTable(techTableModel);
        JTable sTable = new JTable(stackTableModel);
        qTable.setRowHeight(22);
        tTable.setRowHeight(22);
        sTable.setRowHeight(22);

        grid.add(wrapCard("Queue Restock FIFO (P13)", new JScrollPane(qTable), null));
        grid.add(wrapCard("Rotasi Teknisi Circular List (P11)", new JScrollPane(tTable), null));
        grid.add(wrapCard("Stack Undo LIFO (P12 — Atas = Terbaru)", new JScrollPane(sTable), null));
        return grid;
    }

    private JPanel buildBatteryTab() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBackground(BG_SURFACE);
        panel.setBorder(new EmptyBorder(6, 8, 6, 8));

        batteryTableModel = new DefaultTableModel(
                new String[]{"ID BST", "Serial", "Stasiun", "SoH (%)", "Energi Efektif (kWh)", "Siklus", "Kondisi"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        batteryTable = new JTable(batteryTableModel);
        batteryTable.setFont(FONT_BODY);
        batteryTable.setRowHeight(23);
        batteryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(batteryTable), BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        controls.setOpaque(false);
        JTextField txtId = new JTextField(6);
        JButton btnSearch = createButton("Cari ID (BST)", ACCENT_BLUE, Color.WHITE);
        JButton btnMinMax = createButton("Min/Max & SoH Terendah", ACCENT_TEAL, Color.WHITE);
        JButton btnAdd = createButton("+ Tambah/Update", ACCENT_AMBER, Color.WHITE);
        JButton btnDelete = createButton("Hapus Simpul BST", ACCENT_RED, Color.WHITE);

        btnSearch.addActionListener(e -> {
            try {
                int id = Integer.parseInt(txtId.getText().trim());
                BatteryPack found = service.getBatteries().search(id);
                JOptionPane.showMessageDialog(this,
                        found != null ? found.toString() : "Baterai BAT-" + id + " tidak ditemukan.",
                        "Hasil Pencarian BST", JOptionPane.INFORMATION_MESSAGE);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Masukkan angka ID baterai (contoh: 112).");
            }
        });
        btnMinMax.addActionListener(e -> {
            String msg = String.format(
                    "Min ID : %s\nMax ID : %s\nSoH Terendah : %s\nTinggi Pohon BST : %d\n\nTotal Energi Efektif (Rekursi): %.2f kWh\nJumlah Baterai Kritis (<75%%): %d unit",
                    service.getBatteries().min(),
                    service.getBatteries().max(),
                    service.getBatteries().findLowestSoH(),
                    service.getBatteries().height(),
                    service.getTotalEffectiveEnergyKwh(),
                    service.getCriticalBatteryCount());
            JOptionPane.showMessageDialog(this, msg, "Statistik BST & Rekursi", JOptionPane.INFORMATION_MESSAGE);
        });
        btnAdd.addActionListener(e -> showAddBatteryDialog());
        btnDelete.addActionListener(e -> {
            int row = batteryTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Pilih baterai yang ingin dihapus dari BST.");
                return;
            }
            int id = Integer.parseInt(batteryTableModel.getValueAt(row, 0).toString().replace("BAT-", ""));
            service.deleteBattery(id);
            refreshAll();
        });

        controls.add(new JLabel("ID Angka:"));
        controls.add(txtId);
        controls.add(btnSearch);
        controls.add(btnMinMax);
        controls.add(btnAdd);
        controls.add(btnDelete);
        panel.add(controls, BorderLayout.NORTH);
        return panel;
    }

    private JPanel buildGraphInfoTab() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBackground(BG_SURFACE);
        panel.setBorder(new EmptyBorder(8, 10, 8, 10));
        graphAnalysisArea = new JTextArea();
        graphAnalysisArea.setEditable(false);
        graphAnalysisArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        graphAnalysisArea.setBackground(new Color(248, 250, 252));
        panel.add(new JScrollPane(graphAnalysisArea), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(30, 41, 59));
        bar.setBorder(new EmptyBorder(6, 14, 6, 14));
        lblStatusBar = new JLabel("Sistem siap.");
        lblStatusBar.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblStatusBar.setForeground(Color.WHITE);
        bar.add(lblStatusBar, BorderLayout.CENTER);
        return bar;
    }

    private void showAddStationDialog() {
        JTextField fId = new JTextField("STN-021");
        JTextField fName = new JTextField("SPBKLU Baru");
        JTextField fCorridor = new JTextField("5");
        JTextField fStock = new JTextField("2");
        JTextField fCap = new JTextField("10");
        JTextField fRow = new JTextField("4");
        JTextField fCol = new JTextField("4");
        Object[] fields = {
                "ID Stasiun:", fId, "Nama:", fName, "Koridor Graf (0-9):", fCorridor,
                "Stok Penuh:", fStock, "Kapasitas Slot:", fCap,
                "Grid Baris (0-7):", fRow, "Grid Kolom (0-7):", fCol
        };
        int res = JOptionPane.showConfirmDialog(this, fields, "Tambah Stasiun (Linked List)",
                JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            try {
                SwapStation st = new SwapStation(
                        fId.getText().trim(), fName.getText().trim(),
                        Integer.parseInt(fCorridor.getText().trim()),
                        Integer.parseInt(fStock.getText().trim()),
                        Integer.parseInt(fCap.getText().trim()),
                        Math.max(0, Math.min(7, Integer.parseInt(fRow.getText().trim()))),
                        Math.max(0, Math.min(7, Integer.parseInt(fCol.getText().trim()))),
                        true);
                service.addStation(st, false);
                refreshAll();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Pastikan angka diisi dengan benar.");
            }
        }
    }

    private void showAddBatteryDialog() {
        JTextField fId = new JTextField("125");
        JTextField fSerial = new JTextField("VS-LFP-125");
        JTextField fStation = new JTextField("STN-001");
        JTextField fSoh = new JTextField("95");
        JTextField fKwh = new JTextField("2.4");
        JTextField fCycles = new JTextField("40");
        Object[] fields = {
                "ID Angka (Kunci BST):", fId, "Serial:", fSerial, "Stasiun:", fStation,
                "SoH (0-100):", fSoh, "Kapasitas kWh:", fKwh, "Siklus:", fCycles
        };
        int res = JOptionPane.showConfirmDialog(this, fields, "Tambah / Update Baterai (BST)",
                JOptionPane.OK_CANCEL_OPTION);
        if (res == JOptionPane.OK_OPTION) {
            try {
                BatteryPack bp = new BatteryPack(
                        Integer.parseInt(fId.getText().trim()),
                        fSerial.getText().trim(), fStation.getText().trim(),
                        Integer.parseInt(fSoh.getText().trim()),
                        Double.parseDouble(fKwh.getText().trim().replace(",", ".")),
                        Integer.parseInt(fCycles.getText().trim()));
                service.addOrUpdateBattery(bp);
                refreshAll();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Pastikan nilai angka valid.");
            }
        }
    }

    private void populateStationsTable(String keyword) {
        stationTableModel.setRowCount(0);
        SwapStation[] list = keyword.isEmpty()
                ? service.getStations().toArray()
                : service.getStations().searchByKeyword(keyword).toArray();
        for (SwapStation st : list) {
            String status = st.needsRestock(VoltSwapService.LOW_STOCK_THRESHOLD)
                    ? "KRITIS" : (st.isActive() ? "AMAN" : "NONAKTIF");
            stationTableModel.addRow(new Object[]{
                    st.getStationId(), st.getName(), "Koridor " + st.getCorridorNodeId(),
                    st.getChargedCount(), st.getSlotCapacity(),
                    "(" + st.getGridRow() + "," + st.getGridCol() + ")", status
            });
        }
    }

    private void refreshAll() {
        lblStationsValue.setText(service.countActiveStations() + " / " + service.getStations().size());
        lblQueueValue.setText(service.getRestockQueue().size() + " / " + service.getRestockQueue().getCapacity());
        Technician next = service.getTechnicians().peekCurrent();
        lblTechValue.setText(next != null ? next.getTechId() + " (" + next.getName().split(" ")[0] + ")" : "-");
        lblEnergyValue.setText(String.format("%.1f kWh", service.getTotalEffectiveEnergyKwh()));
        lblCriticalValue.setText(service.getCriticalBatteryCount() + " unit");
        lblStatusBar.setText("  " + service.getLastStatusMessage());

        populateStationsTable("");

        queueTableModel.setRowCount(0);
        for (RestockRequest req : service.getRestockQueue().toArray()) {
            queueTableModel.addRow(new Object[]{
                    req.getRequestId(), req.getStationId(), req.getBatteriesNeeded(), req.getTimestampLabel()
            });
        }

        techTableModel.setRowCount(0);
        Technician[] techs = service.getTechnicians().toArray();
        for (Technician t : techs) {
            String turn = (next != null && t.getTechId().equals(next.getTechId())) ? "AKTIF" : "";
            techTableModel.addRow(new Object[]{
                    t.getTechId(), t.getName(), t.getVehiclePlate(), t.getTotalAssignedTasks(), turn
            });
        }

        stackTableModel.setRowCount(0);
        for (ActionLog log : service.getActionStack().toArray()) {
            stackTableModel.addRow(new Object[]{log.getTimestampLabel(), log.getType(), log.getDescription()});
        }

        batteryTableModel.setRowCount(0);
        for (BatteryPack bp : service.getBatteries().toInorderArray()) {
            batteryTableModel.addRow(new Object[]{
                    "BAT-" + bp.getBatteryId(),
                    bp.getSerialCode(),
                    bp.getStationId(),
                    bp.getSohPercent() + "%",
                    String.format("%.2f", bp.effectiveEnergyKwh()),
                    bp.getCycleCount(),
                    bp.isCritical(VoltSwapService.CRITICAL_SOH_THRESHOLD) ? "KRITIS" : "SEHAT"
            });
        }

        CityRoadGraph g = service.getRoadGraph();
        int[] bfs = g.bfsOrder(VoltSwapService.HUB_VERTEX);
        int[] dfs = g.dfsOrder(VoltSwapService.HUB_VERTEX);
        int[] iso = g.findUnreachableVertices(VoltSwapService.HUB_VERTEX);
        RouteResult last = service.getLastRouteResult();
        StringBuilder sb = new StringBuilder();
        sb.append("Rute Terakhir     : ").append(service.getLastRouteLabel()).append("\n");
        if (last != null) {
            sb.append("Hasil Dijkstra    : ").append(g.formatPath(last))
                    .append(last.reachable ? " (" + last.totalMinutes + " menit)\n" : "\n");
        }
        sb.append("Urutan BFS [0]    : ").append(arrayToString(bfs)).append("\n");
        sb.append("Urutan DFS [0]    : ").append(arrayToString(dfs)).append("\n");
        sb.append("Simpul Terputus   : ")
                .append(iso.length == 0 ? "TIDAK ADA (Semua terhubung)" : arrayToString(iso)).append("\n");
        sb.append("Zona Flood Fill   : ").append(service.getLastFloodAreaCount()).append(" sel terhubung terakhir\n");
        sb.append("\nDaftar Ruas Jalan Berbobot (klik di peta atas untuk tutup/buka):\n");
        for (RoadEdge e : g.getAllEdges()) {
            sb.append(String.format("  - [%d] %s <-> [%d] %s : %2d menit | %-28s | %s%n",
                    e.from, g.getVertexName(e.from), e.to, g.getVertexName(e.to),
                    e.travelMinutes, e.roadName, e.blocked ? "DITUTUP" : "AKTIF"));
        }
        graphAnalysisArea.setText(sb.toString());

        graphCanvas.repaint();
        gridCanvas.repaint();
    }

    private String arrayToString(int[] arr) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(arr[i]);
        }
        return sb.append("]").toString();
    }

    private JButton createButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        return btn;
    }

    // ==================== Kanvas Peta Graf Rute Kota ====================

    private class GraphCanvasPanel extends JPanel {
        GraphCanvasPanel() {
            setBackground(new Color(248, 250, 252));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    handleEdgeClick(e.getX(), e.getY());
                }
            });
        }

        private void handleEdgeClick(int mx, int my) {
            CityRoadGraph g = service.getRoadGraph();
            double sx = getWidth() / 840.0;
            double sy = getHeight() / 380.0;
            RoadEdge closest = null;
            double bestDist = 26.0;
            for (RoadEdge edge : g.getAllEdges()) {
                double midX = ((g.getMapX(edge.from) + g.getMapX(edge.to)) / 2.0) * sx;
                double midY = ((g.getMapY(edge.from) + g.getMapY(edge.to)) / 2.0) * sy;
                double dist = Math.hypot(mx - midX, my - midY);
                if (dist < bestDist) {
                    bestDist = dist;
                    closest = edge;
                }
            }
            if (closest != null) {
                service.toggleEdgeBlock(closest.from, closest.to);
                refreshAll();
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            CityRoadGraph graph = service.getRoadGraph();
            double sx = getWidth() / 840.0;
            double sy = getHeight() / 380.0;

            RouteResult route = service.getLastRouteResult();
            int[] isoArr = graph.findUnreachableVertices(VoltSwapService.HUB_VERTEX);
            boolean[] isIsolated = new boolean[graph.getVertexCount()];
            for (int v : isoArr) {
                isIsolated[v] = true;
            }

            // Pass 1: gambar seluruh garis ruas jalan
            for (RoadEdge edge : graph.getAllEdges()) {
                int x1 = (int) Math.round(graph.getMapX(edge.from) * sx);
                int y1 = (int) Math.round(graph.getMapY(edge.from) * sy);
                int x2 = (int) Math.round(graph.getMapX(edge.to) * sx);
                int y2 = (int) Math.round(graph.getMapY(edge.to) * sy);

                boolean onPath = isEdgeOnRoute(edge.from, edge.to, route);
                if (edge.blocked || graph.isVertexBlocked(edge.from) || graph.isVertexBlocked(edge.to)) {
                    g2.setColor(ACCENT_RED);
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                            1.0f, new float[]{6f, 5f}, 0f));
                } else if (onPath) {
                    g2.setColor(ACCENT_TEAL);
                    g2.setStroke(new BasicStroke(5.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                } else {
                    g2.setColor(new Color(148, 163, 184));
                    g2.setStroke(new BasicStroke(2.4f));
                }
                g2.drawLine(x1, y1, x2, y2);
            }

            // Pass 2: gambar seluruh badge bobot waktu tempuh di atas garis
            for (RoadEdge edge : graph.getAllEdges()) {
                int x1 = (int) Math.round(graph.getMapX(edge.from) * sx);
                int y1 = (int) Math.round(graph.getMapY(edge.from) * sy);
                int x2 = (int) Math.round(graph.getMapX(edge.to) * sx);
                int y2 = (int) Math.round(graph.getMapY(edge.to) * sy);
                boolean onPath = isEdgeOnRoute(edge.from, edge.to, route);

                int mx = (x1 + x2) / 2;
                int my = (y1 + y2) / 2;
                String wt = edge.travelMinutes + "m";
                g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                FontMetrics fm = g2.getFontMetrics();
                int bw = fm.stringWidth(wt) + 8;
                g2.setColor(onPath ? ACCENT_TEAL : (edge.blocked ? ACCENT_RED : Color.WHITE));
                g2.fillRoundRect(mx - bw / 2, my - 9, bw, 17, 8, 8);
                g2.setColor(onPath || edge.blocked ? Color.WHITE : TEXT_MUTED);
                g2.setStroke(new BasicStroke(1f));
                if (!onPath && !edge.blocked) {
                    g2.setColor(BORDER_SUBTLE);
                    g2.drawRoundRect(mx - bw / 2, my - 9, bw, 17, 8, 8);
                    g2.setColor(TEXT_PRIMARY);
                }
                g2.drawString(wt, mx - fm.stringWidth(wt) / 2, my + 4);
            }

            // Gambar seluruh simpul koridor
            for (int v = 0; v < graph.getVertexCount(); v++) {
                int x = (int) Math.round(graph.getMapX(v) * sx);
                int y = (int) Math.round(graph.getMapY(v) * sy);
                int r = (v == VoltSwapService.HUB_VERTEX) ? 20 : 16;

                Color fill = (v == VoltSwapService.HUB_VERTEX) ? ACCENT_BLUE
                        : (graph.isVertexBlocked(v) ? ACCENT_RED
                        : (isIsolated[v] ? ACCENT_AMBER : new Color(51, 65, 85)));

                if (isIsolated[v] && !graph.isVertexBlocked(v)) {
                    g2.setColor(new Color(217, 119, 6, 80));
                    g2.fillOval(x - r - 6, y - r - 6, (r + 6) * 2, (r + 6) * 2);
                }

                g2.setColor(fill);
                g2.fillOval(x - r, y - r, r * 2, r * 2);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.2f));
                g2.drawOval(x - r, y - r, r * 2, r * 2);

                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
                String idStr = String.valueOf(v);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(idStr, x - fm.stringWidth(idStr) / 2, y + 4);

                String name = graph.getVertexName(v);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                FontMetrics nfm = g2.getFontMetrics();
                int nw = nfm.stringWidth(name);
                boolean labelAbove = (v == 1 || v == 3 || v == 8);
                int ly = labelAbove ? (y - r - 6) : (y + r + 14);
                int lx = x - nw / 2;
                // Latar putih tipis agar label nama koridor tidak tertimpa garis atau badge
                g2.setColor(new Color(248, 250, 252, 230));
                g2.fillRoundRect(lx - 3, ly - nfm.getAscent(), nw + 6, nfm.getHeight(), 4, 4);
                g2.setColor(TEXT_PRIMARY);
                g2.drawString(name, lx, ly);
            }

            // Legenda ringkas di kiri bawah
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            g2.setColor(TEXT_MUTED);
            g2.drawString("Biru: Hub Central | Hijau Tebal: Rute Dijkstra | Merah Putus: Ditutup | Lingkaran Oranye: Terputus",
                    10, getHeight() - 8);
        }

        private boolean isEdgeOnRoute(int u, int v, RouteResult route) {
            if (route == null || !route.reachable || route.pathVertices.length < 2) {
                return false;
            }
            for (int i = 0; i < route.pathVertices.length - 1; i++) {
                int a = route.pathVertices[i];
                int b = route.pathVertices[i + 1];
                if ((a == u && b == v) || (a == v && b == u)) {
                    return true;
                }
            }
            return false;
        }
    }

    // ==================== Kanvas Grid Kota 8x8 Flood Fill ====================

    private class GridCanvasPanel extends JPanel {
        GridCanvasPanel() {
            setBackground(new Color(248, 250, 252));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int[][] grid = service.getCityGrid();
                    int pad = 22;
                    int cellW = Math.max(10, (getWidth() - pad * 2) / grid[0].length);
                    int cellH = Math.max(10, (getHeight() - pad * 2 - 14) / grid.length);
                    int c = (e.getX() - pad) / cellW;
                    int r = (e.getY() - pad) / cellH;
                    if (r >= 0 && r < grid.length && c >= 0 && c < grid[0].length) {
                        FloodZoneReport rep = service.triggerOutageFloodFill(r, c);
                        service.previewShortestRoute(9);
                        refreshAll();
                        lblStatusBar.setText("  " + rep.message);
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int[][] grid = service.getCityGrid();
            boolean[][] hl = service.getLastFloodHighlight();
            SwapStation[] allStations = service.getStations().toArray();

            int rows = grid.length;
            int cols = grid[0].length;
            int pad = 22;
            int cellW = Math.max(10, (getWidth() - pad * 2) / cols);
            int cellH = Math.max(10, (getHeight() - pad * 2 - 14) / rows);

            g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
            for (int c = 0; c < cols; c++) {
                g2.setColor(TEXT_MUTED);
                g2.drawString(String.valueOf(c), pad + c * cellW + cellW / 2 - 3, pad - 6);
            }
            for (int r = 0; r < rows; r++) {
                g2.setColor(TEXT_MUTED);
                g2.drawString(String.valueOf(r), 8, pad + r * cellH + cellH / 2 + 4);
                for (int c = 0; c < cols; c++) {
                    int x = pad + c * cellW;
                    int y = pad + r * cellH;
                    boolean flooded = hl != null && hl[r][c];
                    Color bg = flooded ? new Color(220, 38, 38, 210)
                            : (grid[r][c] == 1 ? new Color(251, 191, 36, 200) : Color.WHITE);
                    g2.setColor(bg);
                    g2.fillRect(x, y, cellW, cellH);
                    g2.setColor(BORDER_SUBTLE);
                    g2.drawRect(x, y, cellW, cellH);

                    // Tandai jumlah & indikator stasiun pada sel ini
                    int count = 0;
                    String label = "";
                    for (SwapStation st : allStations) {
                        if (st.getGridRow() == r && st.getGridCol() == c) {
                            count++;
                            label = "K" + st.getCorridorNodeId();
                        }
                    }
                    if (count > 0) {
                        g2.setColor(flooded ? Color.WHITE : ACCENT_TEAL);
                        g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                        FontMetrics lfm = g2.getFontMetrics();
                        int lw = lfm.stringWidth(label);
                        g2.drawString(label, x + (cellW - lw) / 2, y + (cellH + lfm.getAscent()) / 2 - 2);
                    }
                }
            }

            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            g2.setColor(TEXT_MUTED);
            g2.drawString("Putih: Normal | Kuning: Defisit | Merah: Flood Fill Terakhir (Luas: "
                    + service.getLastFloodAreaCount() + " sel)", pad, getHeight() - 8);
        }
    }
}
