package uas.voltswap.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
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
 * Dashboard Desktop Visual VoltSwap (Java Swing + Graphics2D, tanpa library
 * eksternal).
 * Didesain dengan pendekatan Dark Graphite Control Room: satu ramp netral
 * grafit,
 * satu aksen emerald (#10B981), skala spasi 4px, dan peta rute sebagai fokus
 * utama.
 */
public class VoltSwapGuiApp extends JFrame {
    // ==================== Design Tokens (Dark Graphite Ramp) ====================
    private static final Color BG_SIDEBAR = new Color(0x0F, 0x0F, 0x10);
    private static final Color BG_PAGE = new Color(0x14, 0x14, 0x15);
    private static final Color BG_CARD = new Color(0x19, 0x19, 0x1B);
    private static final Color BG_MAP = new Color(0x15, 0x15, 0x17);
    private static final Color BG_RAISED = new Color(0x23, 0x23, 0x25);
    private static final Color BG_HOVER = new Color(0x2B, 0x2B, 0x2E);

    private static final Color HAIRLINE = new Color(237, 237, 237, 22);
    private static final Color HAIRLINE_STRONG = new Color(237, 237, 237, 38);

    private static final Color TEXT_PRIMARY = new Color(0xED, 0xED, 0xED);
    private static final Color TEXT_SECONDARY = new Color(0xA1, 0xA1, 0xA6);
    private static final Color TEXT_MUTED = new Color(0x85, 0x85, 0x8B);

    // Satu aksen utama (Emerald) + warna semantik terkendali hanya untuk status
    // nyata
    private static final Color ACCENT = new Color(0x10, 0xB9, 0x81);
    private static final Color ACCENT_INK = new Color(0x34, 0xD3, 0x99);
    private static final Color ACCENT_SOFT = new Color(16, 185, 129, 34);
    private static final Color SEM_WARN = new Color(0xE5, 0xA9, 0x3B);
    private static final Color SEM_WARN_BG = new Color(0x33, 0x28, 0x14);
    private static final Color SEM_DANGER = new Color(0xE5, 0x48, 0x4D);
    private static final Color SEM_DANGER_BG = new Color(0x36, 0x19, 0x1B);

    // Tipografi: Segoe UI (interface) + Consolas (angka tabular & kode teknis)
    private static final Font FONT_BRAND = new Font("Segoe UI Semibold", Font.PLAIN, 16);
    private static final Font FONT_PAGE_TITLE = new Font("Segoe UI Semibold", Font.PLAIN, 20);
    private static final Font FONT_SECTION = new Font("Segoe UI Semibold", Font.PLAIN, 13);
    private static final Font FONT_KPI = new Font("Consolas", Font.BOLD, 24);
    private static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BODY_MEDIUM = new Font("Segoe UI Semibold", Font.PLAIN, 13);
    private static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);
    private static final Font FONT_MONO_SMALL = new Font("Consolas", Font.PLAIN, 11);

    private static final String VIEW_OVERVIEW = "overview";
    private static final String VIEW_STATIONS = "stations";
    private static final String VIEW_OPERATIONS = "operations";
    private static final String VIEW_BATTERIES = "batteries";
    private static final String VIEW_GRAPH = "graph";

    private final VoltSwapService service;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentDeck = new JPanel(cardLayout);

    // Navigasi sidebar & header
    private NavItemButton[] navButtons;
    private JLabel lblPageTitle;
    private JLabel lblPageMeta;
    private JLabel lblSidebarRunner;
    private JLabel lblSidebarRunnerSub;
    private JLabel lblToastStatus;
    private StatusDot lblToastDot;

    // Overview KPI labels
    private JLabel lblKpiStations;
    private JLabel lblKpiStationsSub;
    private JLabel lblKpiQueue;
    private JLabel lblKpiQueueSub;
    private JLabel lblKpiEnergy;
    private JLabel lblKpiEnergySub;
    private JLabel lblKpiCritical;
    private JLabel lblKpiCriticalSub;

    // Interactive visuals
    private GraphCanvasPanel graphCanvas;
    private GridCanvasPanel gridCanvas;
    private JComboBox<String> cmbRouteTarget;
    private boolean updatingRouteCombo = false;

    // Overview live feed strip
    private JLabel lblOverviewRoute;
    private JLabel lblOverviewQueueNext;
    private JLabel lblOverviewUndoTop;

    // Table models & tables
    private DefaultTableModel stationTableModel;
    private DefaultTableModel queueTableModel;
    private DefaultTableModel techTableModel;
    private DefaultTableModel stackTableModel;
    private DefaultTableModel batteryTableModel;
    private DefaultTableModel roadsTableModel;
    private JTable stationTable;
    private JTable batteryTable;
    private JTable roadsTable;

    // Battery inspector strip
    private JLabel lblBstMin;
    private JLabel lblBstMax;
    private JLabel lblBstLowest;
    private JLabel lblBstHeight;

    // Graph connectivity labels
    private JLabel lblGraphBfs;
    private JLabel lblGraphDfs;
    private JLabel lblGraphIsolated;
    private JLabel lblGraphRouteDetail;

    public VoltSwapGuiApp(VoltSwapService service, boolean exitOnClose) {
        this.service = service;
        configureDialogTheme();
        setTitle("VoltSwap — Kontrol Operasi SPBKLU");
        setDefaultCloseOperation(exitOnClose ? JFrame.EXIT_ON_CLOSE : JFrame.DISPOSE_ON_CLOSE);
        setSize(1360, 840);
        setMinimumSize(new Dimension(1140, 720));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_PAGE);
        setLayout(new BorderLayout(0, 0));

        add(buildSidebar(), BorderLayout.WEST);
        add(buildMainShell(), BorderLayout.CENTER);

        selectView(VIEW_OVERVIEW, "Beranda & peta", "Alur utama: 1. Cek kosong → 2. Kirim teknisi → 3. Simulasi peta");
        refreshAll();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                VoltSwapService service = new VoltSwapService(Path.of("data"));
                VoltSwapGuiApp app = new VoltSwapGuiApp(service, true);
                app.setVisible(true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "Gagal memuat CSV dari folder 'data/':\n" + e.getMessage(),
                        "Kesalahan inisialisasi", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void configureDialogTheme() {
        UIManager.put("OptionPane.background", BG_CARD);
        UIManager.put("Panel.background", BG_CARD);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
        UIManager.put("Label.foreground", TEXT_PRIMARY);
    }

    // ==================== Sidebar (240px, Deepest Surface) ====================

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 0));
        sidebar.setPreferredSize(new Dimension(248, 0));
        sidebar.setBackground(BG_SIDEBAR);
        sidebar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, HAIRLINE),
                new EmptyBorder(20, 16, 16, 16)));

        // Brand block
        JPanel brandPanel = new JPanel(new BorderLayout(10, 0));
        brandPanel.setOpaque(false);
        brandPanel.setBorder(new EmptyBorder(0, 4, 24, 4));
        brandPanel.add(new VectorIconLabel(IconType.BOLT, ACCENT, 20), BorderLayout.WEST);

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("VoltSwap");
        name.setFont(FONT_BRAND);
        name.setForeground(TEXT_PRIMARY);
        JLabel region = new JLabel("Banjarmasin · Banjarbaru");
        region.setFont(FONT_MONO_SMALL);
        region.setForeground(TEXT_MUTED);
        brandText.add(name);
        brandText.add(Box.createVerticalStrut(2));
        brandText.add(region);
        brandPanel.add(brandText, BorderLayout.CENTER);

        // Navigation list (rows 36px, gap 4px)
        JPanel navWrap = new JPanel();
        navWrap.setOpaque(false);
        navWrap.setLayout(new BoxLayout(navWrap, BoxLayout.Y_AXIS));

        JLabel navSection = new JLabel("Operasional");
        navSection.setFont(FONT_SMALL);
        navSection.setForeground(TEXT_MUTED);
        navSection.setBorder(new EmptyBorder(0, 8, 8, 8));
        navSection.setAlignmentX(Component.LEFT_ALIGNMENT);
        navWrap.add(navSection);

        NavItemButton navOverview = new NavItemButton("Beranda & peta", IconType.MAP, VIEW_OVERVIEW);
        NavItemButton navStations = new NavItemButton("Daftar stasiun", IconType.STATION, VIEW_STATIONS);
        NavItemButton navOps = new NavItemButton("Antrean & teknisi", IconType.QUEUE, VIEW_OPERATIONS);
        NavItemButton navBatt = new NavItemButton("Data baterai", IconType.BATTERY, VIEW_BATTERIES);
        NavItemButton navGraph = new NavItemButton("Daftar jalan", IconType.GRAPH, VIEW_GRAPH);

        navButtons = new NavItemButton[] { navOverview, navStations, navOps, navBatt, navGraph };
        navOverview.addActionListener(
                e -> selectView(VIEW_OVERVIEW, "Beranda & peta", "Alur utama: 1. Cek kosong → 2. Kirim teknisi → 3. Simulasi peta"));
        navStations.addActionListener(
                e -> selectView(VIEW_STATIONS, "Daftar stasiun", "20 stasiun SPBKLU · Linked List (P10)"));
        navOps.addActionListener(
                e -> selectView(VIEW_OPERATIONS, "Antrean & teknisi", "Antrean FIFO (P13) · Giliran Teknisi (P11) · Undo (P12)"));
        navBatt.addActionListener(
                e -> selectView(VIEW_BATTERIES, "Data baterai", "Inventaris 24 unit baterai · BST (P14) & Rekursi (P09)"));
        navGraph.addActionListener(
                e -> selectView(VIEW_GRAPH, "Daftar jalan", "Jaringan 10 koridor & 15 jalan · Graf Berbobot (P15)"));

        for (NavItemButton btn : navButtons) {
            btn.setAlignmentX(Component.LEFT_ALIGNMENT);
            navWrap.add(btn);
            navWrap.add(Box.createVerticalStrut(4));
        }

        // Bottom sidebar: live active runner card + quiet file utilities
        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));

        RoundedPanel runnerCard = new RoundedPanel(12, BG_CARD, HAIRLINE);
        runnerCard.setLayout(new BorderLayout(0, 6));
        runnerCard.setBorder(new EmptyBorder(12, 12, 12, 12));
        runnerCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        runnerCard.setPreferredSize(new Dimension(216, 84));
        runnerCard.setMaximumSize(new Dimension(224, 84));

        JPanel runnerHead = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        runnerHead.setOpaque(false);
        runnerHead.add(new StatusDot(ACCENT, 7));
        JLabel runnerCap = new JLabel("Giliran teknisi aktif");
        runnerCap.setFont(FONT_SMALL);
        runnerCap.setForeground(TEXT_MUTED);
        runnerHead.add(runnerCap);

        lblSidebarRunner = new JLabel("TEC-01 · Raka");
        lblSidebarRunner.setFont(FONT_BODY_MEDIUM);
        lblSidebarRunner.setForeground(TEXT_PRIMARY);
        lblSidebarRunnerSub = new JLabel("DA 2104 VS · 0 tugas");
        lblSidebarRunnerSub.setFont(FONT_MONO_SMALL);
        lblSidebarRunnerSub.setForeground(TEXT_MUTED);

        JPanel runnerText = new JPanel();
        runnerText.setOpaque(false);
        runnerText.setLayout(new BoxLayout(runnerText, BoxLayout.Y_AXIS));
        runnerText.add(lblSidebarRunner);
        runnerText.add(Box.createVerticalStrut(2));
        runnerText.add(lblSidebarRunnerSub);

        runnerCard.add(runnerHead, BorderLayout.NORTH);
        runnerCard.add(runnerText, BorderLayout.CENTER);
        bottom.add(runnerCard);
        bottom.add(Box.createVerticalStrut(12));

        JPanel utilRow = new JPanel(new GridLayout(1, 2, 8, 0));
        utilRow.setOpaque(false);
        utilRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        utilRow.setPreferredSize(new Dimension(216, 36));
        utilRow.setMaximumSize(new Dimension(224, 36));

        RoundedButton btnSave = new RoundedButton("Simpan", ButtonStyle.SECONDARY);
        RoundedButton btnReset = new RoundedButton("Ulang awal", ButtonStyle.SECONDARY);
        btnSave.setToolTipText("Simpan perubahan stok stasiun, baterai, dan peta ke file CSV");
        btnReset.setToolTipText("Kembalikan semua data ke kondisi awal dari file CSV");
        btnSave.addActionListener(e -> {
            try {
                service.saveToCsv();
                refreshAll();
                setToast("Perubahan tersimpan ke folder data/ (CSV)", ACCENT);
            } catch (IOException ex) {
                setToast("Gagal menyimpan CSV: " + ex.getMessage(), SEM_DANGER);
            }
        });
        btnReset.addActionListener(e -> {
            try {
                service.reloadFromCsv();
                refreshAll();
                setToast("Data dimuat ulang dari CSV awal", TEXT_SECONDARY);
            } catch (IOException ex) {
                setToast("Gagal memuat ulang CSV: " + ex.getMessage(), SEM_DANGER);
            }
        });
        utilRow.add(btnSave);
        utilRow.add(btnReset);
        bottom.add(utilRow);

        sidebar.add(brandPanel, BorderLayout.NORTH);
        sidebar.add(navWrap, BorderLayout.CENTER);
        sidebar.add(bottom, BorderLayout.SOUTH);
        return sidebar;
    }

    // ==================== Main Shell (Top Bar + Card Deck + Quiet Footer)
    // ====================

    private JPanel buildMainShell() {
        JPanel shell = new JPanel(new BorderLayout(0, 0));
        shell.setBackground(BG_PAGE);

        // Top Bar (64px tall, quiet chrome: 1 primary + 1 secondary + 1 ghost)
        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setPreferredSize(new Dimension(0, 64));
        topBar.setBackground(BG_PAGE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, HAIRLINE),
                new EmptyBorder(12, 24, 12, 24)));

        JPanel titleGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        titleGroup.setOpaque(false);
        lblPageTitle = new JLabel("Peta & operasi");
        lblPageTitle.setFont(FONT_PAGE_TITLE);
        lblPageTitle.setForeground(TEXT_PRIMARY);
        lblPageMeta = new JLabel("Banjarmasin–Banjarbaru · P09–P15");
        lblPageMeta.setFont(FONT_MONO_SMALL);
        lblPageMeta.setForeground(TEXT_MUTED);
        lblPageMeta.setBorder(new EmptyBorder(5, 0, 0, 0));
        titleGroup.add(lblPageTitle);
        titleGroup.add(lblPageMeta);

        JPanel actionGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        actionGroup.setOpaque(false);
        RoundedButton btnScan = new RoundedButton("1. Cek stasiun kosong", ButtonStyle.SECONDARY);
        RoundedButton btnDispatch = new RoundedButton("2. Kirim teknisi", ButtonStyle.PRIMARY);
        RoundedButton btnUndo = new RoundedButton("Batalkan (Undo)", ButtonStyle.GHOST);

        btnScan.setToolTipText("Cari semua stasiun berstok < 3 baterai lalu masukkan ke antrean isi ulang (Queue)");
        btnDispatch.setToolTipText("Ambil stasiun terdepan antrean, tugaskan teknisi giliran berikutnya, dan cari rute tercepat");
        btnUndo.setToolTipText("Batalkan 1 aksi terakhir yang baru dilakukan (Stack LIFO)");

        btnScan.addActionListener(e -> {
            int added = service.scanAndEnqueueCriticalStations();
            refreshAll();
            setToast(service.getLastStatusMessage(), added > 0 ? SEM_WARN : TEXT_SECONDARY);
        });
        btnUndo.addActionListener(e -> {
            String msg = service.undoLastAction();
            refreshAll();
            setToast(msg, msg.startsWith("UNDO BERHASIL") ? ACCENT : TEXT_SECONDARY);
        });
        btnDispatch.addActionListener(e -> {
            DispatchSummary summary = service.dispatchNextRestock();
            refreshAll();
            setToast(summary.message, summary.success ? ACCENT : SEM_WARN);
        });

        actionGroup.add(btnScan);
        actionGroup.add(btnDispatch);
        actionGroup.add(btnUndo);

        topBar.add(titleGroup, BorderLayout.WEST);
        topBar.add(actionGroup, BorderLayout.EAST);

        // Content Deck
        contentDeck.setBackground(BG_PAGE);
        contentDeck.add(buildOverviewView(), VIEW_OVERVIEW);
        contentDeck.add(buildStationsView(), VIEW_STATIONS);
        contentDeck.add(buildOperationsView(), VIEW_OPERATIONS);
        contentDeck.add(buildBatteriesView(), VIEW_BATTERIES);
        contentDeck.add(buildGraphView(), VIEW_GRAPH);

        // Quiet single-line telemetry footer (36px)
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 9));
        footer.setPreferredSize(new Dimension(0, 36));
        footer.setBackground(BG_SIDEBAR);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, HAIRLINE));
        lblToastDot = new StatusDot(ACCENT, 7);
        lblToastStatus = new JLabel("Sistem siap digunakan");
        lblToastStatus.setFont(FONT_SMALL);
        lblToastStatus.setForeground(TEXT_SECONDARY);
        footer.add(Box.createHorizontalStrut(12));
        footer.add(lblToastDot);
        footer.add(lblToastStatus);

        shell.add(topBar, BorderLayout.NORTH);
        shell.add(contentDeck, BorderLayout.CENTER);
        shell.add(footer, BorderLayout.SOUTH);
        return shell;
    }

    // ==================== View 1: Overview (Hero Map + 8x8 Grid + Stats)
    // ====================

    private JPanel buildOverviewView() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(BG_PAGE);
        page.setBorder(new EmptyBorder(20, 24, 20, 24));

        // 4 compact stat cards (uniform height 88px, neutral numbers, tabular mono)
        JPanel statRow = new JPanel(new GridLayout(1, 4, 16, 0));
        statRow.setOpaque(false);
        statRow.setPreferredSize(new Dimension(0, 88));

        lblKpiStations = new JLabel("20");
        lblKpiStationsSub = new JLabel("0 kritis di bawah 3 unit");
        lblKpiQueue = new JLabel("0");
        lblKpiQueueSub = new JLabel("Kapasitas 20 tiket FIFO");
        lblKpiEnergy = new JLabel("48.3 kWh");
        lblKpiEnergySub = new JLabel("Dari 24 baterai aktif");
        lblKpiCritical = new JLabel("5");
        lblKpiCriticalSub = new JLabel("Baterai SoH di bawah 75%");

        statRow.add(createStatCard("Total stasiun aktif", lblKpiStations, lblKpiStationsSub, TEXT_PRIMARY));
        statRow.add(createStatCard("Antrean isi ulang", lblKpiQueue, lblKpiQueueSub, TEXT_PRIMARY));
        statRow.add(createStatCard("Total energi siap pakai", lblKpiEnergy, lblKpiEnergySub, ACCENT_INK));
        statRow.add(createStatCard("Baterai perlu servis", lblKpiCritical, lblKpiCriticalSub, SEM_DANGER));

        // Visual Hero Row: Wide Route Map (2/3) + Compact 8x8 Telemetry Matrix (1/3)
        JPanel visualRow = new JPanel(new GridBagLayout());
        visualRow.setOpaque(false);

        graphCanvas = new GraphCanvasPanel();
        JPanel graphActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        graphActions.setOpaque(false);
        JLabel lblCekRute = new JLabel("Cek rute ke:");
        lblCekRute.setFont(FONT_SMALL);
        lblCekRute.setForeground(TEXT_MUTED);
        cmbRouteTarget = createDarkComboBox();
        cmbRouteTarget.setToolTipText("Pilih koridor tujuan untuk melihat jalur tercepat dari Gudang Pusat (0)");
        cmbRouteTarget.addActionListener(e -> {
            if (!updatingRouteCombo && cmbRouteTarget.getSelectedIndex() >= 0) {
                int targetVertex = cmbRouteTarget.getSelectedIndex() + 1;
                service.previewShortestRoute(targetVertex);
                refreshAll();
                setToast(service.getLastStatusMessage(), ACCENT);
            }
        });
        graphActions.add(lblCekRute);
        graphActions.add(cmbRouteTarget);

        RoundedPanel mapCard = buildCardContainer(
                "Peta rute jalan kota",
                "Klik angka waktu jalan untuk tutup atau buka jalur",
                graphActions,
                graphCanvas);

        gridCanvas = new GridCanvasPanel();
        JPanel gridActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        gridActions.setOpaque(false);
        RoundedButton btnDemoZone = new RoundedButton("Simulasi padam", ButtonStyle.SECONDARY);
        RoundedButton btnClearZone = new RoundedButton("Normalkan", ButtonStyle.GHOST);
        btnDemoZone.setToolTipText("Simulasikan mati lampu di Koridor 8 (Landasan Ulin) agar jalur rute otomatis dialihkan");
        btnClearZone.setToolTipText("Bersihkan semua gangguan mati lampu dan buka kembali seluruh jalan");
        btnDemoZone.addActionListener(e -> {
            FloodZoneReport rep = service.triggerOutageFloodFill(2, 5);
            int target = cmbRouteTarget.getSelectedIndex() >= 0 ? cmbRouteTarget.getSelectedIndex() + 1 : 9;
            service.previewShortestRoute(target);
            refreshAll();
            setToast(rep.message, SEM_WARN);
        });
        btnClearZone.addActionListener(e -> {
            service.clearAllOutages();
            int target = cmbRouteTarget.getSelectedIndex() >= 0 ? cmbRouteTarget.getSelectedIndex() + 1 : 9;
            service.previewShortestRoute(target);
            refreshAll();
            setToast(service.getLastStatusMessage(), ACCENT);
        });
        gridActions.add(btnDemoZone);
        gridActions.add(btnClearZone);

        RoundedPanel gridCard = buildCardContainer(
                "Peta mati lampu (8×8)",
                "Klik kotak mana saja untuk simulasi padam",
                gridActions,
                gridCanvas);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.67;
        gbc.insets = new Insets(0, 0, 0, 16);
        visualRow.add(mapCard, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.33;
        gbc.insets = new Insets(0, 0, 0, 0);
        visualRow.add(gridCard, gbc);

        // Bottom live operational strip (3 concise telemetry readouts, 76px tall)
        JPanel feedRow = new JPanel(new GridLayout(1, 3, 16, 0));
        feedRow.setOpaque(false);
        feedRow.setPreferredSize(new Dimension(0, 76));

        lblOverviewRoute = new JLabel("Belum ada rute dihitung");
        lblOverviewQueueNext = new JLabel("Antrean kosong");
        lblOverviewUndoTop = new JLabel("Belum ada riwayat aksi");

        feedRow.add(createInfoStrip("Rute tercepat saat ini", lblOverviewRoute, ACCENT));
        feedRow.add(createInfoStrip("Stasiun berikutnya di antrean", lblOverviewQueueNext, SEM_WARN));
        feedRow.add(createInfoStrip("Aksi terakhir (bisa di-Undo)", lblOverviewUndoTop, TEXT_MUTED));

        page.add(statRow, BorderLayout.NORTH);
        page.add(visualRow, BorderLayout.CENTER);
        page.add(feedRow, BorderLayout.SOUTH);
        return page;
    }

    private RoundedPanel createStatCard(String label, JLabel valueLabel, JLabel subLabel, Color figureColor) {
        RoundedPanel card = new RoundedPanel(12, BG_CARD, HAIRLINE);
        card.setLayout(new BorderLayout(0, 4));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        JLabel cap = new JLabel(label);
        cap.setFont(FONT_SMALL);
        cap.setForeground(TEXT_SECONDARY);

        valueLabel.setFont(FONT_KPI);
        valueLabel.setForeground(figureColor);

        subLabel.setFont(FONT_MONO_SMALL);
        subLabel.setForeground(TEXT_MUTED);

        card.add(cap, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(subLabel, BorderLayout.SOUTH);
        return card;
    }

    private RoundedPanel createInfoStrip(String caption, JLabel bodyLabel, Color dotColor) {
        RoundedPanel card = new RoundedPanel(12, BG_CARD, HAIRLINE);
        card.setLayout(new BorderLayout(0, 6));
        card.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel head = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        head.setOpaque(false);
        head.add(new StatusDot(dotColor, 6));
        JLabel cap = new JLabel(caption);
        cap.setFont(FONT_SMALL);
        cap.setForeground(TEXT_MUTED);
        head.add(cap);

        bodyLabel.setFont(FONT_MONO);
        bodyLabel.setForeground(TEXT_PRIMARY);

        card.add(head, BorderLayout.NORTH);
        card.add(bodyLabel, BorderLayout.CENTER);
        return card;
    }

    // ==================== View 2: Stations (Linked List P10) ====================

    private JPanel buildStationsView() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(BG_PAGE);
        page.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Toolbar row
        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel searchGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchGroup.setOpaque(false);
        RoundedTextField txtSearch = new RoundedTextField("Cari ID atau nama stasiun", 22);
        RoundedButton btnSearch = new RoundedButton("Cari", ButtonStyle.SECONDARY);
        RoundedButton btnAll = new RoundedButton("Tampil semua", ButtonStyle.GHOST);
        btnSearch.addActionListener(e -> populateStationsTable(txtSearch.getActualText()));
        txtSearch.addActionListener(e -> populateStationsTable(txtSearch.getActualText()));
        btnAll.addActionListener(e -> {
            txtSearch.clearField();
            populateStationsTable("");
        });
        searchGroup.add(txtSearch);
        searchGroup.add(btnSearch);
        searchGroup.add(btnAll);

        JPanel crudGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        crudGroup.setOpaque(false);
        RoundedButton btnEnqueue = new RoundedButton("Masukkan ke antrean", ButtonStyle.SECONDARY);
        RoundedButton btnDelete = new RoundedButton("Hapus", ButtonStyle.DANGER_SUBTLE);
        RoundedButton btnAdd = new RoundedButton("+ Stasiun baru", ButtonStyle.PRIMARY);
        btnEnqueue.setToolTipText("Masukkan stasiun yang dipilih ke antrean isi ulang (Queue)");
        btnDelete.setToolTipText("Hapus stasiun yang dipilih dari daftar");
        btnAdd.setToolTipText("Tambahkan stasiun SPBKLU baru ke daftar");

        btnEnqueue.addActionListener(e -> {
            int row = stationTable.getSelectedRow();
            if (row < 0) {
                setToast("Pilih satu baris stasiun terlebih dahulu", SEM_WARN);
                return;
            }
            String stId = (String) stationTableModel.getValueAt(row, 0);
            boolean ok = service.enqueueRestockRequest(stId, 0);
            refreshAll();
            setToast(service.getLastStatusMessage(), ok ? ACCENT : SEM_WARN);
        });
        btnDelete.addActionListener(e -> {
            int row = stationTable.getSelectedRow();
            if (row < 0) {
                setToast("Pilih stasiun yang ingin dihapus", SEM_WARN);
                return;
            }
            String stId = (String) stationTableModel.getValueAt(row, 0);
            service.deleteStation(stId);
            refreshAll();
            setToast(service.getLastStatusMessage(), TEXT_SECONDARY);
        });
        btnAdd.addActionListener(e -> showAddStationDialog());

        crudGroup.add(btnEnqueue);
        crudGroup.add(btnDelete);
        crudGroup.add(btnAdd);

        toolbar.add(searchGroup, BorderLayout.WEST);
        toolbar.add(crudGroup, BorderLayout.EAST);

        stationTableModel = new DefaultTableModel(
                new String[] { "ID", "Nama stasiun", "Koridor", "Stok", "Kapasitas", "Grid", "Status" }, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        stationTable = createStyledTable(stationTableModel, new int[] { 0, 3, 4, 5 }, new int[] { 3, 4 }, 6);
        stationTable.getColumnModel().getColumn(0).setPreferredWidth(90);
        stationTable.getColumnModel().getColumn(1).setPreferredWidth(280);

        RoundedPanel tableCard = buildCardContainer(
                "Daftar 20 stasiun SPBKLU",
                "Klik satu baris untuk memasukkan ke antrean atau menghapus (Linked List P10)",
                null,
                createDarkScrollPane(stationTable));

        page.add(toolbar, BorderLayout.NORTH);
        page.add(tableCard, BorderLayout.CENTER);
        return page;
    }

    // ==================== View 3: Operations (Queue + Circular List + Stack)
    // ====================

    private JPanel buildOperationsView() {
        JPanel page = new JPanel(new GridLayout(1, 3, 16, 0));
        page.setBackground(BG_PAGE);
        page.setBorder(new EmptyBorder(20, 24, 20, 24));

        queueTableModel = new DefaultTableModel(new String[] { "Tiket", "Stasiun", "Butuh", "Masuk" }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        techTableModel = new DefaultTableModel(new String[] { "ID", "Teknisi", "Tugas", "Status" }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        stackTableModel = new DefaultTableModel(new String[] { "Waktu", "Deskripsi aksi" }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        JTable qTable = createStyledTable(queueTableModel, new int[] { 0, 1, 2, 3 }, new int[] { 2 }, -1);
        JTable tTable = createStyledTable(techTableModel, new int[] { 0, 2 }, new int[] { 2 }, 3);
        JTable sTable = createStyledTable(stackTableModel, new int[] { 0 }, new int[] {}, -1);
        sTable.getColumnModel().getColumn(0).setPreferredWidth(76);
        sTable.getColumnModel().getColumn(0).setMaxWidth(84);

        page.add(buildCardContainer("Antrean isi ulang", "Yang lebih dulu kosong dilayani duluan (Queue FIFO)", null,
                createDarkScrollPane(qTable)));
        page.add(buildCardContainer("Giliran teknisi", "Teknisi bertugas bergantian otomatis (Circular List)", null,
                createDarkScrollPane(tTable)));
        page.add(buildCardContainer("Riwayat tindakan", "Aksi paling atas dibatalkan saat klik Undo (Stack LIFO)", null,
                createDarkScrollPane(sTable)));
        return page;
    }

    // ==================== View 4: Batteries (BST P14 + Recursion P09)
    // ====================

    private JPanel buildBatteriesView() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(BG_PAGE);
        page.setBorder(new EmptyBorder(20, 24, 20, 24));

        // Top BST & Recursion telemetry strip
        JPanel topWrap = new JPanel(new BorderLayout(0, 12));
        topWrap.setOpaque(false);

        JPanel statsStrip = new JPanel(new GridLayout(1, 4, 16, 0));
        statsStrip.setOpaque(false);
        statsStrip.setPreferredSize(new Dimension(0, 72));

        lblBstMin = new JLabel("-");
        lblBstMax = new JLabel("-");
        lblBstLowest = new JLabel("-");
        lblBstHeight = new JLabel("-");

        statsStrip.add(createInfoStrip("Nomor ID terkecil", lblBstMin, TEXT_MUTED));
        statsStrip.add(createInfoStrip("Nomor ID terbesar", lblBstMax, TEXT_MUTED));
        statsStrip.add(createInfoStrip("Baterai paling soak", lblBstLowest, SEM_DANGER));
        statsStrip.add(createInfoStrip("Kedalaman pohon BST", lblBstHeight, ACCENT));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBox.setOpaque(false);
        RoundedTextField txtId = new RoundedTextField("Cari nomor ID (mis. 112)", 18);
        RoundedButton btnFind = new RoundedButton("Cari baterai", ButtonStyle.SECONDARY);
        btnFind.setToolTipText("Cari baterai secara cepat menggunakan Binary Search Tree");
        btnFind.addActionListener(e -> searchBatteryById(txtId.getActualText()));
        txtId.addActionListener(e -> searchBatteryById(txtId.getActualText()));
        searchBox.add(txtId);
        searchBox.add(btnFind);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        RoundedButton btnService = new RoundedButton("Servis terpilih", ButtonStyle.SECONDARY);
        RoundedButton btnDel = new RoundedButton("Hapus terpilih", ButtonStyle.DANGER_SUBTLE);
        RoundedButton btnAdd = new RoundedButton("+ Tambah baterai", ButtonStyle.PRIMARY);
        btnService.setToolTipText("Servis / rekondisi baterai terpilih (SoH kembali 100%, siklus reset 0, bisa di-Undo)");
        btnDel.setToolTipText("Hapus unit baterai terpilih dari pohon BST (termasuk simpul 2 anak)");
        btnAdd.setToolTipText("Tambahkan unit baterai baru atau perbarui nilai SoH");
        btnService.addActionListener(e -> {
            int row = batteryTable.getSelectedRow();
            if (row < 0) {
                setToast("Pilih baris baterai yang ingin diservis terlebih dahulu", SEM_WARN);
                return;
            }
            int id = Integer.parseInt(batteryTableModel.getValueAt(row, 0).toString().replace("BAT-", ""));
            boolean ok = service.serviceBattery(id);
            refreshAll();
            setToast(service.getLastStatusMessage(), ok ? ACCENT : SEM_WARN);
        });
        btnDel.addActionListener(e -> {
            int row = batteryTable.getSelectedRow();
            if (row < 0) {
                setToast("Pilih unit baterai di tabel terlebih dahulu", SEM_WARN);
                return;
            }
            int id = Integer.parseInt(batteryTableModel.getValueAt(row, 0).toString().replace("BAT-", ""));
            service.deleteBattery(id);
            refreshAll();
            setToast(service.getLastStatusMessage(), TEXT_SECONDARY);
        });
        btnAdd.addActionListener(e -> showAddBatteryDialog());
        actions.add(btnService);
        actions.add(btnDel);
        actions.add(btnAdd);

        toolbar.add(searchBox, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);

        topWrap.add(statsStrip, BorderLayout.NORTH);
        topWrap.add(toolbar, BorderLayout.SOUTH);

        batteryTableModel = new DefaultTableModel(
                new String[] { "ID BST", "Kode serial", "Stasiun", "SoH", "Energi (kWh)", "Siklus", "Kondisi" }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        batteryTable = createStyledTable(batteryTableModel, new int[] { 0, 1, 2, 3, 4, 5 }, new int[] { 3, 4, 5 }, 6);

        RoundedPanel card = buildCardContainer(
                "Daftar unit baterai (otomatis terurut by ID)",
                "Disimpan di Binary Search Tree (P14) untuk pencarian cepat & audit kesehatan SoH",
                null,
                createDarkScrollPane(batteryTable));

        page.add(topWrap, BorderLayout.NORTH);
        page.add(card, BorderLayout.CENTER);
        return page;
    }

    private void searchBatteryById(String raw) {
        try {
            int id = Integer.parseInt(raw.trim());
            BatteryPack found = service.getBatteries().search(id);
            if (found != null) {
                setToast("Ditemukan (BST): " + found, ACCENT);
                // Sorot baris pada tabel
                for (int r = 0; r < batteryTableModel.getRowCount(); r++) {
                    if (("BAT-" + id).equals(batteryTableModel.getValueAt(r, 0))) {
                        batteryTable.setRowSelectionInterval(r, r);
                        batteryTable.scrollRectToVisible(batteryTable.getCellRect(r, 0, true));
                        break;
                    }
                }
            } else {
                setToast("Baterai BAT-" + id + " tidak ditemukan di BST", SEM_WARN);
            }
        } catch (NumberFormatException ex) {
            setToast("Masukkan ID angka valid (contoh: 112)", SEM_WARN);
        }
    }

    // ==================== View 5: Graph Analysis (P15) ====================

    private JPanel buildGraphView() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setBackground(BG_PAGE);
        page.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel metrics = new JPanel(new GridLayout(2, 2, 16, 12));
        metrics.setOpaque(false);
        metrics.setPreferredSize(new Dimension(0, 152));

        lblGraphRouteDetail = new JLabel("-");
        lblGraphIsolated = new JLabel("-");
        lblGraphBfs = new JLabel("-");
        lblGraphDfs = new JLabel("-");

        metrics.add(createInfoStrip("Rute tercepat aktif", lblGraphRouteDetail, ACCENT));
        metrics.add(createInfoStrip("Koridor terputus dari Gudang Pusat (0)", lblGraphIsolated, SEM_WARN));
        metrics.add(createInfoStrip("Penelusuran melebar (BFS dari 0)", lblGraphBfs, TEXT_MUTED));
        metrics.add(createInfoStrip("Penelusuran mendalam (DFS dari 0)", lblGraphDfs, TEXT_MUTED));

        roadsTableModel = new DefaultTableModel(
                new String[] { "Asal", "Tujuan", "Nama ruas jalan", "Waktu", "Status" }, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        roadsTable = createStyledTable(roadsTableModel, new int[] { 3 }, new int[] { 3 }, 4);

        JPanel roadBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        roadBtns.setOpaque(false);
        RoundedButton btnToggle = new RoundedButton("Tutup / buka jalan", ButtonStyle.SECONDARY);
        RoundedButton btnOpenAll = new RoundedButton("Buka semua", ButtonStyle.GHOST);
        btnToggle.setToolTipText("Tutup atau buka kembali ruas jalan yang dipilih di tabel");
        btnOpenAll.setToolTipText("Buka semua jalan yang tertutup");
        btnToggle.addActionListener(e -> {
            int row = roadsTable.getSelectedRow();
            if (row < 0) {
                setToast("Pilih satu ruas jalan pada tabel", SEM_WARN);
                return;
            }
            RoadEdge edge = service.getRoadGraph().getAllEdges()[row];
            service.toggleEdgeBlock(edge.from, edge.to);
            service.previewShortestRoute(9);
            refreshAll();
            setToast(service.getLastStatusMessage(), TEXT_SECONDARY);
        });
        btnOpenAll.addActionListener(e -> {
            service.clearAllOutages();
            service.previewShortestRoute(9);
            refreshAll();
            setToast(service.getLastStatusMessage(), ACCENT);
        });
        roadBtns.add(btnOpenAll);
        roadBtns.add(btnToggle);

        RoundedPanel tableCard = buildCardContainer(
                "Daftar 15 ruas jalan antar koridor",
                "Pilih satu baris lalu klik Tutup / buka jalan untuk melihat rute Dijkstra berubah",
                roadBtns,
                createDarkScrollPane(roadsTable));

        page.add(metrics, BorderLayout.NORTH);
        page.add(tableCard, BorderLayout.CENTER);
        return page;
    }

    // ==================== Helpers & Refresh ====================

    private void selectView(String viewKey, String title, String meta) {
        cardLayout.show(contentDeck, viewKey);
        lblPageTitle.setText(title);
        lblPageMeta.setText(meta);
        if (navButtons != null) {
            for (NavItemButton btn : navButtons) {
                btn.setActive(btn.viewKey.equals(viewKey));
            }
        }
    }

    private void setToast(String message, Color dotColor) {
        lblToastStatus.setText(message);
        lblToastDot.setColor(dotColor);
    }

    private void populateStationsTable(String keyword) {
        stationTableModel.setRowCount(0);
        SwapStation[] list = keyword.isEmpty()
                ? service.getStations().toArray()
                : service.getStations().searchByKeyword(keyword).toArray();
        for (SwapStation st : list) {
            String status = st.needsRestock(VoltSwapService.LOW_STOCK_THRESHOLD)
                    ? "Kritis"
                    : (st.isActive() ? "Aman" : "Nonaktif");
            stationTableModel.addRow(new Object[] {
                    st.getStationId(), st.getName(), "K" + st.getCorridorNodeId(),
                    st.getChargedCount(), st.getSlotCapacity(),
                    "(" + st.getGridRow() + "," + st.getGridCol() + ")", status
            });
        }
    }

    private void refreshAll() {
        // Hitung stasiun kritis
        int criticalStations = 0;
        for (SwapStation st : service.getStations().toArray()) {
            if (st.needsRestock(VoltSwapService.LOW_STOCK_THRESHOLD)) {
                criticalStations++;
            }
        }
        lblKpiStations.setText(String.valueOf(service.countActiveStations()));
        lblKpiStationsSub.setText(criticalStations + " stasiun stok < " + VoltSwapService.LOW_STOCK_THRESHOLD);

        lblKpiQueue.setText(String.valueOf(service.getRestockQueue().size()));
        lblKpiQueueSub.setText("dari kapasitas " + service.getRestockQueue().getCapacity() + " tiket");

        lblKpiEnergy.setText(String.format(Locale.US, "%.1f kWh", service.getTotalEffectiveEnergyKwh()));
        lblKpiEnergySub.setText("akumulasi " + service.getBatteries().size() + " baterai BST");

        int critBatt = service.getCriticalBatteryCount();
        lblKpiCritical.setText(String.valueOf(critBatt));
        lblKpiCritical.setForeground(critBatt > 0 ? SEM_DANGER : ACCENT_INK);
        lblKpiCriticalSub.setText("SoH di bawah " + VoltSwapService.CRITICAL_SOH_THRESHOLD + "%");

        // Sidebar active runner
        Technician next = service.getTechnicians().peekCurrent();
        if (next != null) {
            lblSidebarRunner.setText(next.getTechId() + " · " + next.getName().split(" ")[0]);
            lblSidebarRunnerSub.setText(next.getVehiclePlate() + " · " + next.getTotalAssignedTasks() + " tugas");
        } else {
            lblSidebarRunner.setText("Tidak ada teknisi");
            lblSidebarRunnerSub.setText("-");
        }

        // Sinkronkan pilihan dropdown tujuan rute
        CityRoadGraph g = service.getRoadGraph();
        if (cmbRouteTarget != null && cmbRouteTarget.getItemCount() == 0) {
            updatingRouteCombo = true;
            for (int v = 1; v < g.getVertexCount(); v++) {
                cmbRouteTarget.addItem("[" + v + "] " + g.getVertexName(v));
            }
            cmbRouteTarget.setSelectedIndex(g.getVertexCount() - 2); // default [9] Banjarbaru Pusat
            updatingRouteCombo = false;
        }

        // Overview info strips
        RouteResult lastRoute = service.getLastRouteResult();
        if (lastRoute != null && lastRoute.reachable) {
            lblOverviewRoute.setText(lastRoute.totalMinutes + " menit · " + formatCompactPath(lastRoute));
        } else if (lastRoute != null) {
            lblOverviewRoute.setText("Jalur terputus · koridor tidak terjangkau");
        } else {
            lblOverviewRoute.setText("Pilih tujuan di peta atau klik 2. Kirim teknisi");
        }

        RestockRequest headReq = service.getRestockQueue().peek();
        lblOverviewQueueNext.setText(headReq != null
                ? headReq.getStationId() + " · butuh " + headReq.getBatteriesNeeded() + " baterai"
                : "Kosong — klik '1. Cek stasiun kosong'");

        ActionLog topAction = service.getActionStack().peek();
        lblOverviewUndoTop.setText(topAction != null ? topAction.getDescription() : "Belum ada riwayat aksi");

        // Tables
        populateStationsTable("");

        queueTableModel.setRowCount(0);
        for (RestockRequest req : service.getRestockQueue().toArray()) {
            queueTableModel.addRow(new Object[] {
                    req.getRequestId(), req.getStationId(), req.getBatteriesNeeded(), req.getTimestampLabel()
            });
        }

        techTableModel.setRowCount(0);
        for (Technician t : service.getTechnicians().toArray()) {
            String status = (next != null && t.getTechId().equals(next.getTechId())) ? "Giliran aktif" : "Siaga";
            techTableModel.addRow(new Object[] {
                    t.getTechId(), t.getName(), t.getTotalAssignedTasks(), status
            });
        }

        stackTableModel.setRowCount(0);
        for (ActionLog log : service.getActionStack().toArray()) {
            stackTableModel.addRow(new Object[] { log.getTimestampLabel(), log.getDescription() });
        }

        batteryTableModel.setRowCount(0);
        for (BatteryPack bp : service.getBatteries().toInorderArray()) {
            batteryTableModel.addRow(new Object[] {
                    "BAT-" + bp.getBatteryId(),
                    bp.getSerialCode(),
                    bp.getStationId(),
                    bp.getSohPercent() + "%",
                    String.format(Locale.US, "%.2f", bp.effectiveEnergyKwh()),
                    bp.getCycleCount(),
                    bp.isCritical(VoltSwapService.CRITICAL_SOH_THRESHOLD) ? "Kritis" : "Sehat"
            });
        }

        // BST strip
        BatteryPack minBp = service.getBatteries().min();
        BatteryPack maxBp = service.getBatteries().max();
        BatteryPack lowBp = service.getBatteries().findLowestSoH();
        lblBstMin.setText(minBp != null ? "BAT-" + minBp.getBatteryId() + " (" + minBp.getSohPercent() + "%)" : "-");
        lblBstMax.setText(maxBp != null ? "BAT-" + maxBp.getBatteryId() + " (" + maxBp.getSohPercent() + "%)" : "-");
        lblBstLowest
                .setText(lowBp != null ? "BAT-" + lowBp.getBatteryId() + " · SoH " + lowBp.getSohPercent() + "%" : "-");
        lblBstHeight
                .setText(service.getBatteries().height() + " tingkat (" + service.getBatteries().size() + " simpul)");

        // Graph view
        int[] bfs = g.bfsOrder(VoltSwapService.HUB_VERTEX);
        int[] dfs = g.dfsOrder(VoltSwapService.HUB_VERTEX);
        int[] iso = g.findUnreachableVertices(VoltSwapService.HUB_VERTEX);
        lblGraphBfs.setText(intArrayToString(bfs));
        lblGraphDfs.setText(intArrayToString(dfs));
        lblGraphIsolated.setText(iso.length == 0 ? "Semua simpul terhubung" : "Terputus: " + intArrayToString(iso));
        lblGraphRouteDetail.setText(lastRoute != null
                ? (lastRoute.reachable ? formatShortPath(g, lastRoute) + " · " + lastRoute.totalMinutes + " mnt"
                        : "Tidak terjangkau")
                : "Belum dihitung");

        roadsTableModel.setRowCount(0);
        for (RoadEdge e : g.getAllEdges()) {
            boolean blocked = e.blocked || g.isVertexBlocked(e.from) || g.isVertexBlocked(e.to);
            roadsTableModel.addRow(new Object[] {
                    "[" + e.from + "] " + g.getVertexName(e.from),
                    "[" + e.to + "] " + g.getVertexName(e.to),
                    e.roadName,
                    e.travelMinutes + " mnt",
                    blocked ? "Ditutup" : "Aktif"
            });
        }

        graphCanvas.repaint();
        gridCanvas.repaint();
    }

    private String formatCompactPath(RouteResult res) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < res.pathVertices.length; i++) {
            if (i > 0) {
                sb.append(" → ");
            }
            sb.append(res.pathVertices[i]);
        }
        return sb.toString();
    }

    private String formatShortPath(CityRoadGraph g, RouteResult res) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < res.pathVertices.length; i++) {
            if (i > 0) {
                sb.append(" → ");
            }
            sb.append(res.pathVertices[i]);
        }
        if (res.pathVertices.length > 0) {
            int last = res.pathVertices[res.pathVertices.length - 1];
            sb.append(" (").append(g.getVertexName(last)).append(")");
        }
        return sb.toString();
    }

    private String intArrayToString(int[] arr) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(arr[i]);
        }
        return sb.append("]").toString();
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
                "ID Stasiun:", fId, "Nama stasiun:", fName, "Koridor graf (0-9):", fCorridor,
                "Stok penuh:", fStock, "Kapasitas slot:", fCap,
                "Grid baris (0-7):", fRow, "Grid kolom (0-7):", fCol
        };
        int res = JOptionPane.showConfirmDialog(this, fields, "Tambah stasiun SPBKLU",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res == JOptionPane.OK_OPTION) {
            try {
                SwapStation st = new SwapStation(
                        fId.getText().trim(), fName.getText().trim(),
                        Math.max(0, Math.min(9, Integer.parseInt(fCorridor.getText().trim()))),
                        Integer.parseInt(fStock.getText().trim()),
                        Integer.parseInt(fCap.getText().trim()),
                        Math.max(0, Math.min(7, Integer.parseInt(fRow.getText().trim()))),
                        Math.max(0, Math.min(7, Integer.parseInt(fCol.getText().trim()))),
                        true);
                boolean ok = service.addStation(st, false);
                refreshAll();
                setToast(service.getLastStatusMessage(), ok ? ACCENT : SEM_WARN);
            } catch (NumberFormatException ex) {
                setToast("Input angka stasiun tidak valid", SEM_DANGER);
            }
        }
    }

    private void showAddBatteryDialog() {
        JTextField fId = new JTextField("125");
        JTextField fSerial = new JTextField("VS-LFP-125");
        JTextField fStation = new JTextField("STN-001");
        JTextField fSoh = new JTextField("95");
        JTextField fKwh = new JTextField("2.40");
        JTextField fCycles = new JTextField("40");
        Object[] fields = {
                "ID angka (kunci BST):", fId, "Kode serial:", fSerial, "ID stasiun:", fStation,
                "SoH (0-100):", fSoh, "Kapasitas kWh:", fKwh, "Siklus charge:", fCycles
        };
        int res = JOptionPane.showConfirmDialog(this, fields, "Tambah / perbarui baterai",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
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
                setToast(service.getLastStatusMessage(), ACCENT);
            } catch (NumberFormatException ex) {
                setToast("Input angka baterai tidak valid", SEM_DANGER);
            }
        }
    }

    // ==================== Styled Card, Table & ScrollPane Builders
    // ====================

    private RoundedPanel buildCardContainer(String title, String subtitle, JComponent headerRight, JComponent body) {
        RoundedPanel card = new RoundedPanel(12, BG_CARD, HAIRLINE);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(FONT_SECTION);
        t.setForeground(TEXT_PRIMARY);
        titles.add(t);
        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel sub = new JLabel(subtitle);
            sub.setFont(FONT_SMALL);
            sub.setForeground(TEXT_MUTED);
            titles.add(Box.createVerticalStrut(2));
            titles.add(sub);
        }

        head.add(titles, BorderLayout.CENTER);
        if (headerRight != null) {
            head.add(headerRight, BorderLayout.EAST);
        }

        card.add(head, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JTable createStyledTable(DefaultTableModel model, int[] monoCols, int[] rightCols, int statusCol) {
        JTable table = new JTable(model);
        table.setBackground(BG_CARD);
        table.setForeground(TEXT_PRIMARY);
        table.setSelectionBackground(BG_RAISED);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setRowHeight(36);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(HAIRLINE);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setBorder(null);

        JTableHeader header = table.getTableHeader();
        header.setBackground(BG_CARD);
        header.setForeground(TEXT_MUTED);
        header.setFont(FONT_SMALL);
        header.setPreferredSize(new Dimension(0, 36));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, HAIRLINE_STRONG));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel,
                    boolean hasFocus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, row, col);
                l.setBackground(BG_CARD);
                l.setForeground(TEXT_MUTED);
                l.setFont(FONT_SMALL);
                l.setBorder(new EmptyBorder(0, 12, 0, 12));
                l.setHorizontalAlignment(containsInt(rightCols, col) ? SwingConstants.RIGHT : SwingConstants.LEFT);
                return l;
            }
        });

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel,
                    boolean hasFocus, int row, int col) {
                String text = val == null ? "" : val.toString();
                if (col == statusCol) {
                    return buildStatusCell(text, isSel);
                }
                JLabel l = (JLabel) super.getTableCellRendererComponent(tbl, text, isSel, hasFocus, row, col);
                l.setOpaque(true);
                l.setBackground(isSel ? BG_RAISED : BG_CARD);
                l.setForeground(containsInt(monoCols, col) ? TEXT_SECONDARY : TEXT_PRIMARY);
                l.setFont(containsInt(monoCols, col) ? FONT_MONO : FONT_BODY);
                l.setBorder(new EmptyBorder(0, 12, 0, 12));
                l.setHorizontalAlignment(containsInt(rightCols, col) ? SwingConstants.RIGHT : SwingConstants.LEFT);
                return l;
            }
        });

        return table;
    }

    private Component buildStatusCell(String status, boolean isSelected) {
        JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 10));
        cell.setOpaque(true);
        cell.setBackground(isSelected ? BG_RAISED : BG_CARD);
        cell.setBorder(new EmptyBorder(0, 8, 0, 8));

        Color dot = TEXT_MUTED;
        Color fg = TEXT_SECONDARY;
        if ("Aman".equals(status) || "Sehat".equals(status) || "Aktif".equals(status)
                || "Giliran aktif".equals(status)) {
            dot = ACCENT;
            fg = "Giliran aktif".equals(status) ? ACCENT_INK : TEXT_PRIMARY;
        } else if ("Kritis".equals(status) || "Ditutup".equals(status)) {
            dot = SEM_DANGER;
            fg = SEM_DANGER;
        } else if ("Nonaktif".equals(status)) {
            dot = SEM_WARN;
            fg = SEM_WARN;
        }

        cell.add(new StatusDot(dot, 7));
        JLabel lbl = new JLabel(status);
        lbl.setFont(FONT_SMALL);
        lbl.setForeground(fg);
        cell.add(lbl);
        return cell;
    }

    private boolean containsInt(int[] arr, int target) {
        for (int v : arr) {
            if (v == target) {
                return true;
            }
        }
        return false;
    }

    private JComboBox<String> createDarkComboBox() {
        JComboBox<String> combo = new JComboBox<>();
        combo.setFont(FONT_BODY);
        combo.setBackground(BG_RAISED);
        combo.setForeground(TEXT_PRIMARY);
        combo.setBorder(BorderFactory.createLineBorder(HAIRLINE_STRONG, 1));
        combo.setFocusable(false);
        combo.setPreferredSize(new Dimension(180, 34));
        return combo;
    }

    private JScrollPane createDarkScrollPane(JComponent view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(BG_CARD);
        sp.setBackground(BG_CARD);
        sp.getVerticalScrollBar().setUI(new SlimDarkScrollBarUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        sp.getHorizontalScrollBar().setUI(new SlimDarkScrollBarUI());
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 8));
        return sp;
    }

    // ==================== Hero Moment 1: Interactive Corridor Route Map
    // ====================

    private class GraphCanvasPanel extends JPanel {
        GraphCanvasPanel() {
            setBackground(BG_MAP);
            setOpaque(false);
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
            double bestDist = 28.0;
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
                service.previewShortestRoute(9);
                refreshAll();
                setToast(service.getLastStatusMessage(), TEXT_SECONDARY);
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Permukaan peta gelap dengan sudut 8px (nested radius = 12 - 4)
            g2.setColor(BG_MAP);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g2.setColor(HAIRLINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);

            // Dot-grid koordinat halus ala instrumen ruang kontrol (skala 24px)
            g2.setColor(new Color(237, 237, 237, 14));
            for (int gx = 24; gx < getWidth() - 12; gx += 24) {
                for (int gy = 24; gy < getHeight() - 24; gy += 24) {
                    g2.fillRect(gx, gy, 2, 2);
                }
            }

            CityRoadGraph graph = service.getRoadGraph();
            double sx = getWidth() / 840.0;
            double sy = getHeight() / 380.0;

            RouteResult route = service.getLastRouteResult();
            int[] isoArr = graph.findUnreachableVertices(VoltSwapService.HUB_VERTEX);
            boolean[] isIsolated = new boolean[graph.getVertexCount()];
            for (int v : isoArr) {
                isIsolated[v] = true;
            }

            // Pass 1: garis ruas jalan
            for (RoadEdge edge : graph.getAllEdges()) {
                int x1 = (int) Math.round(graph.getMapX(edge.from) * sx);
                int y1 = (int) Math.round(graph.getMapY(edge.from) * sy);
                int x2 = (int) Math.round(graph.getMapX(edge.to) * sx);
                int y2 = (int) Math.round(graph.getMapY(edge.to) * sy);

                boolean blocked = edge.blocked || graph.isVertexBlocked(edge.from) || graph.isVertexBlocked(edge.to);
                boolean onPath = isEdgeOnRoute(edge.from, edge.to, route);

                if (blocked) {
                    g2.setColor(new Color(229, 72, 77, 180));
                    g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                            1.0f, new float[] { 5f, 5f }, 0f));
                    g2.drawLine(x1, y1, x2, y2);
                } else if (onPath) {
                    // Jejak rute lembut + garis emerald tajam
                    g2.setColor(new Color(16, 185, 129, 48));
                    g2.setStroke(new BasicStroke(8.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(x1, y1, x2, y2);
                    g2.setColor(ACCENT);
                    g2.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(x1, y1, x2, y2);
                } else {
                    g2.setColor(new Color(0x38, 0x38, 0x3F));
                    g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawLine(x1, y1, x2, y2);
                }
            }

            // Pass 2: badge bobot waktu monospasi di atas garis
            g2.setFont(FONT_MONO_SMALL);
            FontMetrics fm = g2.getFontMetrics();
            for (RoadEdge edge : graph.getAllEdges()) {
                int x1 = (int) Math.round(graph.getMapX(edge.from) * sx);
                int y1 = (int) Math.round(graph.getMapY(edge.from) * sy);
                int x2 = (int) Math.round(graph.getMapX(edge.to) * sx);
                int y2 = (int) Math.round(graph.getMapY(edge.to) * sy);
                boolean blocked = edge.blocked || graph.isVertexBlocked(edge.from) || graph.isVertexBlocked(edge.to);
                boolean onPath = isEdgeOnRoute(edge.from, edge.to, route);

                int mx = (x1 + x2) / 2;
                int my = (y1 + y2) / 2;
                String wt = edge.travelMinutes + "m";
                int bw = fm.stringWidth(wt) + 10;

                if (onPath) {
                    g2.setColor(ACCENT);
                    g2.fillRoundRect(mx - bw / 2, my - 9, bw, 18, 6, 6);
                    g2.setColor(BG_SIDEBAR);
                } else if (blocked) {
                    g2.setColor(SEM_DANGER_BG);
                    g2.fillRoundRect(mx - bw / 2, my - 9, bw, 18, 6, 6);
                    g2.setColor(new Color(229, 72, 77, 140));
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawRoundRect(mx - bw / 2, my - 9, bw, 18, 6, 6);
                    g2.setColor(SEM_DANGER);
                } else {
                    g2.setColor(BG_CARD);
                    g2.fillRoundRect(mx - bw / 2, my - 9, bw, 18, 6, 6);
                    g2.setColor(HAIRLINE_STRONG);
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawRoundRect(mx - bw / 2, my - 9, bw, 18, 6, 6);
                    g2.setColor(TEXT_SECONDARY);
                }
                g2.drawString(wt, mx - fm.stringWidth(wt) / 2, my + 4);
            }

            // Pass 3: simpul koridor & label
            for (int v = 0; v < graph.getVertexCount(); v++) {
                int x = (int) Math.round(graph.getMapX(v) * sx);
                int y = (int) Math.round(graph.getMapY(v) * sy);
                boolean isHub = (v == VoltSwapService.HUB_VERTEX);
                boolean blocked = graph.isVertexBlocked(v);
                boolean onRoute = isVertexOnRoute(v, route);
                int r = isHub ? 16 : 13;

                if (isHub) {
                    g2.setColor(ACCENT_SOFT);
                    g2.fillOval(x - r - 5, y - r - 5, (r + 5) * 2, (r + 5) * 2);
                } else if (isIsolated[v] && !blocked) {
                    g2.setColor(new Color(229, 169, 59, 44));
                    g2.fillOval(x - r - 5, y - r - 5, (r + 5) * 2, (r + 5) * 2);
                }

                Color fill = blocked ? SEM_DANGER_BG : (isHub ? ACCENT : BG_RAISED);
                Color stroke = blocked ? SEM_DANGER
                        : (isHub || onRoute ? ACCENT : (isIsolated[v] ? SEM_WARN : new Color(0x52, 0x52, 0x5B)));
                Color textCol = isHub ? BG_SIDEBAR : (blocked ? SEM_DANGER : TEXT_PRIMARY);

                g2.setColor(fill);
                g2.fillOval(x - r, y - r, r * 2, r * 2);
                g2.setColor(stroke);
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawOval(x - r, y - r, r * 2, r * 2);

                g2.setFont(new Font("Consolas", Font.BOLD, 12));
                String idStr = String.valueOf(v);
                FontMetrics idFm = g2.getFontMetrics();
                g2.setColor(textCol);
                g2.drawString(idStr, x - idFm.stringWidth(idStr) / 2, y + 4);

                // Label nama koridor dengan latar tipis BG_MAP agar bersih
                String name = graph.getVertexName(v);
                g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                FontMetrics nfm = g2.getFontMetrics();
                int nw = nfm.stringWidth(name);
                boolean labelAbove = (v == 1 || v == 3 || v == 8);
                int ly = labelAbove ? (y - r - 7) : (y + r + 15);
                int lx = Math.max(12, Math.min(getWidth() - nw - 12, x - nw / 2));
                g2.setColor(new Color(0x15, 0x15, 0x17, 220));
                g2.fillRoundRect(lx - 4, ly - nfm.getAscent(), nw + 8, nfm.getHeight(), 4, 4);
                g2.setColor(blocked ? SEM_DANGER : (onRoute || isHub ? TEXT_PRIMARY : TEXT_SECONDARY));
                g2.drawString(name, lx, ly);
            }

            // Legenda ringkas di bawah dengan status dot kecil
            int ly = getHeight() - 12;
            int lx = 16;
            lx = drawLegendItem(g2, lx, ly, ACCENT, "Hub / Rute Dijkstra");
            lx = drawLegendItem(g2, lx + 16, ly, SEM_DANGER, "Koridor / ruas ditutup");
            drawLegendItem(g2, lx + 16, ly, SEM_WARN, "Terputus dari Hub");

            g2.dispose();
        }

        private int drawLegendItem(Graphics2D g2, int x, int baselineY, Color dotColor, String text) {
            g2.setColor(dotColor);
            g2.fillOval(x, baselineY - 7, 7, 7);
            g2.setFont(FONT_SMALL);
            g2.setColor(TEXT_MUTED);
            g2.drawString(text, x + 12, baselineY);
            return x + 12 + g2.getFontMetrics().stringWidth(text);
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

        private boolean isVertexOnRoute(int v, RouteResult route) {
            if (route == null || !route.reachable) {
                return false;
            }
            for (int node : route.pathVertices) {
                if (node == v) {
                    return true;
                }
            }
            return false;
        }
    }

    // ==================== Hero Moment 2: 8x8 Instrument Telemetry Grid
    // ====================

    private class GridCanvasPanel extends JPanel {
        GridCanvasPanel() {
            setBackground(BG_MAP);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int[][] grid = service.getCityGrid();
                    GridMetrics m = computeMetrics(grid.length, grid[0].length);
                    int c = (e.getX() - m.startX) / (m.cell + m.gap);
                    int r = (e.getY() - m.startY) / (m.cell + m.gap);
                    if (r >= 0 && r < grid.length && c >= 0 && c < grid[0].length) {
                        FloodZoneReport rep = service.triggerOutageFloodFill(r, c);
                        service.previewShortestRoute(9);
                        refreshAll();
                        setToast(rep.message, SEM_WARN);
                    }
                }
            });
        }

        private class GridMetrics {
            final int cell;
            final int gap;
            final int startX;
            final int startY;

            GridMetrics(int cell, int gap, int startX, int startY) {
                this.cell = cell;
                this.gap = gap;
                this.startX = startX;
                this.startY = startY;
            }
        }

        private GridMetrics computeMetrics(int rows, int cols) {
            int gap = 4;
            int availW = Math.max(120, getWidth() - 40);
            int availH = Math.max(120, getHeight() - 56);
            int cell = Math.max(18, Math.min((availW - gap * (cols - 1)) / cols,
                    (availH - gap * (rows - 1)) / rows));
            int totalW = cols * cell + (cols - 1) * gap;
            int totalH = rows * cell + (rows - 1) * gap;
            int startX = (getWidth() - totalW) / 2 + 6;
            int startY = (getHeight() - 24 - totalH) / 2 + 8;
            return new GridMetrics(cell, gap, startX, startY);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setColor(BG_MAP);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g2.setColor(HAIRLINE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);

            int[][] grid = service.getCityGrid();
            boolean[][] hl = service.getLastFloodHighlight();
            SwapStation[] allStations = service.getStations().toArray();
            int rows = grid.length;
            int cols = grid[0].length;
            GridMetrics m = computeMetrics(rows, cols);

            g2.setFont(FONT_MONO_SMALL);
            FontMetrics fm = g2.getFontMetrics();
            for (int c = 0; c < cols; c++) {
                String cs = String.valueOf(c);
                int cx = m.startX + c * (m.cell + m.gap) + (m.cell - fm.stringWidth(cs)) / 2;
                g2.setColor(TEXT_MUTED);
                g2.drawString(cs, cx, m.startY - 6);
            }

            for (int r = 0; r < rows; r++) {
                String rs = String.valueOf(r);
                int ry = m.startY + r * (m.cell + m.gap) + (m.cell + fm.getAscent()) / 2 - 2;
                g2.setColor(TEXT_MUTED);
                g2.drawString(rs, m.startX - 16, ry);

                for (int c = 0; c < cols; c++) {
                    int x = m.startX + c * (m.cell + m.gap);
                    int y = m.startY + r * (m.cell + m.gap);
                    boolean flooded = hl != null && hl[r][c];
                    boolean deficit = grid[r][c] == 1;

                    Color fill = flooded ? SEM_DANGER_BG : (deficit ? SEM_WARN_BG : new Color(0x20, 0x20, 0x24));
                    Color border = flooded ? SEM_DANGER : (deficit ? SEM_WARN : HAIRLINE);

                    g2.setColor(fill);
                    g2.fillRoundRect(x, y, m.cell, m.cell, 6, 6);
                    g2.setColor(border);
                    g2.setStroke(new BasicStroke(1.0f));
                    g2.drawRoundRect(x, y, m.cell, m.cell, 6, 6);

                    String label = null;
                    for (SwapStation st : allStations) {
                        if (st.getGridRow() == r && st.getGridCol() == c) {
                            label = "K" + st.getCorridorNodeId();
                            break;
                        }
                    }
                    if (label != null) {
                        g2.setFont(FONT_MONO_SMALL);
                        FontMetrics lfm = g2.getFontMetrics();
                        g2.setColor(flooded ? TEXT_PRIMARY : (deficit ? SEM_WARN : ACCENT_INK));
                        g2.drawString(label,
                                x + (m.cell - lfm.stringWidth(label)) / 2,
                                y + (m.cell + lfm.getAscent()) / 2 - 2);
                    }
                }
            }

            // Keterangan luas flood fill tenang di bawah
            g2.setFont(FONT_MONO_SMALL);
            g2.setColor(TEXT_MUTED);
            String caption = "K1–K9 = koridor  ·  Zona padam: " + service.getLastFloodAreaCount() + " kotak";
            g2.drawString(caption, 16, getHeight() - 12);

            g2.dispose();
        }
    }

    // ==================== Custom Flat Controls (Rounded, Hairline, Zero Slop)
    // ====================

    private enum ButtonStyle {
        PRIMARY, SECONDARY, GHOST, DANGER_SUBTLE
    }

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color fillColor;
        private final Color borderColor;

        RoundedPanel(int radius, Color fillColor, Color borderColor) {
            this.radius = radius;
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius * 2, radius * 2);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius * 2, radius * 2);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedButton extends JButton {
        private final ButtonStyle style;
        private boolean hovered = false;

        RoundedButton(String text, ButtonStyle style) {
            super(text);
            this.style = style;
            setFont(FONT_BODY_MEDIUM);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 14, 8, 14));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            int arc = 16; // radius 8px

            Color bg;
            Color fg;
            Color border = null;
            switch (style) {
                case PRIMARY -> {
                    bg = hovered ? Color.WHITE : TEXT_PRIMARY;
                    fg = BG_SIDEBAR;
                }
                case SECONDARY -> {
                    bg = hovered ? BG_HOVER : BG_RAISED;
                    fg = TEXT_PRIMARY;
                    border = HAIRLINE_STRONG;
                }
                case DANGER_SUBTLE -> {
                    bg = hovered ? SEM_DANGER_BG : BG_RAISED;
                    fg = SEM_DANGER;
                    border = hovered ? new Color(229, 72, 77, 110) : HAIRLINE_STRONG;
                }
                case GHOST -> {
                    bg = hovered ? BG_RAISED : new Color(0, 0, 0, 0);
                    fg = hovered ? TEXT_PRIMARY : TEXT_SECONDARY;
                }
                default -> {
                    bg = BG_RAISED;
                    fg = TEXT_PRIMARY;
                }
            }

            if (bg.getAlpha() > 0) {
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, w, h, arc, arc);
            }
            if (border != null) {
                g2.setColor(border);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
            }
            if (style == ButtonStyle.SECONDARY) {
                // Soft top hairline highlight on dark buttons (depth without glow)
                g2.setColor(new Color(255, 255, 255, 22));
                g2.drawLine(8, 1, w - 9, 1);
            }

            setForeground(fg);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedTextField extends JTextField {
        private final String placeholder;
        private boolean focused = false;

        RoundedTextField(String placeholder, int columns) {
            super(columns);
            this.placeholder = placeholder;
            setFont(FONT_BODY);
            setForeground(TEXT_PRIMARY);
            setCaretColor(TEXT_PRIMARY);
            setOpaque(false);
            setBorder(new EmptyBorder(8, 12, 8, 12));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });
        }

        String getActualText() {
            return getText().trim();
        }

        void clearField() {
            setText("");
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(BG_CARD);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g2.setColor(focused ? ACCENT : HAIRLINE_STRONG);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();

            super.paintComponent(g);

            if (getText().isEmpty() && !focused) {
                Graphics2D g3 = (Graphics2D) g.create();
                g3.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g3.setFont(FONT_BODY);
                g3.setColor(TEXT_MUTED);
                FontMetrics fm = g3.getFontMetrics();
                g3.drawString(placeholder, 12, (getHeight() + fm.getAscent()) / 2 - 2);
                g3.dispose();
            }
        }
    }

    private static class NavItemButton extends JButton {
        final String viewKey;
        private final IconType iconType;
        private boolean active = false;
        private boolean hovered = false;

        NavItemButton(String label, IconType iconType, String viewKey) {
            super(label);
            this.iconType = iconType;
            this.viewKey = viewKey;
            setFont(FONT_BODY);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(208, 36));
            setMaximumSize(new Dimension(220, 36));
            setBorder(new EmptyBorder(0, 36, 0, 12));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            setFont(active ? FONT_BODY_MEDIUM : FONT_BODY);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();

            if (active) {
                g2.setColor(BG_RAISED);
                g2.fillRoundRect(0, 0, w, h, 16, 16);
                g2.setColor(HAIRLINE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);
                // Garis aksen tipis di sisi kiri item aktif
                g2.setColor(ACCENT);
                g2.fillRoundRect(2, 9, 3, h - 18, 3, 3);
            } else if (hovered) {
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0, 0, w, h, 16, 16);
            }

            Color iconColor = active ? ACCENT_INK : TEXT_MUTED;
            drawVectorIcon(g2, iconType, 12, (h - 16) / 2, 16, iconColor);

            setForeground(active ? TEXT_PRIMARY : (hovered ? TEXT_PRIMARY : TEXT_SECONDARY));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class StatusDot extends JComponent {
        private Color color;
        private final int diameter;

        StatusDot(Color color, int diameter) {
            this.color = color;
            this.diameter = diameter;
            setPreferredSize(new Dimension(diameter + 2, diameter + 2));
            setOpaque(false);
        }

        void setColor(Color color) {
            this.color = color;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillOval(1, 1, diameter, diameter);
            g2.dispose();
        }
    }

    // ==================== Minimal 1.5px Vector Icon Set (No Emojis)
    // ====================

    private enum IconType {
        BOLT, MAP, STATION, QUEUE, BATTERY, GRAPH
    }

    private static class VectorIconLabel extends JComponent {
        private final IconType type;
        private final Color color;
        private final int size;

        VectorIconLabel(IconType type, Color color, int size) {
            this.type = type;
            this.color = color;
            this.size = size;
            setPreferredSize(new Dimension(size + 4, size + 4));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawVectorIcon(g2, type, 2, (getHeight() - size) / 2, size, color);
            g2.dispose();
        }
    }

    private static void drawVectorIcon(Graphics2D g2, IconType type, int x, int y, int s, Color color) {
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (type) {
            case BOLT -> {
                int[] px = { x + s * 6 / 10, x + s * 2 / 10, x + s * 5 / 10, x + s * 4 / 10, x + s * 8 / 10,
                        x + s * 5 / 10 };
                int[] py = { y + 1, y + s * 55 / 100, y + s * 55 / 100, y + s - 1, y + s * 45 / 100, y + s * 45 / 100 };
                g2.drawPolygon(px, py, px.length);
            }
            case MAP -> {
                g2.drawOval(x + 2, y + 2, 4, 4);
                g2.drawOval(x + s - 6, y + s - 6, 4, 4);
                g2.drawLine(x + 6, y + 4, x + s - 6, y + s - 4);
            }
            case STATION -> {
                g2.drawRoundRect(x + 2, y + 2, s - 4, s - 4, 3, 3);
                g2.drawLine(x + 5, y + s / 2, x + s - 5, y + s / 2);
                g2.drawLine(x + 5, y + s / 2 + 3, x + s - 7, y + s / 2 + 3);
            }
            case QUEUE -> {
                g2.drawLine(x + 2, y + 4, x + s - 2, y + 4);
                g2.drawLine(x + 2, y + s / 2, x + s - 2, y + s / 2);
                g2.drawLine(x + 2, y + s - 4, x + s - 6, y + s - 4);
            }
            case BATTERY -> {
                g2.drawRoundRect(x + 1, y + 4, s - 5, s - 8, 3, 3);
                g2.drawLine(x + s - 2, y + 6, x + s - 2, y + s - 6);
                g2.drawLine(x + 5, y + s / 2, x + s - 8, y + s / 2);
            }
            case GRAPH -> {
                g2.drawOval(x + 2, y + s - 6, 4, 4);
                g2.drawOval(x + s / 2 - 2, y + 2, 4, 4);
                g2.drawOval(x + s - 6, y + s - 6, 4, 4);
                g2.drawLine(x + 5, y + s - 6, x + s / 2 - 1, y + 6);
                g2.drawLine(x + s / 2 + 1, y + 6, x + s - 5, y + s - 6);
            }
        }
    }

    private static class SlimDarkScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(0x38, 0x38, 0x3F);
            trackColor = BG_CARD;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton btn = new JButton();
            btn.setPreferredSize(new Dimension(0, 0));
            return btn;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            g.setColor(BG_CARD);
            g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging ? TEXT_MUTED : new Color(0x36, 0x36, 0x3D));
            g2.fill(new RoundRectangle2D.Double(
                    thumbBounds.x + 1, thumbBounds.y + 1,
                    thumbBounds.width - 2, thumbBounds.height - 2, 6, 6));
            g2.dispose();
        }
    }
}
