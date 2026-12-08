package ui;

import connect.PhienDangNhap;
import dao.BanHangDAO;
import dao.KhachHangDAO;
import dao.KhuyenMai_DAO;
import dao.SanPhamDAO;
import entity.KhachHang;
import entity.KhuyenMai;
import entity.HangThanhVien;
import entity.SanPham;
import service.ReportService;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

public class PNL_BanHang extends JPanel {
    private Color bgMain = new Color(245, 247, 250);
    private Color bgWhite = Color.WHITE;
    private Color textDark = new Color(30, 30, 30);
    private Color textGray = new Color(130, 130, 130);
    private Color colorBlue = new Color(37, 99, 235);
    private Color bgHover = new Color(239, 246, 255);
    
    private JPanel pnlCustCenter;
    
    // --- Các hành động (Callbacks) chuyển màn hình ---
    private Runnable invoiceAction;
    private Runnable addCustomerAction = () -> JOptionPane.showMessageDialog(this, "Chuyển sang tab Khách Hàng để thêm mới.");

    // --- Biến Khách Hàng ---
    private JTextField txtSearchCust;
    private JPanel pnlCustSelected;
    private JLabel lblAvatar, lblCustName, lblCustID, lblPhone, lblEmail, lblPointsVal, lblBadgeDiamond;
    private JRadioButton radVangLai;
    private JButton btnClearCust;
    private JPopupMenu popupSearch;
    private JList<KhachHang> listSearch;
    private DefaultListModel<KhachHang> listModel;
    private KhachHangDAO khachHangDAO;
    private KhachHang currentKhachHang = null; 
    private final String PLACEHOLDER = " Tìm theo tên, SĐT, mã khách hàng...";

    // --- Biến Sản Phẩm & Bảng ---
    private JTextField txtUnifiedSearch;
    private JPopupMenu popupProductSearch;
    private JList<SanPham> listProductSearch;
    private DefaultListModel<SanPham> listProductModel;
    private SanPhamDAO sanPhamDAO;
    private DefaultTableModel tableModel;
    private JTable table;
    private JButton btnClearAllProducts;
    private final String PRODUCT_PLACEHOLDER = " Quét mã vạch hoặc tìm theo tên sản phẩm / mã SKU...";

    // --- Hỗ trợ quét mã vạch toàn cục khi không focus vào ô nhập ---
    private final StringBuilder barcodeBuffer = new StringBuilder();
    private long lastBarcodeKeyTime = 0;
    private KeyEventDispatcher barcodeDispatcher;

    // --- Biến Tóm tắt thanh toán ---
    private JLabel lblTamTinhVal;
    private JLabel lblKhuyenMaiKey;
    private JLabel lblKhuyenMaiVal;
    private JLabel lblUuDaiHangKey;
    private JLabel lblUuDaiHangVal;
    private JLabel lblTotalVal;

    // --- Biến Giao hàng & Thanh toán ---
    private JCheckBox chkDelivery;
    private JTextField txtAddress;
    
 // --- Biến CardLayout & Trang Thanh Toán ---
    private CardLayout mainCardLayout = new CardLayout();
    private JPanel pnlManHinhBanHang;
    private JPanel pnlManHinhThanhToan;
    private JLabel lblInvCode;

    private CardLayout tabPayLayout = new CardLayout();
    private JPanel pnlTabPayContent;
    private TabButton tabTienMat, tabChuyenKhoan, tabTraGop;
    private String phuongThucDangChon = "Tiền mặt";

    private static final String BANK_BIN = "970422";
    private static final String BANK_NAME = "MB Bank (970422)";
    private static final String BANK_ACCOUNT_NO = "0361112233";
    private static final String BANK_ACCOUNT_NAME = "ĐIỆN MÁY GIA THÀNH";
    private static final String FALLBACK_QR_RESOURCE = "/image/qr_chuyenkhoan.png";

    private JLabel lblTTMaHDVal, lblTTNgayLapVal, lblTTNhanVienVal, lblTTKhachHangVal;
    private JPanel pnlTTGiaoHangRow;
    private JLabel lblTTGiaoHangVal;
    private JLabel lblTTTamTinhVal;
    private JLabel lblTTKhuyenMaiKey, lblTTKhuyenMaiVal;
    private JLabel lblTTUuDaiHangKey, lblTTUuDaiHangVal;
    private JLabel lblTTTran70Note;
    private JLabel lblTTTongTien;
    private JTextField txtTienKhachDua, txtGhiChuThuNgan, txtTraTruoc;
    private JLabel lblTienThua, lblCKSoTien, lblCKNoiDung, lblQRCode, lblQRStatus, lblConLai, lblGopMoiThang;
    private final AtomicInteger qrRequestSeq = new AtomicInteger(0);
    private JCheckBox chkDaNhanCK, chkInHoaDon;
    private JComboBox<String> cboDoiTac, cboKyHan;

    private long tamTinhHienTai = 0;
    private long khuyenMaiHienTai = 0;
    private long tongThanhToanHienTai = 0;

    // --- DAO bán hàng, khuyến mãi, cache & tồn kho ---
    private final BanHangDAO banHangDAO = new BanHangDAO();
    private final KhuyenMai_DAO khuyenMaiDAO = new KhuyenMai_DAO();
    private List<KhachHang> dsKhachHangCache = new ArrayList<>();
    private List<SanPham> dsSanPhamCache = new ArrayList<>();
    private List<KhuyenMai> dsKhuyenMaiHieuLuc = new ArrayList<>();
    private final Map<String, Integer> tonKhoMap = new HashMap<>();
    private final Map<String, String> danhMucSPMap = new HashMap<>();

    private JLabel lblInvDate;
    private JLabel lblInvStaff;
    private KhuyenMai currentKhuyenMai = null;

    // Chi tiết 2 nguồn giảm giá đang được áp dụng tự động
    private long giamTuKMHienTai = 0;
    private String moTaKMHienTai = "";
    private long giamTuHangHienTai = 0;
    private String moTaHangHienTai = "";
    private boolean coGioiHan70 = false;

    // Lấy nhân viên lập hóa đơn trực tiếp từ PhienDangNhap
    private String maNVHienTai = PhienDangNhap.getMaNV();
    private String tenNVHienTai = PhienDangNhap.getHoTen();
    
    public PNL_BanHang(Runnable invoiceAction, Runnable addCustomerAction) {
        this();
        if(invoiceAction != null) this.invoiceAction = invoiceAction;
        if(addCustomerAction != null) this.addCustomerAction = addCustomerAction;
    }
    
    public PNL_BanHang(Runnable invoiceAction) {
        this(invoiceAction, null);
    }

    class RoundedPanel extends JPanel {
        private int cornerRadius;
        public RoundedPanel(int radius, Color bgColor) {
            this.cornerRadius = radius;
            setBackground(bgColor);
            setOpaque(false);
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    class QuantityRenderer extends JPanel implements TableCellRenderer {
        private JButton btnMinus = new JButton("-");
        private JTextField txtQty = new JTextField("1");
        private JButton btnPlus = new JButton("+");
        public QuantityRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 4, 10));
            setOpaque(true);
            setBackground(Color.WHITE);
            btnMinus.setPreferredSize(new Dimension(24, 24));
            btnPlus.setPreferredSize(new Dimension(24, 24));
            txtQty.setPreferredSize(new Dimension(30, 24));
            txtQty.setHorizontalAlignment(JTextField.CENTER);
            txtQty.setFont(new Font("Segoe UI", Font.BOLD, 11));
            for (JButton b : new JButton[]{btnMinus, btnPlus}) {
                b.setFocusPainted(false);
                b.setBackground(new Color(248, 250, 252));
                b.setForeground(colorBlue);
                b.setBorder(BorderFactory.createLineBorder(new Color(220, 220, 220)));
                b.setFont(new Font("Segoe UI", Font.BOLD, 12));
                b.setCursor(new Cursor(Cursor.HAND_CURSOR));
            }
            add(btnMinus); add(txtQty); add(btnPlus);
        }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            if (value != null) txtQty.setText(value.toString());
            setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    class ActionRenderer extends JPanel implements TableCellRenderer {
        private JLabel lblDelete;
        public ActionRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 0, 15));
            setOpaque(true);
            lblDelete = new JLabel();
            lblDelete.setCursor(new Cursor(Cursor.HAND_CURSOR));
            try {
                java.net.URL url = getClass().getResource("/icon/ic_xoa.png");
                if (url != null) {
                    Image img = new ImageIcon(url).getImage().getScaledInstance(16, 16, Image.SCALE_SMOOTH);
                    lblDelete.setIcon(new ImageIcon(img));
                } else {
                    lblDelete.setText("❌"); 
                }
            } catch(Exception e) {}
            add(lblDelete);
        }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    public PNL_BanHang() {
        khachHangDAO = new KhachHangDAO(); 
        sanPhamDAO = new SanPhamDAO();
        setLayout(mainCardLayout);
        setBackground(bgMain);

        pnlManHinhBanHang = new JPanel(new BorderLayout(15, 0));
        pnlManHinhBanHang.setBackground(bgMain);
        pnlManHinhBanHang.setBorder(new EmptyBorder(15, 20, 15, 20));

        // =========================================================================
        // PHẦN BÊN TRÁI: KHU VỰC TÌM KIẾM, KHÁCH HÀNG VÀ BẢNG SẢN PHẨM
        // =========================================================================
        JPanel pnlLeft = new JPanel();
        pnlLeft.setLayout(new BoxLayout(pnlLeft, BoxLayout.Y_AXIS));
        pnlLeft.setOpaque(false);

        RoundedPanel pnlCustomer = new RoundedPanel(12, bgWhite);
        pnlCustomer.setLayout(new BorderLayout(0, 10));
        pnlCustomer.setBorder(new EmptyBorder(15, 15, 15, 15));

        JPanel pnlCustTop = new JPanel(new BorderLayout());
        pnlCustTop.setOpaque(false);
        JLabel lblCustTitle = new JLabel("Thông tin khách hàng");
        lblCustTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblCustTitle.setForeground(textDark);

        JPanel pnlCustActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlCustActions.setOpaque(false);
        
        radVangLai = new JRadioButton("Khách hàng vãng lai");
        radVangLai.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        radVangLai.setOpaque(false);
        radVangLai.setFocusPainted(false);

        JButton btnAddCust = new JButton(" Đăng ký khách hàng mới");
        try {
            java.net.URL addURL = getClass().getResource("/icon/ic_them.png"); 
            if (addURL != null) {
                Image imgAdd = new ImageIcon(addURL).getImage().getScaledInstance(16, 16, Image.SCALE_SMOOTH);
                btnAddCust.setIcon(new ImageIcon(imgAdd));
            }
        } catch (Exception e) {}
        btnAddCust.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnAddCust.setBackground(colorBlue);
        btnAddCust.setForeground(Color.WHITE);
        btnAddCust.setFocusPainted(false);
        btnAddCust.setBorderPainted(false);
        
        btnAddCust.addActionListener(e -> addCustomerAction.run());

        pnlCustActions.add(radVangLai);
        pnlCustActions.add(btnAddCust);
        pnlCustTop.add(lblCustTitle, BorderLayout.WEST);
        pnlCustTop.add(pnlCustActions, BorderLayout.EAST);
        pnlCustomer.add(pnlCustTop, BorderLayout.NORTH);

        JPanel pnlCustSearch = new JPanel(new BorderLayout(5, 0));
        pnlCustSearch.setBackground(Color.WHITE);
        pnlCustSearch.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(210, 210, 210)),
            new EmptyBorder(0, 10, 0, 10)
        ));
        
        JLabel lblSearchCustIcon = new JLabel("🔍");
        txtSearchCust = new JTextField(PLACEHOLDER);
        txtSearchCust.setBorder(null);
        txtSearchCust.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtSearchCust.setForeground(Color.GRAY);
        pnlCustSearch.add(lblSearchCustIcon, BorderLayout.WEST);
        pnlCustSearch.add(txtSearchCust, BorderLayout.CENTER);
        pnlCustSearch.setPreferredSize(new Dimension(0, 36));

        pnlCustCenter = new JPanel(new BorderLayout(0, 10));
        pnlCustCenter.setOpaque(false);
        pnlCustCenter.setBorder(new EmptyBorder(10, 0, 0, 0));
        pnlCustCenter.add(pnlCustSearch, BorderLayout.NORTH);

        pnlCustSelected = new JPanel(new BorderLayout());
        pnlCustSelected.setBackground(new Color(248, 250, 252));
        pnlCustSelected.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(230, 230, 230)),
            new EmptyBorder(10, 15, 10, 15)
        ));
        pnlCustSelected.setVisible(false);

        JPanel pnlCustInfoLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        pnlCustInfoLeft.setOpaque(false);
        lblAvatar = new JLabel("?", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lblAvatar.setPreferredSize(new Dimension(40, 40));
        lblAvatar.setOpaque(false); 
        lblAvatar.setBackground(new Color(253, 230, 238));
        lblAvatar.setForeground(new Color(219, 39, 119));
        lblAvatar.setFont(new Font("Segoe UI", Font.BOLD, 14));

        JPanel pnlCustDetails = new JPanel(new GridLayout(2, 1, 0, 2));
        pnlCustDetails.setOpaque(false);
        lblCustName = new JLabel("");
        lblCustName.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblCustID = new JLabel("");
        lblCustID.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblCustID.setForeground(textGray);
        pnlCustDetails.add(lblCustName);
        pnlCustDetails.add(lblCustID);

        pnlCustInfoLeft.add(lblAvatar);
        pnlCustInfoLeft.add(pnlCustDetails);

        JPanel pnlCustInfoCenter = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 5));
        pnlCustInfoCenter.setOpaque(false);
        JPanel pnlContact = new JPanel(new GridLayout(2, 1, 0, 2));
        pnlContact.setOpaque(false);
        lblPhone = new JLabel("");
        lblEmail = new JLabel("");
        lblPhone.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblEmail.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        pnlContact.add(lblPhone);
        pnlContact.add(lblEmail);
        pnlCustInfoCenter.add(pnlContact);

        JPanel pnlCustInfoRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));
        pnlCustInfoRight.setOpaque(false);
        lblBadgeDiamond = new JLabel("");
        
        JPanel pnlPoints = new JPanel(new GridLayout(2, 1, 0, 2));
        pnlPoints.setOpaque(false);
        lblPointsVal = new JLabel("0 đ");
        lblPointsVal.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblPointsVal.setForeground(colorBlue);
        JLabel lblPointsLabel = new JLabel("Chi tiêu tích lũy");
        lblPointsLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lblPointsLabel.setForeground(textGray);
        pnlPoints.add(lblPointsVal);
        pnlPoints.add(lblPointsLabel);

        btnClearCust = new JButton("✕");
        btnClearCust.setBorderPainted(false);
        btnClearCust.setContentAreaFilled(false);
        btnClearCust.setForeground(textGray);
        btnClearCust.setCursor(new Cursor(Cursor.HAND_CURSOR));

        pnlCustInfoRight.add(lblBadgeDiamond);
        pnlCustInfoRight.add(pnlPoints);
        pnlCustInfoRight.add(btnClearCust);

        pnlCustSelected.add(pnlCustInfoLeft, BorderLayout.WEST);
        pnlCustSelected.add(pnlCustInfoCenter, BorderLayout.CENTER);
        pnlCustSelected.add(pnlCustInfoRight, BorderLayout.EAST);
        
        pnlCustCenter.add(pnlCustSelected, BorderLayout.SOUTH);
        pnlCustomer.add(pnlCustCenter, BorderLayout.CENTER);
        
        pnlCustomer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        pnlLeft.add(pnlCustomer);
        pnlLeft.add(Box.createVerticalStrut(12));

        // KHUNG SẢN PHẨM TRONG HÓA ĐƠN
        RoundedPanel pnlProductSection = new RoundedPanel(12, bgWhite);
        pnlProductSection.setLayout(new BorderLayout(0, 12));
        pnlProductSection.setBorder(new EmptyBorder(15, 15, 15, 15));

        JPanel pnlProductHeader = new JPanel(new BorderLayout());
        pnlProductHeader.setOpaque(false);

        JLabel lblSectionTitle = new JLabel("Sản phẩm trong hóa đơn");
        lblSectionTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblSectionTitle.setForeground(textDark);

        btnClearAllProducts = new JButton(" Xóa tất cả");
        try {
            java.net.URL delUrl = getClass().getResource("/icon/ic_xoa.png");
            if (delUrl != null) {
                Image imgDel = new ImageIcon(delUrl).getImage().getScaledInstance(14, 14, Image.SCALE_SMOOTH);
                btnClearAllProducts.setIcon(new ImageIcon(imgDel));
            }
        } catch (Exception ignored) {}
        Color redBg = new Color(254, 242, 242);
        Color redText = new Color(220, 38, 38);
        Color redBorder = new Color(254, 202, 202);
        btnClearAllProducts.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        btnClearAllProducts.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnClearAllProducts.setBackground(redBg);
        btnClearAllProducts.setForeground(redText);
        btnClearAllProducts.setOpaque(true);
        btnClearAllProducts.setFocusPainted(false);
        btnClearAllProducts.setRolloverEnabled(false);
        btnClearAllProducts.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(redBorder, 1),
                new EmptyBorder(5, 12, 5, 12)
        ));
        btnClearAllProducts.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnClearAllProducts.setToolTipText("Xóa toàn bộ sản phẩm đã thêm trong hóa đơn");
        btnClearAllProducts.setEnabled(false);
        btnClearAllProducts.addActionListener(e -> xoaTatCaSanPham());

        pnlProductHeader.add(lblSectionTitle, BorderLayout.WEST);
        pnlProductHeader.add(btnClearAllProducts, BorderLayout.EAST);
        pnlProductSection.add(pnlProductHeader, BorderLayout.NORTH);

        JPanel pnlProductInner = new JPanel(new BorderLayout(0, 12));
        pnlProductInner.setOpaque(false);

        JPanel pnlUnifiedSearch = new JPanel(new BorderLayout(10, 0));
        pnlUnifiedSearch.setBackground(Color.WHITE);
        pnlUnifiedSearch.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(210, 210, 210)),
            new EmptyBorder(0, 10, 0, 5)
        ));
        
        JLabel lblSearchIcon = new JLabel("🔍"); 
        txtUnifiedSearch = new JTextField(PRODUCT_PLACEHOLDER);
        txtUnifiedSearch.setBorder(null);
        txtUnifiedSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtUnifiedSearch.setForeground(Color.GRAY);

        JPanel pnlSearchActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        pnlSearchActions.setOpaque(false);
        
        JButton btnBarcode = new JButton("🎫");
        btnBarcode.setToolTipText("Nhấn để đưa con trỏ vào ô quét mã vạch (hoặc quét trực tiếp)");
        btnBarcode.setContentAreaFilled(false);
        btnBarcode.setBorderPainted(false);
        btnBarcode.setFocusPainted(false);
        btnBarcode.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnBarcode.setPreferredSize(new Dimension(32, 32));
        btnBarcode.addActionListener(e -> {
            txtUnifiedSearch.requestFocusInWindow();
            if (!txtUnifiedSearch.getText().equals(PRODUCT_PLACEHOLDER)) {
                txtUnifiedSearch.selectAll();
            }
        });
        pnlSearchActions.add(btnBarcode);

        pnlUnifiedSearch.add(lblSearchIcon, BorderLayout.WEST);
        pnlUnifiedSearch.add(txtUnifiedSearch, BorderLayout.CENTER);
        pnlUnifiedSearch.add(pnlSearchActions, BorderLayout.EAST);
        pnlUnifiedSearch.setPreferredSize(new Dimension(0, 40));

        JPanel pnlTableAndSearchWrap = new JPanel(new BorderLayout(0, 12));
        pnlTableAndSearchWrap.setOpaque(false);
        pnlTableAndSearchWrap.add(pnlUnifiedSearch, BorderLayout.NORTH);

        String[] columns = {"STT", "Sản phẩm", "SKU", "Đơn giá", "Số lượng", "Thành tiền", "Xóa"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        table = new JTable(tableModel);
        table.setRowHeight(52);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(240, 240, 240));
        table.setSelectionBackground(bgHover);
        table.setSelectionForeground(textDark);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 11)); 

        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                label.setBackground(new Color(248, 250, 252));
                label.setForeground(textGray);
                label.setFont(new Font("Segoe UI", Font.BOLD, 10));
                label.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
                if (column == 3 || column == 5) label.setHorizontalAlignment(SwingConstants.RIGHT);
                else if(column == 0 || column == 4 || column == 6) label.setHorizontalAlignment(SwingConstants.CENTER);
                else label.setHorizontalAlignment(SwingConstants.LEFT);
                return label;
            }
        });
        table.getTableHeader().setPreferredSize(new Dimension(0, 36));
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(230, 230, 230)));
        table.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);
        table.getColumnModel().getColumn(5).setCellRenderer(rightRenderer);
        
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);

        table.getColumnModel().getColumn(0).setPreferredWidth(30);
        table.getColumnModel().getColumn(1).setPreferredWidth(210);
        table.getColumnModel().getColumn(2).setPreferredWidth(70);
        table.getColumnModel().getColumn(3).setPreferredWidth(85);
        table.getColumnModel().getColumn(4).setPreferredWidth(95);
        table.getColumnModel().getColumn(5).setPreferredWidth(85);
        table.getColumnModel().getColumn(6).setPreferredWidth(40);

        table.getColumnModel().getColumn(4).setCellRenderer(new QuantityRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(new ActionRenderer());

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(230, 230, 230), 1));
        scrollPane.getViewport().setBackground(bgWhite);
        pnlTableAndSearchWrap.add(scrollPane, BorderLayout.CENTER);

        pnlProductInner.add(pnlTableAndSearchWrap, BorderLayout.CENTER);
        pnlProductSection.add(pnlProductInner, BorderLayout.CENTER);

        pnlLeft.add(pnlProductSection);
        
        JScrollPane scrollLeftArea = new JScrollPane(pnlLeft);
        scrollLeftArea.setBorder(BorderFactory.createEmptyBorder());
        scrollLeftArea.getViewport().setBackground(bgMain);
        pnlManHinhBanHang.add(scrollLeftArea, BorderLayout.CENTER);

        // =========================================================================
        // PHẦN BÊN PHẢI: THÔNG TIN HÓA ĐƠN VÀ TÓM TẮT
        // =========================================================================
        JPanel pnlRight = new JPanel(new BorderLayout(0, 12));
        pnlRight.setPreferredSize(new Dimension(310, 0));
        pnlRight.setOpaque(false);

        JPanel pnlRightTopContent = new JPanel();
        pnlRightTopContent.setLayout(new BoxLayout(pnlRightTopContent, BoxLayout.Y_AXIS));
        pnlRightTopContent.setOpaque(false);

        RoundedPanel pnlInvoiceInfo = new RoundedPanel(12, bgWhite);
        pnlInvoiceInfo.setLayout(new GridLayout(4, 1, 0, 4));
        pnlInvoiceInfo.setBorder(new EmptyBorder(12, 15, 12, 15));
        pnlInvoiceInfo.setMaximumSize(new Dimension(310, 135));

        JLabel lblInvTitle = new JLabel("Thông tin hóa đơn");
        lblInvTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblInvTitle.setForeground(textDark);
        
        JPanel pnlInvRow1 = new JPanel(new BorderLayout());
        pnlInvRow1.setOpaque(false);
        pnlInvRow1.add(new JLabel("Mã hóa đơn"), BorderLayout.WEST);
        lblInvCode = new JLabel(banHangDAO.phatSinhMaHoaDonMoi());
        lblInvCode.setFont(new Font("Segoe UI", Font.BOLD, 12));
        pnlInvRow1.add(lblInvCode, BorderLayout.EAST);

        JPanel pnlInvRow2 = new JPanel(new BorderLayout());
        pnlInvRow2.setOpaque(false);
        pnlInvRow2.add(new JLabel("Ngày lập"), BorderLayout.WEST);
        lblInvDate = new JLabel(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        pnlInvRow2.add(lblInvDate, BorderLayout.EAST);

        JPanel pnlInvRow3 = new JPanel(new BorderLayout());
        pnlInvRow3.setOpaque(false);
        pnlInvRow3.add(new JLabel("Nhân viên lập"), BorderLayout.WEST);
        lblInvStaff = new JLabel(tenNVHienTai);
        pnlInvRow3.add(lblInvStaff, BorderLayout.EAST);

        for (JPanel row : new JPanel[]{pnlInvRow1, pnlInvRow2, pnlInvRow3}) {
            for (Component c : row.getComponents()) {
                if (c instanceof JLabel && c != lblInvCode) {
                    ((JLabel) c).setFont(new Font("Segoe UI", Font.PLAIN, 12));
                    ((JLabel) c).setForeground(textGray);
                }
            }
        }
        
        pnlInvoiceInfo.add(lblInvTitle);
        pnlInvoiceInfo.add(pnlInvRow1);
        pnlInvoiceInfo.add(pnlInvRow2);
        pnlInvoiceInfo.add(pnlInvRow3);
        pnlRightTopContent.add(pnlInvoiceInfo);
        pnlRightTopContent.add(Box.createVerticalStrut(12));

        // TÓM TẮT THANH TOÁN
        RoundedPanel pnlSummary = new RoundedPanel(12, bgWhite);
        pnlSummary.setLayout(new BorderLayout(0, 10));
        pnlSummary.setBorder(new EmptyBorder(15, 15, 15, 15));
        pnlSummary.setMaximumSize(new Dimension(310, 215));

        JLabel lblSumTitle = new JLabel("Tóm tắt thanh toán");
        lblSumTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblSumTitle.setForeground(textDark);
        pnlSummary.add(lblSumTitle, BorderLayout.NORTH);

        JPanel pnlSummaryDetails = new JPanel();
        pnlSummaryDetails.setLayout(new BoxLayout(pnlSummaryDetails, BoxLayout.Y_AXIS));
        pnlSummaryDetails.setOpaque(false);

        JPanel rowTamTinh = new JPanel(new BorderLayout());
        rowTamTinh.setOpaque(false);
        JLabel lblTamTinhKey = new JLabel("Tạm tính");
        lblTamTinhKey.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTamTinhKey.setForeground(textGray);
        
        lblTamTinhVal = new JLabel("0 đ");
        lblTamTinhVal.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTamTinhVal.setForeground(textDark);
        
        rowTamTinh.add(lblTamTinhKey, BorderLayout.WEST);
        rowTamTinh.add(lblTamTinhVal, BorderLayout.EAST);
        rowTamTinh.setBorder(new EmptyBorder(4, 0, 4, 0));
        pnlSummaryDetails.add(rowTamTinh);

        JPanel rowKhuyenMai = new JPanel(new BorderLayout(6, 0));
        rowKhuyenMai.setOpaque(false);
        lblKhuyenMaiKey = new JLabel("Khuyến mãi");
        lblKhuyenMaiKey.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblKhuyenMaiKey.setForeground(textGray);
        
        lblKhuyenMaiVal = new JLabel("0 đ");
        lblKhuyenMaiVal.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblKhuyenMaiVal.setForeground(textDark);
        
        rowKhuyenMai.add(lblKhuyenMaiKey, BorderLayout.WEST);
        rowKhuyenMai.add(lblKhuyenMaiVal, BorderLayout.EAST);
        rowKhuyenMai.setBorder(new EmptyBorder(4, 0, 4, 0));
        pnlSummaryDetails.add(rowKhuyenMai);

        JPanel rowUuDaiHang = new JPanel(new BorderLayout(6, 0));
        rowUuDaiHang.setOpaque(false);
        lblUuDaiHangKey = new JLabel("Ưu đãi thành viên");
        lblUuDaiHangKey.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblUuDaiHangKey.setForeground(textGray);

        lblUuDaiHangVal = new JLabel("0 đ");
        lblUuDaiHangVal.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblUuDaiHangVal.setForeground(textDark);

        rowUuDaiHang.add(lblUuDaiHangKey, BorderLayout.WEST);
        rowUuDaiHang.add(lblUuDaiHangVal, BorderLayout.EAST);
        rowUuDaiHang.setBorder(new EmptyBorder(4, 0, 4, 0));
        pnlSummaryDetails.add(rowUuDaiHang);

        pnlSummaryDetails.add(Box.createVerticalStrut(10));
        
        JPanel pnlTotalRow = new JPanel(new BorderLayout());
        pnlTotalRow.setBackground(new Color(239, 246, 255));
        pnlTotalRow.setBorder(new EmptyBorder(10, 10, 10, 10));
        JLabel lblTotalLabel = new JLabel("Tổng tiền thanh toán");
        lblTotalLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTotalLabel.setForeground(colorBlue);
        
        lblTotalVal = new JLabel("0 đ");
        lblTotalVal.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTotalVal.setForeground(colorBlue);
        
        pnlTotalRow.add(lblTotalLabel, BorderLayout.WEST);
        pnlTotalRow.add(lblTotalVal, BorderLayout.EAST);
        pnlSummaryDetails.add(pnlTotalRow);

        pnlSummary.add(pnlSummaryDetails, BorderLayout.CENTER);
        pnlRightTopContent.add(pnlSummary);
        
        pnlRight.add(pnlRightTopContent, BorderLayout.NORTH);

        // =========================================================================
        // PHẦN CHECKOUT: GIAO HÀNG, THANH TOÁN & NÚT THANH TOÁN
        // =========================================================================
        RoundedPanel pnlCheckoutSection = new RoundedPanel(12, bgWhite);
        pnlCheckoutSection.setLayout(new BorderLayout(0, 10)); 
        pnlCheckoutSection.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel pnlDeliveryAndPayment = new JPanel();
        pnlDeliveryAndPayment.setLayout(new BoxLayout(pnlDeliveryAndPayment, BoxLayout.Y_AXIS));
        pnlDeliveryAndPayment.setOpaque(false);
        pnlDeliveryAndPayment.setAlignmentX(Component.LEFT_ALIGNMENT);

        // --- 1. Giao hàng & Lắp đặt ---
        chkDelivery = new JCheckBox(" Yêu cầu Giao hàng & Lắp đặt");
        chkDelivery.setFont(new Font("Segoe UI", Font.BOLD, 12));
        chkDelivery.setForeground(textDark);
        chkDelivery.setOpaque(false);
        chkDelivery.setFocusPainted(false);
        chkDelivery.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtAddress = new JTextField(" Nhập địa chỉ / ghi chú giao hàng...");
        txtAddress.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtAddress.setForeground(Color.GRAY);
        txtAddress.setEnabled(false); 
        txtAddress.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(210, 210, 210)),
            new EmptyBorder(5, 5, 5, 5)
        ));
        txtAddress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        txtAddress.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        txtAddress.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (txtAddress.getText().equals(" Nhập địa chỉ / ghi chú giao hàng...")) {
                    txtAddress.setText("");
                    txtAddress.setForeground(textDark);
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (txtAddress.getText().isEmpty()) {
                    txtAddress.setForeground(Color.GRAY);
                    txtAddress.setText(" Nhập địa chỉ / ghi chú giao hàng...");
                }
            }
        });

        chkDelivery.addActionListener(e -> {
            boolean isChecked = chkDelivery.isSelected();
            txtAddress.setEnabled(isChecked);
            if (isChecked) {
                txtAddress.requestFocus();
                if (txtAddress.getText().equals(" Nhập địa chỉ / ghi chú giao hàng...")) {
                    txtAddress.setText("");
                    txtAddress.setForeground(textDark);
                }
            } else {
                txtAddress.setForeground(Color.GRAY);
                txtAddress.setText(" Nhập địa chỉ / ghi chú giao hàng...");
            }
        });

        pnlDeliveryAndPayment.add(chkDelivery);
        pnlDeliveryAndPayment.add(Box.createVerticalStrut(6));
        pnlDeliveryAndPayment.add(txtAddress);
        pnlDeliveryAndPayment.add(Box.createVerticalStrut(12));

        pnlCheckoutSection.add(pnlDeliveryAndPayment, BorderLayout.CENTER);

        // --- Nút Thanh Toán ---
        JButton btnCheckout = new JButton("Thanh toán →");
        btnCheckout.setBackground(colorBlue);
        btnCheckout.setForeground(Color.WHITE);
        btnCheckout.setFont(new Font("Segoe UI", Font.BOLD, 15));
        btnCheckout.setFocusPainted(false);
        btnCheckout.setBorderPainted(false);
        btnCheckout.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnCheckout.setPreferredSize(new Dimension(0, 46));

        // Sự kiện khi bấm Thanh toán -> Hiện Pop-up hóa đơn điện tử
        btnCheckout.addActionListener(e -> moTrangThanhToan());

        pnlCheckoutSection.add(btnCheckout, BorderLayout.SOUTH);
        pnlRight.add(pnlCheckoutSection, BorderLayout.SOUTH);

        pnlManHinhBanHang.add(pnlRight, BorderLayout.EAST);
        
        pnlManHinhThanhToan = taoTrangThanhToan();
        add(pnlManHinhBanHang, "BAN_HANG");
        add(pnlManHinhThanhToan, "THANH_TOAN");
        mainCardLayout.show(this, "BAN_HANG");

        setupCustomerEvents();
        setupProductEvents();
        taiLaiCache();
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    taiLaiCache();
                    if (lblInvDate != null) {
                        lblInvDate.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
                    }
                    dangKyBoQuetMaVach();
                    SwingUtilities.invokeLater(() -> txtUnifiedSearch.requestFocusInWindow());
                } else {
                    huyBoQuetMaVach();
                }
            }
        });
    }

    // =========================================================================
    // HÀM HIỂN THỊ REPORT HÓA ĐƠN BÁN HÀNG (XEM TRƯỚC / IN / XUẤT PDF)
    // =========================================================================
    private void hienThiPopUpHoaDon() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Hóa đơn chưa có sản phẩm nào!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }

        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        String maHD = lblInvCode != null ? lblInvCode.getText() : ("HD" + (System.currentTimeMillis() % 100000000));
        String ngayLap = LocalDateTime.now().format(dtf);
        String tenKH = (currentKhachHang != null) ? currentKhachHang.getTenKH() : "Khách hàng vãng lai";
        String sdtKH = (currentKhachHang != null) ? currentKhachHang.getSoDienThoai() : "---";
        String trangThai = "Trả góp".equals(phuongThucDangChon) ? "Trả góp" : "Đã thanh toán";

        // Map SKU -> thời gian bảo hành từ cache
        Map<String, Integer> bhMap = new HashMap<>();
        for (SanPham sp : dsSanPhamCache) {
            bhMap.put(sp.getSku(), sp.getBaoHanhThang());
        }

        List<ReportService.InvoiceItem> items = new ArrayList<>();
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String rawName = tableModel.getValueAt(i, 1).toString();
            String cleanName = rawName.replaceAll("(?i)<br[^>]*>.*", "").replaceAll("<[^>]*>", "").trim();
            String sku = tableModel.getValueAt(i, 2).toString();
            long donGia = parseSo(tableModel.getValueAt(i, 3).toString());
            int sl = Integer.parseInt(tableModel.getValueAt(i, 4).toString());
            long thanhTien = parseSo(tableModel.getValueAt(i, 5).toString());
            int bhThang = bhMap.getOrDefault(sku, 0);
            String bhStr = bhThang > 0 ? (bhThang + " tháng") : "Không BH";
            items.add(new ReportService.InvoiceItem(i + 1, sku, cleanName, bhStr, sl, donGia, thanhTien));
        }

        List<String[]> chiTietGiam = new ArrayList<>();
        if (giamTuKMHienTai > 0) {
            chiTietGiam.add(new String[]{moTaKMHienTai, "-" + nf.format(giamTuKMHienTai) + " đ"});
        }
        if (giamTuHangHienTai > 0) {
            chiTietGiam.add(new String[]{moTaHangHienTai, "-" + nf.format(giamTuHangHienTai) + " đ"});
        }
        if (coGioiHan70) {
            chiTietGiam.add(new String[]{"Tổng giảm thực tế (tối đa 70%)", "-" + nf.format(khuyenMaiHienTai) + " đ"});
        }

        List<String[]> chiTietTT = new ArrayList<>();
        if ("Tiền mặt".equals(phuongThucDangChon)) {
            long khachDua = parseSo(txtTienKhachDua.getText());
            long tienThua = Math.max(0, khachDua - tongThanhToanHienTai);
            chiTietTT.add(new String[]{"Tiền khách đưa", nf.format(khachDua) + " đ"});
            chiTietTT.add(new String[]{"Tiền thừa trả khách", nf.format(tienThua) + " đ"});
        } else if ("Trả góp".equals(phuongThucDangChon)) {
            long traTruoc = parseSo(txtTraTruoc.getText());
            long conLai = Math.max(0, tongThanhToanHienTai - traTruoc);
            String kyHan = cboKyHan.getSelectedItem().toString();
            int thang = Integer.parseInt(kyHan.split(" ")[0]);
            chiTietTT.add(new String[]{"Đối tác / Kỳ hạn", cboDoiTac.getSelectedItem() + " (" + kyHan + ")"});
            chiTietTT.add(new String[]{"Trả trước / Còn lại", nf.format(traTruoc) + " đ / " + nf.format(conLai) + " đ"});
            chiTietTT.add(new String[]{"Góp dự kiến mỗi tháng", nf.format(tinhGopMoiThang(conLai, thang)) + " đ"});
        }

        boolean yeuCauGiao = chkDelivery.isSelected();
        String addr = (yeuCauGiao && !txtAddress.getText().equals(" Nhập địa chỉ / ghi chú giao hàng..."))
                ? txtAddress.getText().trim() : "";

        ReportService.InvoiceData reportData = new ReportService.InvoiceData(
                maHD, ngayLap, tenNVHienTai, trangThai, tenKH, sdtKH,
                phuongThucDangChon, yeuCauGiao, addr, items,
                tamTinhHienTai, khuyenMaiHienTai, tongThanhToanHienTai,
                chiTietGiam, chiTietTT
        );

        var pages = ReportService.renderInvoice(reportData);
        ReportService.showPreview(this, "Report Hóa đơn - " + maHD, "HoaDon_" + maHD, pages, () -> {
            resetSauThanhToan();
            mainCardLayout.show(PNL_BanHang.this, "BAN_HANG");
        });
    }

    private JLabel taoMetaLabel(String key, String value, boolean boldValue) {
        String valHtml = boldValue ? "<b>" + value + "</b>" : value;
        JLabel lbl = new JLabel("<html><span style='color:#64748b;'>" + key + "</span><span style='color:#1e293b;'>" + valHtml + "</span></html>");
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        return lbl;
    }

    private JPanel createSummaryRow(String label, String value, boolean isBold) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        JLabel lblKey = new JLabel(label);
        JLabel lblVal = new JLabel(value);

        Font font = new Font("Segoe UI", isBold ? Font.BOLD : Font.PLAIN, isBold ? 12 : 11);
        lblKey.setFont(font);
        lblVal.setFont(font);

        if (isBold) {
            lblKey.setForeground(colorBlue);
            lblVal.setForeground(colorBlue);
        } else {
            lblKey.setForeground(textGray);
            lblVal.setForeground(textDark);
        }

        row.add(lblKey, BorderLayout.WEST);
        row.add(lblVal, BorderLayout.EAST);
        return row;
    }

    private void capNhatTongTien() {
        long tongTien = 0;
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String tienStr = tableModel.getValueAt(i, 5).toString().replaceAll("[^0-9]", "");
            if (!tienStr.isEmpty()) {
                tongTien += Long.parseLong(tienStr);
            }
        }

        // 1. Lấy hạng thành viên hiện tại của khách (nếu có)
        HangThanhVien hangKH = (currentKhachHang != null) ? khachHangDAO.layHang(currentKhachHang) : null;
        String tenHangKH = (hangKH != null && hangKH.getTen() != null) ? hangKH.getTen() : "";

        // 2. Tự động chọn chương trình khuyến mãi đang hiệu lực có lợi nhất cho đơn hàng
        KhuyenMai bestKM = null;
        long bestGiamKM = 0;
        if (tongTien > 0 && dsKhuyenMaiHieuLuc != null) {
            for (KhuyenMai km : dsKhuyenMaiHieuLuc) {
                if (!kmPhuHopDoiTuong(km, tenHangKH)) continue;
                long tienApDung = tinhTienTheoPhamVi(km, tongTien);
                if (tienApDung <= 0) continue;

                long giamThu = "Giảm %".equals(km.getLoaiKM())
                        ? Math.round(tienApDung * (km.getGiaTriGiam() / 100.0))
                        : Math.min(tienApDung, Math.round(km.getGiaTriGiam()));

                if (giamThu > bestGiamKM) {
                    bestGiamKM = giamThu;
                    bestKM = km;
                }
            }
        }

        // 3. Tính ưu đãi theo hạng thành viên
        long giamHang = 0;
        String moTaHang = "";
        if (hangKH != null && hangKH.getPhanTramUuDai() > 0 && tongTien > 0) {
            giamHang = Math.round(tongTien * (hangKH.getPhanTramUuDai() / 100.0));
            moTaHang = "Ưu đãi thành viên (" + hangKH.getTen() + " - " + hangKH.getPhanTramUuDai() + "%)";
        }

        // 4. Luôn áp dụng Ưu đãi hạng thành viên + 1 chương trình khuyến mãi tốt nhất (không cộng dồn nhiều chương trình)
        this.currentKhuyenMai = bestKM;
        this.giamTuKMHienTai = bestGiamKM;
        if (bestKM != null) {
            this.moTaKMHienTai = "Giảm %".equals(bestKM.getLoaiKM())
                    ? ("Khuyến mãi (" + (int) bestKM.getGiaTriGiam() + "%)")
                    : "Khuyến mãi";
        } else {
            this.moTaKMHienTai = "";
        }
        this.giamTuHangHienTai = giamHang;
        this.moTaHangHienTai = moTaHang;

        // 5. Chặn trần giảm giá tối đa 70% tạm tính (khớp CK_HD_tienGiamGia trong SQL)
        long tongGiam = bestGiamKM + giamHang;
        long giamToiDa = (long) Math.floor(tongTien * 0.70);
        this.coGioiHan70 = tongGiam > giamToiDa && tongTien > 0;
        if (this.coGioiHan70) {
            tongGiam = giamToiDa;
        }

        long tongThanhToan = Math.max(0, tongTien - tongGiam);
        this.tamTinhHienTai = tongTien;
        this.khuyenMaiHienTai = tongGiam;
        this.tongThanhToanHienTai = tongThanhToan;

        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        Color green = new Color(22, 163, 74);

        if (lblTamTinhVal != null) lblTamTinhVal.setText(nf.format(tongTien) + " đ");

        if (lblKhuyenMaiKey != null && lblKhuyenMaiVal != null) {
            if (giamTuKMHienTai > 0) {
                lblKhuyenMaiKey.setText(moTaKMHienTai);
                lblKhuyenMaiKey.setToolTipText(bestKM != null ? bestKM.getTenKM() : null);
                lblKhuyenMaiVal.setText("-" + nf.format(giamTuKMHienTai) + " đ");
                lblKhuyenMaiVal.setForeground(green);
            } else {
                lblKhuyenMaiKey.setText("Khuyến mãi");
                lblKhuyenMaiKey.setToolTipText(null);
                lblKhuyenMaiVal.setText("0 đ");
                lblKhuyenMaiVal.setForeground(textDark);
            }
        }

        if (lblUuDaiHangKey != null && lblUuDaiHangVal != null) {
            if (giamTuHangHienTai > 0) {
                lblUuDaiHangKey.setText(moTaHangHienTai);
                lblUuDaiHangVal.setText("-" + nf.format(giamTuHangHienTai) + " đ");
                lblUuDaiHangVal.setForeground(green);
            } else {
                lblUuDaiHangKey.setText("Ưu đãi thành viên");
                lblUuDaiHangVal.setText("0 đ");
                lblUuDaiHangVal.setForeground(textDark);
            }
        }

        if (lblTotalVal != null) lblTotalVal.setText(nf.format(tongThanhToan) + " đ");
        if (btnClearAllProducts != null) btnClearAllProducts.setEnabled(tableModel.getRowCount() > 0);
    }

    private boolean kmPhuHopDoiTuong(KhuyenMai km, String tenHangKH) {
        String dt = km.getDoiTuongApDung();
        if (dt == null || dt.trim().isEmpty() || dt.toLowerCase(Locale.ROOT).contains("tất cả")) {
            return true;
        }
        if (tenHangKH == null || tenHangKH.isEmpty()) {
            return false;
        }
        return dt.toLowerCase(Locale.ROOT).contains(tenHangKH.toLowerCase(Locale.ROOT));
    }

    private long tinhTienTheoPhamVi(KhuyenMai km, long tongTien) {
        String pv = km.getPhamViApDung();
        if (pv == null || pv.trim().isEmpty()) {
            return tongTien;
        }
        String pvTrim = pv.trim();
        String pvLower = pvTrim.toLowerCase(Locale.ROOT);

        // 1. Áp dụng toàn hệ thống / tất cả loại sản phẩm
        if (pvLower.equals("toàn hệ thống") || pvLower.contains("tất cả")) {
            return tongTien;
        }

        // 2. Áp dụng theo Hóa đơn (có hỗ trợ giá trị hóa đơn tối thiểu, vd: "Hóa đơn từ 10000000đ")
        if (pvLower.startsWith("hóa đơn")) {
            String minDigits = pvTrim.replaceAll("[^0-9]", "");
            if (!minDigits.isEmpty()) {
                try {
                    long minHD = Long.parseLong(minDigits);
                    return tongTien >= minHD ? tongTien : 0;
                } catch (NumberFormatException ignored) {
                }
            }
            return tongTien;
        }

        // 3. Áp dụng cho Sản phẩm cụ thể (format: "SP: SKU01, SKU02, ...")
        if (pvLower.startsWith("sp:")) {
            java.util.Set<String> skuSet = new java.util.HashSet<>();
            for (String s : pvTrim.substring(3).split(",")) {
                String clean = s.trim().toLowerCase(Locale.ROOT);
                if (!clean.isEmpty()) skuSet.add(clean);
            }
            long sum = 0;
            for (int i = 0; i < tableModel.getRowCount(); i++) {
                String sku = tableModel.getValueAt(i, 2).toString().trim().toLowerCase(Locale.ROOT);
                if (skuSet.contains(sku)) {
                    String tienStr = tableModel.getValueAt(i, 5).toString().replaceAll("[^0-9]", "");
                    if (!tienStr.isEmpty()) sum += Long.parseLong(tienStr);
                }
            }
            return sum;
        }

        // 4. Áp dụng theo Danh mục sản phẩm
        long sum = 0;
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String sku = tableModel.getValueAt(i, 2).toString();
            String tenDM = danhMucSPMap.getOrDefault(sku, "");
            if (!tenDM.isEmpty() && pvLower.contains(tenDM.toLowerCase(Locale.ROOT))) {
                String tienStr = tableModel.getValueAt(i, 5).toString().replaceAll("[^0-9]", "");
                if (!tienStr.isEmpty()) sum += Long.parseLong(tienStr);
            }
        }
        return sum;
    }
 

    // =========================================================================
    // EVENTS KHÁCH HÀNG 
    // =========================================================================
    private void setupCustomerEvents() {
        btnClearCust.addActionListener(e -> {
            pnlCustSelected.setVisible(false);
            txtSearchCust.setText("");
            txtSearchCust.requestFocus();
            currentKhachHang = null;
            capNhatTongTien(); 
        });

        radVangLai.addItemListener(e -> {
            if(radVangLai.isSelected()) {
                pnlCustCenter.setVisible(false);
                if(popupSearch != null) popupSearch.setVisible(false);
                currentKhachHang = null;
                capNhatTongTien(); 
            } else {
                pnlCustCenter.setVisible(true);
            }
            revalidate();
            repaint();
        });

        txtSearchCust.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (txtSearchCust.getText().equals(PLACEHOLDER)) {
                    txtSearchCust.setText("");
                    txtSearchCust.setForeground(textDark);
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (txtSearchCust.getText().isEmpty()) {
                    txtSearchCust.setForeground(Color.GRAY);
                    txtSearchCust.setText(PLACEHOLDER);
                }
            }
        });

        popupSearch = new JPopupMenu();
        popupSearch.setFocusable(false);
        listModel = new DefaultListModel<>();
        listSearch = new JList<>(listModel);
        listSearch.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        
        listSearch.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof KhachHang) {
                    KhachHang kh = (KhachHang) value;
                    setText(kh.getTenKH() + " - " + kh.getSoDienThoai());
                    setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                }
                return c;
            }
        });

        JScrollPane scrollPopup = new JScrollPane(listSearch);
        scrollPopup.setBorder(null);
        scrollPopup.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        popupSearch.add(scrollPopup);

        txtSearchCust.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { timKiemKhachHang(); }
            public void removeUpdate(DocumentEvent e) { timKiemKhachHang(); }
            public void changedUpdate(DocumentEvent e) { timKiemKhachHang(); }
        });

        listSearch.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) {
                    KhachHang selectedKh = listSearch.getSelectedValue();
                    if (selectedKh != null) {
                        chonKhachHang(selectedKh);
                    }
                }
            }
        });
    }

    private void timKiemKhachHang() {
        String keyword = txtSearchCust.getText().trim();
        if (keyword.isEmpty() || keyword.equals(PLACEHOLDER.trim())) {
            popupSearch.setVisible(false);
            return;
        }

        if (dsKhachHangCache.isEmpty()) {
            try { dsKhachHangCache = khachHangDAO.layTatCa(); } catch (Exception ignored) {}
        }
        ArrayList<KhachHang> ketQua = khachHangDAO.timKiem(dsKhachHangCache, keyword, null, true, null, null);
        listModel.clear();
        for (KhachHang kh : ketQua) listModel.addElement(kh);

        if (listModel.isEmpty()) {
            popupSearch.setVisible(false);
        } else {
            popupSearch.setPopupSize(txtSearchCust.getWidth(), Math.min(ketQua.size() * 35, 200));
            popupSearch.show(txtSearchCust, 0, txtSearchCust.getHeight());
            txtSearchCust.requestFocus(); 
        }
    }

    private void chonKhachHang(KhachHang kh) {
        popupSearch.setVisible(false);
        this.currentKhachHang = kh; 
        
        String ten = kh.getTenKH().trim();
        String initChar = ten.isEmpty() ? "?" : ten.substring(0, 1).toUpperCase();
        lblAvatar.setText(initChar);
        lblCustName.setText(kh.getTenKH());
        lblCustID.setText(kh.getId());
        lblPhone.setText("📞 " + kh.getSoDienThoai());
        lblEmail.setText("✉ " + (kh.getEmail() != null && !kh.getEmail().isEmpty() ? kh.getEmail() : "Không có email"));

        java.math.BigDecimal tongTien = khachHangDAO.tongChiTieu(kh.getId());
        HangThanhVien hang = khachHangDAO.layHang(kh.getId());
        java.text.NumberFormat nf = java.text.NumberFormat.getInstance(new java.util.Locale("vi", "VN"));
        lblPointsVal.setText(nf.format(tongTien) + " đ");

        String colorBadge = switch (hang.getTen()) {
            case "Diamond" -> "background-color:#f3e8ff; color:#9333ea;";
            case "Gold" -> "background-color:#fef08a; color:#854d0e;";
            case "Silver" -> "background-color:#e2e8f0; color:#475569;";
            default -> "background-color:#f1f5f9; color:#64748b;";
        };
        lblBadgeDiamond.setText("<html><span style='" + colorBadge + " padding:3px 10px; border-radius:10px;'><b>" + hang.getTen() + "</b></span></html>");
        
        pnlCustSelected.setVisible(true);
        txtSearchCust.setText("");
        
        capNhatTongTien(); 
    }

    // =========================================================================
    // EVENTS SẢN PHẨM & CLICK BẢNG HÓA ĐƠN
    // =========================================================================
    private void setupProductEvents() {
        txtUnifiedSearch.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (txtUnifiedSearch.getText().equals(PRODUCT_PLACEHOLDER)) {
                    txtUnifiedSearch.setText("");
                    txtUnifiedSearch.setForeground(textDark);
                }
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (txtUnifiedSearch.getText().isEmpty()) {
                    txtUnifiedSearch.setForeground(Color.GRAY);
                    txtUnifiedSearch.setText(PRODUCT_PLACEHOLDER);
                }
            }
        });

        popupProductSearch = new JPopupMenu();
        popupProductSearch.setFocusable(false);
        listProductModel = new DefaultListModel<>();
        listProductSearch = new JList<>(listProductModel);
        listProductSearch.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listProductSearch.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        
        listProductSearch.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof SanPham) {
                    SanPham sp = (SanPham) value;
                    java.text.NumberFormat nf = java.text.NumberFormat.getInstance(new java.util.Locale("vi", "VN"));
                    setText(sp.getSku() + " | " + sp.getTen() + " - " + nf.format(sp.getGiaBan()) + " đ");
                    setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                }
                return c;
            }
        });

        JScrollPane scrollPopup = new JScrollPane(listProductSearch);
        scrollPopup.setBorder(null);
        scrollPopup.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        popupProductSearch.add(scrollPopup);

        txtUnifiedSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { timKiemSanPham(); }
            public void removeUpdate(DocumentEvent e) { timKiemSanPham(); }
            public void changedUpdate(DocumentEvent e) { timKiemSanPham(); }
        });

        txtUnifiedSearch.addActionListener(e -> xuLyEnterTimHoacQuet());

        listProductSearch.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 1) {
                    SanPham selectedSp = listProductSearch.getSelectedValue();
                    if (selectedSp != null) {
                        chonSanPham(selectedSp);
                    }
                }
            }
        });

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());

                if (row >= 0) {
                    if (col == 6) {
                        int confirm = JOptionPane.showConfirmDialog(
                                PNL_BanHang.this,
                                "Bạn có chắc muốn xóa sản phẩm này khỏi hóa đơn?",
                                "Xác nhận xóa",
                                JOptionPane.YES_NO_OPTION,
                                JOptionPane.QUESTION_MESSAGE
                        );
                        
                        if (confirm == JOptionPane.YES_OPTION) {
                            tableModel.removeRow(row); 
                            for (int i = 0; i < tableModel.getRowCount(); i++) {
                                tableModel.setValueAt(String.valueOf(i + 1), i, 0); 
                            }
                            capNhatTongTien();
                        }
                    }
                    else if (col == 4) {
                        Rectangle cellRect = table.getCellRect(row, col, false);
                        int clickX = e.getX() - cellRect.x;
                        
                        int currentQty = Integer.parseInt(tableModel.getValueAt(row, 4).toString());
                        boolean qtyChanged = false;

                        if (clickX < 30) {
                            if (currentQty > 1) { currentQty--; qtyChanged = true; }
                        } else if (clickX > cellRect.width - 30) {
                            String sku = tableModel.getValueAt(row, 2).toString();
                            int maxTon = tonKhoMap.getOrDefault(sku, Integer.MAX_VALUE);
                            if (currentQty + 1 > maxTon) {
                                JOptionPane.showMessageDialog(PNL_BanHang.this,
                                        "Số lượng vượt quá tồn kho hiện có (" + maxTon + ")!",
                                        "Vượt tồn kho", JOptionPane.WARNING_MESSAGE);
                            } else {
                                currentQty++;
                                qtyChanged = true;
                            }
                        }

                        if (qtyChanged) {
                            tableModel.setValueAt(String.valueOf(currentQty), row, 4);
                            String giaStr = tableModel.getValueAt(row, 3).toString().replaceAll("[^0-9]", "");
                            long donGia = Long.parseLong(giaStr);
                            long thanhTien = donGia * currentQty;
                            
                            java.text.NumberFormat nf = java.text.NumberFormat.getInstance(new java.util.Locale("vi", "VN"));
                            tableModel.setValueAt(nf.format(thanhTien), row, 5); 
                            capNhatTongTien(); 
                        }
                    }
                }
            }
        });
    }

    private void timKiemSanPham() {
        String keyword = txtUnifiedSearch.getText().trim();
        if (keyword.isEmpty() || keyword.equals(PRODUCT_PLACEHOLDER.trim())) {
            popupProductSearch.setVisible(false);
            return;
        }

        if (dsSanPhamCache.isEmpty()) {
            try { dsSanPhamCache = sanPhamDAO.layTatCa(); } catch (Exception ignored) {}
        }
        ArrayList<SanPham> ketQua = sanPhamDAO.timKiem(dsSanPhamCache, keyword, null, null, 0, null, true);
        listProductModel.clear();
        for (SanPham sp : ketQua) {
            listProductModel.addElement(sp);
        }

        if (listProductModel.isEmpty()) {
            popupProductSearch.setVisible(false);
        } else {
            popupProductSearch.setPopupSize(txtUnifiedSearch.getWidth(), Math.min(ketQua.size() * 35, 200));
            popupProductSearch.show(txtUnifiedSearch, 0, txtUnifiedSearch.getHeight());
            txtUnifiedSearch.requestFocus(); 
        }
    }

    private void chonSanPham(SanPham sp) {
        popupProductSearch.setVisible(false);
        txtUnifiedSearch.setText("");

        int slTon = sp.getSlTon();
        if (slTon <= 0) {
            JOptionPane.showMessageDialog(this,
                    "Sản phẩm [" + sp.getTen() + "] hiện đã hết hàng (tồn kho = 0)!",
                    "Hết hàng", JOptionPane.WARNING_MESSAGE);
            return;
        }
        tonKhoMap.put(sp.getSku(), slTon);
        danhMucSPMap.put(sp.getSku(), sp.getTenDanhMuc());

        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));

        for (int i = 0; i < tableModel.getRowCount(); i++) {
            if (tableModel.getValueAt(i, 2).equals(sp.getSku())) {
                int currentQty = Integer.parseInt(tableModel.getValueAt(i, 4).toString());
                int newQty = currentQty + 1;
                if (newQty > slTon) {
                    JOptionPane.showMessageDialog(this,
                            "Số lượng vượt quá tồn kho hiện có (" + slTon + ") của sản phẩm [" + sp.getTen() + "]!",
                            "Vượt tồn kho", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                tableModel.setValueAt(String.valueOf(newQty), i, 4);

                long total = sp.getGiaBan().longValue() * newQty;
                tableModel.setValueAt(nf.format(total), i, 5);
                capNhatTongTien();
                return;
            }
        }

        String nameHtml = "<html><b>" + sp.getTen() + "</b><br><span style='color:#888; font-size:9px;'>"
                        + (sp.getThuongHieu() != null ? sp.getThuongHieu() : "") + " • Tồn: " + slTon + "</span></html>";
        int stt = tableModel.getRowCount() + 1;

        tableModel.addRow(new Object[]{
            String.valueOf(stt),
            nameHtml,
            sp.getSku(),
            nf.format(sp.getGiaBan()),
            "1",
            nf.format(sp.getGiaBan()),
            ""
        });

        capNhatTongTien();
    }
    
    
 // =========================================================================
    // TRANG THANH TOÁN (BOOTSTRAP TABS: TIỀN MẶT / CHUYỂN KHOẢN / TRẢ GÓP)
    // =========================================================================
    class TabButton extends JButton {
        private static final long serialVersionUID = 1L;
        private boolean active = false;
        private final Color borderColor = new Color(222, 226, 230);
        private final Color textActive = new Color(30, 41, 59);
        private final Color textInactive = new Color(37, 99, 235);

        public TabButton(String text) {
            super(text);
            setFont(new Font("Segoe UI", Font.PLAIN, 13));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 22, 10, 22));
        }

        public void setActive(boolean active) {
            this.active = active;
            setForeground(active ? textActive : textInactive);
            setFont(new Font("Segoe UI", active ? Font.BOLD : Font.PLAIN, 13));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight(), r = 8;

            if (active) {
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, w - 1, h + r, r, r);
                g2.setColor(borderColor);
                g2.drawLine(0, r, 0, h - 1);
                g2.drawLine(w - 1, r, w - 1, h - 1);
                g2.drawLine(r, 0, w - 1 - r, 0);
                g2.drawArc(0, 0, r * 2, r * 2, 90, 90);
                g2.drawArc(w - 1 - r * 2, 0, r * 2, r * 2, 0, 90);
            } else {
                g2.setColor(borderColor);
                g2.drawLine(0, h - 1, w, h - 1);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private JPanel taoTrangThanhToan() {
        Color borderColor = new Color(222, 226, 230);

        JPanel root = new JPanel(new BorderLayout(15, 15));
        root.setBackground(bgMain);
        root.setBorder(new EmptyBorder(15, 20, 15, 20));

        // 1. Nút Quay lại
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        topBar.setOpaque(false);

        JButton btnQuayLai = new JButton("← Quay lại bán hàng");
        btnQuayLai.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnQuayLai.setBackground(Color.WHITE);
        btnQuayLai.setForeground(textDark);
        btnQuayLai.setFocusPainted(false);
        btnQuayLai.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor), new EmptyBorder(8, 16, 8, 16)));
        btnQuayLai.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnQuayLai.addActionListener(e -> mainCardLayout.show(this, "BAN_HANG"));
        topBar.add(btnQuayLai);
        root.add(topBar, BorderLayout.NORTH);

        // 2. Cột trái: Thanh Tab Bootstrap + Nội dung 3 Tab
        JPanel pnlTabBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)) {
            private static final long serialVersionUID = 1L;
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(borderColor);
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        pnlTabBar.setOpaque(false);

        tabTienMat = new TabButton("Tiền mặt");
        tabChuyenKhoan = new TabButton("Chuyển khoản");
        tabTraGop = new TabButton("Trả góp");

        tabTienMat.addActionListener(e -> chonTabThanhToan("Tiền mặt"));
        tabChuyenKhoan.addActionListener(e -> chonTabThanhToan("Chuyển khoản"));
        tabTraGop.addActionListener(e -> chonTabThanhToan("Trả góp"));

        pnlTabBar.add(tabTienMat);
        pnlTabBar.add(tabChuyenKhoan);
        pnlTabBar.add(tabTraGop);

        pnlTabPayContent = new JPanel(tabPayLayout);
        pnlTabPayContent.setBackground(Color.WHITE);
        pnlTabPayContent.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 1, 1, borderColor),
                new EmptyBorder(22, 24, 22, 24)));

        pnlTabPayContent.add(taoTabTienMat(borderColor), "Tiền mặt");
        pnlTabPayContent.add(taoTabChuyenKhoan(borderColor), "Chuyển khoản");
        pnlTabPayContent.add(taoTabTraGop(borderColor), "Trả góp");

        JPanel pnlLeftPay = new JPanel(new BorderLayout(0, 0));
        pnlLeftPay.setOpaque(false);
        pnlLeftPay.add(pnlTabBar, BorderLayout.NORTH);
        pnlLeftPay.add(pnlTabPayContent, BorderLayout.CENTER);

        // 3. Cột phải: Đồng bộ 2 thẻ (Thông tin hóa đơn + Tóm tắt thanh toán) + thẻ Xác nhận
        JPanel pnlRightPay = new JPanel(new BorderLayout(0, 12));
        pnlRightPay.setOpaque(false);
        pnlRightPay.setPreferredSize(new Dimension(330, 0));

        JPanel pnlRightPayTop = new JPanel();
        pnlRightPayTop.setLayout(new BoxLayout(pnlRightPayTop, BoxLayout.Y_AXIS));
        pnlRightPayTop.setOpaque(false);

        // --- Thẻ 1: Thông tin hóa đơn ---
        RoundedPanel pnlTTInvoiceInfo = new RoundedPanel(12, bgWhite);
        pnlTTInvoiceInfo.setLayout(new BoxLayout(pnlTTInvoiceInfo, BoxLayout.Y_AXIS));
        pnlTTInvoiceInfo.setBorder(new EmptyBorder(12, 15, 12, 15));
        pnlTTInvoiceInfo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTTInvTitle = new JLabel("Thông tin hóa đơn");
        lblTTInvTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTTInvTitle.setForeground(textDark);
        lblTTInvTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlTTInvoiceInfo.add(lblTTInvTitle);
        pnlTTInvoiceInfo.add(Box.createVerticalStrut(8));

        lblTTMaHDVal = new JLabel("---");
        lblTTNgayLapVal = new JLabel("---");
        lblTTNhanVienVal = new JLabel(tenNVHienTai);
        lblTTKhachHangVal = new JLabel("Khách hàng vãng lai");
        lblTTGiaoHangVal = new JLabel("");

        pnlTTInvoiceInfo.add(taoDongHaiCot("Mã hóa đơn", lblTTMaHDVal, true, textDark));
        pnlTTInvoiceInfo.add(taoDongHaiCot("Ngày lập", lblTTNgayLapVal, false, textGray));
        pnlTTInvoiceInfo.add(taoDongHaiCot("Nhân viên lập", lblTTNhanVienVal, false, textGray));
        pnlTTInvoiceInfo.add(taoDongHaiCot("Khách hàng", lblTTKhachHangVal, true, textDark));

        pnlTTGiaoHangRow = taoDongHaiCot("Giao hàng", lblTTGiaoHangVal, false, colorBlue);
        pnlTTGiaoHangRow.setVisible(false);
        pnlTTInvoiceInfo.add(pnlTTGiaoHangRow);

        pnlRightPayTop.add(pnlTTInvoiceInfo);
        pnlRightPayTop.add(Box.createVerticalStrut(12));

        // --- Thẻ 2: Tóm tắt thanh toán ---
        RoundedPanel pnlTTSummary = new RoundedPanel(12, bgWhite);
        pnlTTSummary.setLayout(new BorderLayout(0, 10));
        pnlTTSummary.setBorder(new EmptyBorder(15, 15, 15, 15));
        pnlTTSummary.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblTTSumTitle = new JLabel("Tóm tắt thanh toán");
        lblTTSumTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTTSumTitle.setForeground(textDark);
        pnlTTSummary.add(lblTTSumTitle, BorderLayout.NORTH);

        JPanel pnlTTSumDetails = new JPanel();
        pnlTTSumDetails.setLayout(new BoxLayout(pnlTTSumDetails, BoxLayout.Y_AXIS));
        pnlTTSumDetails.setOpaque(false);

        lblTTTamTinhVal = new JLabel("0 đ");
        pnlTTSumDetails.add(taoDongHaiCot("Tạm tính", lblTTTamTinhVal, false, textDark));

        lblTTKhuyenMaiKey = new JLabel("Khuyến mãi");
        lblTTKhuyenMaiKey.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTTKhuyenMaiKey.setForeground(textGray);
        lblTTKhuyenMaiVal = new JLabel("0 đ");
        lblTTKhuyenMaiVal.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTTKhuyenMaiVal.setForeground(textDark);
        pnlTTSumDetails.add(taoDongHaiCotCustom(lblTTKhuyenMaiKey, lblTTKhuyenMaiVal));

        lblTTUuDaiHangKey = new JLabel("Ưu đãi thành viên");
        lblTTUuDaiHangKey.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTTUuDaiHangKey.setForeground(textGray);
        lblTTUuDaiHangVal = new JLabel("0 đ");
        lblTTUuDaiHangVal.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblTTUuDaiHangVal.setForeground(textDark);
        pnlTTSumDetails.add(taoDongHaiCotCustom(lblTTUuDaiHangKey, lblTTUuDaiHangVal));

        lblTTTran70Note = new JLabel("* Đã áp dụng trần giảm tối đa 70% tạm tính");
        lblTTTran70Note.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblTTTran70Note.setForeground(new Color(217, 119, 6));
        lblTTTran70Note.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblTTTran70Note.setBorder(new EmptyBorder(2, 0, 4, 0));
        lblTTTran70Note.setVisible(false);
        pnlTTSumDetails.add(lblTTTran70Note);

        pnlTTSumDetails.add(Box.createVerticalStrut(10));

        JPanel pnlTotalBox = new JPanel(new BorderLayout(8, 0));
        pnlTotalBox.setBackground(bgHover);
        pnlTotalBox.setBorder(new EmptyBorder(10, 10, 10, 10));
        pnlTotalBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlTotalBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JLabel lblT = new JLabel("Tổng tiền thanh toán");
        lblT.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblT.setForeground(colorBlue);
        lblTTTongTien = new JLabel("0 đ", JLabel.RIGHT);
        lblTTTongTien.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTTTongTien.setForeground(colorBlue);
        pnlTotalBox.add(lblT, BorderLayout.WEST);
        pnlTotalBox.add(lblTTTongTien, BorderLayout.EAST);
        pnlTTSumDetails.add(pnlTotalBox);

        pnlTTSummary.add(pnlTTSumDetails, BorderLayout.CENTER);
        pnlRightPayTop.add(pnlTTSummary);

        // --- Thẻ 3 (dưới cùng): In hóa đơn & nút Xác nhận ---
        RoundedPanel pnlBottomRight = new RoundedPanel(12, bgWhite);
        pnlBottomRight.setLayout(new BorderLayout(0, 10));
        pnlBottomRight.setBorder(new EmptyBorder(12, 15, 12, 15));

        chkInHoaDon = new JCheckBox("In hóa đơn sau khi thanh toán", true);
        chkInHoaDon.setOpaque(false);
        chkInHoaDon.setFocusPainted(false);
        chkInHoaDon.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JButton btnXacNhan = new JButton("Xác nhận thanh toán");
        btnXacNhan.setBackground(colorBlue);
        btnXacNhan.setForeground(Color.WHITE);
        btnXacNhan.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btnXacNhan.setPreferredSize(new Dimension(0, 44));
        btnXacNhan.setFocusPainted(false);
        btnXacNhan.setBorderPainted(false);
        btnXacNhan.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnXacNhan.addActionListener(e -> xuLyXacNhanThanhToan());

        pnlBottomRight.add(chkInHoaDon, BorderLayout.NORTH);
        pnlBottomRight.add(btnXacNhan, BorderLayout.SOUTH);

        pnlRightPay.add(pnlRightPayTop, BorderLayout.NORTH);
        pnlRightPay.add(pnlBottomRight, BorderLayout.SOUTH);

        root.add(pnlLeftPay, BorderLayout.CENTER);
        root.add(pnlRightPay, BorderLayout.EAST);

        chonTabThanhToan("Tiền mặt");
        return root;
    }

    private JPanel taoDongHaiCot(String keyText, JLabel lblVal, boolean boldVal, Color valColor) {
        JLabel lblKey = new JLabel(keyText);
        lblKey.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblKey.setForeground(textGray);

        lblVal.setFont(new Font("Segoe UI", boldVal ? Font.BOLD : Font.PLAIN, 12));
        lblVal.setForeground(valColor);
        lblVal.setHorizontalAlignment(SwingConstants.RIGHT);
        return taoDongHaiCotCustom(lblKey, lblVal);
    }

    private JPanel taoDongHaiCotCustom(JLabel lblKey, JLabel lblVal) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 0, 4, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        row.add(lblKey, BorderLayout.WEST);
        row.add(lblVal, BorderLayout.EAST);
        return row;
    }

    private void chonTabThanhToan(String tab) {
        phuongThucDangChon = tab;
        tabTienMat.setActive("Tiền mặt".equals(tab));
        tabChuyenKhoan.setActive("Chuyển khoản".equals(tab));
        tabTraGop.setActive("Trả góp".equals(tab));
        tabPayLayout.show(pnlTabPayContent, tab);
    }

    private JPanel taoTabTienMat(Color border) {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);

        JPanel top = new JPanel(new GridLayout(0, 1, 0, 10));
        top.setOpaque(false);

        JLabel lbl = new JLabel("Tiền khách đưa (VNĐ)");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));

        txtTienKhachDua = new JTextField();
        txtTienKhachDua.setFont(new Font("Segoe UI", Font.BOLD, 20));
        txtTienKhachDua.setPreferredSize(new Dimension(0, 48));
        txtTienKhachDua.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(colorBlue), new EmptyBorder(0, 14, 0, 14)));
        txtTienKhachDua.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { tinhTienThua(); }
            public void removeUpdate(DocumentEvent e) { tinhTienThua(); }
            public void changedUpdate(DocumentEvent e) { tinhTienThua(); }
        });

        JPanel pnlQuick = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlQuick.setOpaque(false);
        String[] labels = { "Đủ tiền", "+500k", "+1 triệu", "+2 triệu", "+5 triệu" };
        long[] vals = { 0, 500000, 1000000, 2000000, 5000000 };
        for (int i = 0; i < labels.length; i++) {
            final long v = vals[i];
            JButton b = new JButton(labels[i]);
            b.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            b.setBackground(Color.WHITE);
            b.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(border), new EmptyBorder(6, 12, 6, 12)));
            b.setFocusPainted(false);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> {
                long ht = parseSo(txtTienKhachDua.getText());
                long moi = (v == 0) ? tongThanhToanHienTai : (ht + v);
                txtTienKhachDua.setText(String.valueOf(moi));
            });
            pnlQuick.add(b);
        }

        lblTienThua = new JLabel("Tiền thừa trả khách: 0 đ", JLabel.CENTER);
        lblTienThua.setOpaque(true);
        lblTienThua.setBackground(new Color(236, 253, 245));
        lblTienThua.setForeground(new Color(22, 163, 74));
        lblTienThua.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTienThua.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(167, 243, 208)), new EmptyBorder(14, 16, 14, 16)));

        txtGhiChuThuNgan = new JTextField();
        txtGhiChuThuNgan.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        txtGhiChuThuNgan.setPreferredSize(new Dimension(0, 38));
        txtGhiChuThuNgan.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border), new EmptyBorder(0, 12, 0, 12)));

        top.add(lbl);
        top.add(txtTienKhachDua);
        top.add(pnlQuick);
        top.add(lblTienThua);
        top.add(new JLabel("Ghi chú thu ngân:"));
        top.add(txtGhiChuThuNgan);

        p.add(top, BorderLayout.NORTH);
        return p;
    }

    private JPanel taoTabChuyenKhoan(Color border) {
        JPanel p = new JPanel(new BorderLayout(20, 12));
        p.setOpaque(false);

        JPanel qrCol = new JPanel(new BorderLayout(0, 8));
        qrCol.setOpaque(false);

        lblQRCode = new JLabel("Đang tạo mã QR...", JLabel.CENTER);
        lblQRCode.setPreferredSize(new Dimension(210, 210));
        lblQRCode.setBorder(BorderFactory.createLineBorder(border));
        lblQRCode.setOpaque(true);
        lblQRCode.setBackground(Color.WHITE);

        JButton btnReloadQR = new JButton("↻ Tải lại mã QR");
        btnReloadQR.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnReloadQR.setBackground(Color.WHITE);
        btnReloadQR.setForeground(colorBlue);
        btnReloadQR.setFocusPainted(false);
        btnReloadQR.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border), new EmptyBorder(5, 10, 5, 10)));
        btnReloadQR.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnReloadQR.addActionListener(e -> taiMaQRChuyenKhoan(lblInvCode.getText(), tongThanhToanHienTai));

        qrCol.add(lblQRCode, BorderLayout.CENTER);
        qrCol.add(btnReloadQR, BorderLayout.SOUTH);

        JPanel info = new JPanel(new GridLayout(0, 1, 0, 8));
        info.setOpaque(false);
        info.add(new JLabel("<html><b>Ngân hàng:</b> " + BANK_NAME + "</html>"));
        info.add(new JLabel("<html><b>Số tài khoản:</b> " + BANK_ACCOUNT_NO + "</html>"));
        info.add(new JLabel("<html><b>Chủ tài khoản:</b> " + BANK_ACCOUNT_NAME + "</html>"));

        lblCKSoTien = new JLabel("Số tiền: 0 đ");
        lblCKSoTien.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblCKSoTien.setForeground(colorBlue);

        lblCKNoiDung = new JLabel("Nội dung CK: TT ---");
        lblQRStatus = new JLabel(" ");
        lblQRStatus.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        lblQRStatus.setForeground(textGray);

        chkDaNhanCK = new JCheckBox("Đã nhận được tiền chuyển khoản");
        chkDaNhanCK.setOpaque(false);
        chkDaNhanCK.setFocusPainted(false);
        chkDaNhanCK.setFont(new Font("Segoe UI", Font.BOLD, 13));

        info.add(lblCKSoTien);
        info.add(lblCKNoiDung);
        info.add(lblQRStatus);
        info.add(chkDaNhanCK);

        JPanel wrap = new JPanel(new BorderLayout(20, 0));
        wrap.setOpaque(false);
        wrap.add(qrCol, BorderLayout.WEST);
        wrap.add(info, BorderLayout.CENTER);
        p.add(wrap, BorderLayout.NORTH);
        return p;
    }

    private JPanel taoTabTraGop(Color border) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);

        JPanel form = new JPanel(new GridLayout(0, 2, 14, 12));
        form.setOpaque(false);

        cboDoiTac = new JComboBox<>(new String[] { "HD Saison", "Home Credit", "FE Credit", "Mcredit" });
        cboKyHan = new JComboBox<>(new String[] { "6 tháng", "9 tháng", "12 tháng", "18 tháng", "24 tháng" });
        txtTraTruoc = new JTextField("0");
        lblConLai = new JLabel("0 đ");
        lblGopMoiThang = new JLabel("0 đ / tháng");
        lblGopMoiThang.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblGopMoiThang.setForeground(colorBlue);

        Runnable tinhTraGop = () -> {
            long traTruoc = parseSo(txtTraTruoc.getText());
            long conLai = Math.max(0, tongThanhToanHienTai - traTruoc);
            int thang = Integer.parseInt(cboKyHan.getSelectedItem().toString().split(" ")[0]);
            NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
            lblConLai.setText(nf.format(conLai) + " đ");
            lblGopMoiThang.setText(nf.format(tinhGopMoiThang(conLai, thang)) + " đ / tháng");
        };
        cboKyHan.addActionListener(e -> tinhTraGop.run());
        txtTraTruoc.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { tinhTraGop.run(); }
            public void removeUpdate(DocumentEvent e) { tinhTraGop.run(); }
            public void changedUpdate(DocumentEvent e) { tinhTraGop.run(); }
        });

        form.add(new JLabel("Đối tác tài chính:"));      form.add(cboDoiTac);
        form.add(new JLabel("Kỳ hạn trả góp:"));         form.add(cboKyHan);
        form.add(new JLabel("Tiền trả trước (VNĐ):"));   form.add(txtTraTruoc);
        form.add(new JLabel("Số tiền còn lại:"));        form.add(lblConLai);
        form.add(new JLabel("Tiền góp dự kiến:"));       form.add(lblGopMoiThang);

        p.add(form, BorderLayout.NORTH);
        return p;
    }

    private void moTrangThanhToan() {
        if (banHangDAO.layMaCaDangMo() == null) {
            JOptionPane.showMessageDialog(this,
                    "Chưa có ca làm việc đang mở! Vui lòng bấm 'Mở ca' ở thanh trên cùng trước khi thanh toán.",
                    "Chưa mở ca làm việc", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Hóa đơn chưa có sản phẩm nào!", "Thông báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        capNhatTongTien();
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        Color green = new Color(22, 163, 74);

        String maHD = lblInvCode.getText();
        String ngayLap = (lblInvDate != null && !lblInvDate.getText().isBlank())
                ? lblInvDate.getText()
                : LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        String tenKH = (currentKhachHang != null) ? currentKhachHang.getTenKH() : "Khách hàng vãng lai";

        lblTTMaHDVal.setText(maHD);
        lblTTNgayLapVal.setText(ngayLap);
        lblTTNhanVienVal.setText(tenNVHienTai);
        lblTTKhachHangVal.setText(tenKH);

        boolean coGiaoHang = chkDelivery.isSelected();
        if (coGiaoHang) {
            String addr = txtAddress.getText().trim();
            if (addr.isEmpty() || addr.equals("Nhập địa chỉ / ghi chú giao hàng...")) {
                addr = "Có yêu cầu giao & lắp đặt";
            }
            lblTTGiaoHangVal.setText(addr.length() > 26 ? addr.substring(0, 25) + "…" : addr);
            lblTTGiaoHangVal.setToolTipText(addr);
        }
        pnlTTGiaoHangRow.setVisible(coGiaoHang);

        lblTTTamTinhVal.setText(nf.format(tamTinhHienTai) + " đ");

        if (giamTuKMHienTai > 0) {
            lblTTKhuyenMaiKey.setText(moTaKMHienTai);
            lblTTKhuyenMaiVal.setText("-" + nf.format(giamTuKMHienTai) + " đ");
            lblTTKhuyenMaiVal.setForeground(green);
        } else {
            lblTTKhuyenMaiKey.setText("Khuyến mãi");
            lblTTKhuyenMaiVal.setText("0 đ");
            lblTTKhuyenMaiVal.setForeground(textDark);
        }

        if (giamTuHangHienTai > 0) {
            lblTTUuDaiHangKey.setText(moTaHangHienTai);
            lblTTUuDaiHangVal.setText("-" + nf.format(giamTuHangHienTai) + " đ");
            lblTTUuDaiHangVal.setForeground(green);
        } else {
            lblTTUuDaiHangKey.setText("Ưu đãi thành viên");
            lblTTUuDaiHangVal.setText("0 đ");
            lblTTUuDaiHangVal.setForeground(textDark);
        }

        lblTTTran70Note.setVisible(coGioiHan70);
        lblTTTongTien.setText(nf.format(tongThanhToanHienTai) + " đ");

        lblCKSoTien.setText("Số tiền: " + nf.format(tongThanhToanHienTai) + " đ");
        lblCKNoiDung.setText("Nội dung CK: TT " + maHD);

        taiMaQRChuyenKhoan(maHD, tongThanhToanHienTai);

        txtTienKhachDua.setText("");
        txtGhiChuThuNgan.setText("");
        txtTraTruoc.setText("0");
        chkDaNhanCK.setSelected(false);
        tinhTienThua();
        chonTabThanhToan("Tiền mặt");

        pnlManHinhThanhToan.revalidate();
        pnlManHinhThanhToan.repaint();
        mainCardLayout.show(this, "THANH_TOAN");
    }

    private void taiMaQRChuyenKhoan(String maHD, long soTien) {
        final int token = qrRequestSeq.incrementAndGet();
        lblQRCode.setIcon(null);
        lblQRCode.setText("Đang tải mã QR...");
        if (lblQRStatus != null) {
            lblQRStatus.setForeground(textGray);
            lblQRStatus.setText("Đang tạo mã VietQR động...");
        }

        new SwingWorker<Object[], Void>() {
            @Override
            protected Object[] doInBackground() {
                BufferedImage img = taiAnhVietQRDong(maHD, soTien);
                if (img != null) {
                    return new Object[] { scaleGiuTiLe(img, 198, 198), Boolean.TRUE };
                }
                BufferedImage fallback = taiAnhQRFallback();
                if (fallback != null) {
                    return new Object[] { scaleGiuTiLe(fallback, 198, 198), Boolean.FALSE };
                }
                return null;
            }

            @Override
            protected void done() {
                if (token != qrRequestSeq.get()) return;
                try {
                    Object[] result = get();
                    if (result != null && result[0] instanceof ImageIcon icon) {
                        boolean isDynamic = Boolean.TRUE.equals(result[1]);
                        lblQRCode.setText("");
                        lblQRCode.setIcon(icon);
                        if (lblQRStatus != null) {
                            if (isDynamic) {
                                lblQRStatus.setForeground(new Color(22, 163, 74));
                                lblQRStatus.setText("✓ Mã VietQR động (tự điền số tiền & nội dung)");
                            } else {
                                lblQRStatus.setForeground(new Color(217, 119, 6));
                                lblQRStatus.setText("⚠ Chế độ offline: dùng QR tĩnh (nhập tay số tiền & nội dung)");
                            }
                        }
                    } else {
                        lblQRCode.setIcon(null);
                        lblQRCode.setText("Không thể tải mã QR");
                        if (lblQRStatus != null) {
                            lblQRStatus.setForeground(new Color(220, 38, 38));
                            lblQRStatus.setText("Không tải được QR và chưa có ảnh QR dự phòng");
                        }
                    }
                } catch (Exception ex) {
                    lblQRCode.setIcon(null);
                    lblQRCode.setText("Không thể tải mã QR");
                }
            }
        }.execute();
    }

    private BufferedImage taiAnhVietQRDong(String maHD, long soTien) {
        HttpURLConnection conn = null;
        try {
            String addInfo = URLEncoder.encode("TT " + maHD, StandardCharsets.UTF_8).replace("+", "%20");
            String accName = URLEncoder.encode(BANK_ACCOUNT_NAME, StandardCharsets.UTF_8).replace("+", "%20");
            String urlStr = "https://img.vietqr.io/image/" + BANK_BIN + "-" + BANK_ACCOUNT_NO
                    + "-qr_only.png?amount=" + Math.max(0, soTien)
                    + "&addInfo=" + addInfo + "&accountName=" + accName;

            conn = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
            conn.setRequestProperty("Accept", "image/png,image/*;q=0.8");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(7000);
            conn.setInstanceFollowRedirects(true);

            if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                return ImageIO.read(conn.getInputStream());
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    private BufferedImage taiAnhQRFallback() {
        try {
            URL res = getClass().getResource(FALLBACK_QR_RESOURCE);
            if (res != null) return ImageIO.read(res);
            Path localPath = Path.of("src/image/qr_chuyenkhoan.png");
            if (Files.exists(localPath)) return ImageIO.read(localPath.toFile());
        } catch (Exception ignored) {
        }
        return null;
    }

    private ImageIcon scaleGiuTiLe(BufferedImage src, int maxW, int maxH) {
        double scale = Math.min((double) maxW / src.getWidth(), (double) maxH / src.getHeight());
        int w = Math.max(1, (int) Math.round(src.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(src.getHeight() * scale));
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = dst.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(src, 0, 0, w, h, null);
        g2.dispose();
        return new ImageIcon(dst);
    }

    private void xuLyXacNhanThanhToan() {
        if ("Tiền mặt".equals(phuongThucDangChon)) {
            if (parseSo(txtTienKhachDua.getText()) < tongThanhToanHienTai) {
                JOptionPane.showMessageDialog(this, "Tiền khách đưa chưa đủ!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
                txtTienKhachDua.requestFocus();
                return;
            }
        } else if ("Chuyển khoản".equals(phuongThucDangChon)) {
            if (!chkDaNhanCK.isSelected()) {
                JOptionPane.showMessageDialog(this, "Vui lòng tick xác nhận đã nhận tiền chuyển khoản!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
        } else if ("Trả góp".equals(phuongThucDangChon)) {
            if (currentKhachHang == null) {
                JOptionPane.showMessageDialog(this, "Thanh toán trả góp cần chọn thông tin khách hàng!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (parseSo(txtTraTruoc.getText()) >= tongThanhToanHienTai) {
                JOptionPane.showMessageDialog(this, "Tiền trả trước phải nhỏ hơn tổng thanh toán!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }

        // Gom danh sách sản phẩm trong tableModel
        Object[][] chiTiet = new Object[tableModel.getRowCount()][6];
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            for (int c = 0; c < 6; c++) {
                chiTiet[i][c] = tableModel.getValueAt(i, c);
            }
        }

        String maHD = lblInvCode.getText();
        String maKH = (currentKhachHang != null) ? currentKhachHang.getId() : null;
        String maKM = (currentKhuyenMai != null) ? currentKhuyenMai.getMaKM() : null;
        String maCa = banHangDAO.layMaCaDangMo();
        if (maCa == null || maCa.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Chưa có ca làm việc đang mở! Không thể lưu hóa đơn khi chưa mở ca.",
                    "Chưa mở ca làm việc", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean yeuCauGiao = chkDelivery.isSelected();
        String ghiChuGiao = (yeuCauGiao && !txtAddress.getText().equals(" Nhập địa chỉ / ghi chú giao hàng..."))
                ? txtAddress.getText().trim() : null;

        String doiTac = null;
        int kyHan = 0;
        BigDecimal traTruocBD = BigDecimal.ZERO;
        BigDecimal gopThangBD = BigDecimal.ZERO;
        BigDecimal conLaiBD = BigDecimal.ZERO;
        if ("Trả góp".equals(phuongThucDangChon)) {
            doiTac = cboDoiTac.getSelectedItem().toString();
            kyHan = Integer.parseInt(cboKyHan.getSelectedItem().toString().split(" ")[0]);
            long traTruoc = parseSo(txtTraTruoc.getText());
            long conLai = Math.max(0, tongThanhToanHienTai - traTruoc);
            long gopThang = tinhGopMoiThang(conLai, kyHan);
            traTruocBD = BigDecimal.valueOf(traTruoc);
            conLaiBD = BigDecimal.valueOf(conLai);
            gopThangBD = BigDecimal.valueOf(gopThang);
        }

        String loi = banHangDAO.thanhToanHoaDon(
                maHD, maNVHienTai, maKH, maKM, maCa,
                BigDecimal.valueOf(tamTinhHienTai),
                BigDecimal.valueOf(khuyenMaiHienTai),
                BigDecimal.valueOf(tongThanhToanHienTai),
                phuongThucDangChon, yeuCauGiao, ghiChuGiao, chiTiet,
                doiTac, kyHan, traTruocBD, gopThangBD, conLaiBD
        );

        if (loi != null) {
            JOptionPane.showMessageDialog(this, loi, "Thanh toán thất bại", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (chkInHoaDon.isSelected()) {
            hienThiPopUpHoaDon();
        } else {
            JOptionPane.showMessageDialog(this, "Thanh toán thành công hóa đơn " + maHD + " (" + phuongThucDangChon + ")!");
            resetSauThanhToan();
            mainCardLayout.show(this, "BAN_HANG");
        }
    }

    private void xoaTatCaSanPham() {
        int soDong = tableModel.getRowCount();
        if (soDong == 0) return;

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc muốn xóa tất cả " + soDong + " sản phẩm khỏi hóa đơn?",
                "Xác nhận xóa tất cả",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            tableModel.setRowCount(0);
            tonKhoMap.clear();
            danhMucSPMap.clear();
            capNhatTongTien();
            SwingUtilities.invokeLater(() -> txtUnifiedSearch.requestFocusInWindow());
        }
    }

    private void xuLyEnterTimHoacQuet() {
        String code = txtUnifiedSearch.getText().trim();
        if (code.isEmpty() || code.equals(PRODUCT_PLACEHOLDER.trim())) return;

        // 1. Ưu tiên tìm chính xác theo mã vạch
        SanPham sp = sanPhamDAO.timTheoMaVach(code);

        // 2. Fallback: tìm chính xác theo mã SKU
        if (sp == null) {
            sp = sanPhamDAO.timTheoMa(code.toUpperCase(Locale.ROOT));
        }

        // 3. Fallback: nếu popup gợi ý chỉ còn đúng 1 sản phẩm thì chọn luôn
        if (sp == null && listProductModel.getSize() == 1) {
            sp = listProductModel.getElementAt(0);
        }

        if (sp == null || !sp.isTrangThai()) {
            Toolkit.getDefaultToolkit().beep();
            JOptionPane.showMessageDialog(this,
                    "Không tìm thấy sản phẩm đang kinh doanh với mã: " + code,
                    "Không tìm thấy", JOptionPane.WARNING_MESSAGE);
            txtUnifiedSearch.selectAll();
            txtUnifiedSearch.requestFocusInWindow();
            return;
        }

        chonSanPham(sp);
        SwingUtilities.invokeLater(() -> txtUnifiedSearch.requestFocusInWindow());
    }

    private void xuLyMaVachQuetToanCuc(String code) {
        SanPham sp = sanPhamDAO.timTheoMaVach(code);
        if (sp == null) {
            sp = sanPhamDAO.timTheoMa(code.toUpperCase(Locale.ROOT));
        }
        if (sp == null || !sp.isTrangThai()) {
            Toolkit.getDefaultToolkit().beep();
            JOptionPane.showMessageDialog(this,
                    "Không tìm thấy sản phẩm đang kinh doanh với mã vạch: " + code,
                    "Không tìm thấy", JOptionPane.WARNING_MESSAGE);
            return;
        }
        chonSanPham(sp);
    }

    private void dangKyBoQuetMaVach() {
        if (barcodeDispatcher != null) return;
        barcodeDispatcher = e -> {
            if (e.getID() != KeyEvent.KEY_TYPED) return false;
            if (!pnlManHinhBanHang.isShowing()) return false;
            Window activeWin = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
            if (activeWin != SwingUtilities.getWindowAncestor(this)) return false;

            Component focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            if (focusOwner instanceof javax.swing.text.JTextComponent) {
                barcodeBuffer.setLength(0);
                return false;
            }

            char ch = e.getKeyChar();
            long now = System.currentTimeMillis();
            if (now - lastBarcodeKeyTime > 80) {
                barcodeBuffer.setLength(0);
            }
            lastBarcodeKeyTime = now;

            if (ch == '\n' || ch == '\r') {
                if (barcodeBuffer.length() >= 4) {
                    String scanned = barcodeBuffer.toString().trim();
                    barcodeBuffer.setLength(0);
                    SwingUtilities.invokeLater(() -> xuLyMaVachQuetToanCuc(scanned));
                    return true;
                }
                barcodeBuffer.setLength(0);
                return false;
            }

            if (!Character.isISOControl(ch)) {
                barcodeBuffer.append(ch);
            }
            return false;
        };
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(barcodeDispatcher);
    }

    private void huyBoQuetMaVach() {
        if (barcodeDispatcher != null) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(barcodeDispatcher);
            barcodeDispatcher = null;
            barcodeBuffer.setLength(0);
        }
    }

    private void taiLaiCache() {
        try { dsKhachHangCache = khachHangDAO.layTatCa(); } catch (Exception ignored) {}
        try { dsSanPhamCache = sanPhamDAO.layTatCa(); } catch (Exception ignored) {}
        taiDanhSachKhuyenMaiHieuLuc();
    }

    private void taiDanhSachKhuyenMaiHieuLuc() {
        List<KhuyenMai> active = new ArrayList<>();
        try {
            ArrayList<KhuyenMai> dsKM = khuyenMaiDAO.getalltblKhuyenMai();
            for (KhuyenMai km : dsKM) {
                if (km.kiemTraTrangThaiHieuLuc()) {
                    active.add(km);
                }
            }
        } catch (Exception ignored) {
        }
        this.dsKhuyenMaiHieuLuc = active;
    }

    private void resetSauThanhToan() {
        tableModel.setRowCount(0);
        tonKhoMap.clear();
        danhMucSPMap.clear();
        currentKhachHang = null;
        if (pnlCustSelected != null) pnlCustSelected.setVisible(false);
        if (txtSearchCust != null) {
            txtSearchCust.setText(PLACEHOLDER);
            txtSearchCust.setForeground(Color.GRAY);
        }
        if (radVangLai != null) radVangLai.setSelected(false);
        if (pnlCustCenter != null) pnlCustCenter.setVisible(true);
        if (chkDelivery != null) chkDelivery.setSelected(false);
        if (txtAddress != null) {
            txtAddress.setEnabled(false);
            txtAddress.setText(" Nhập địa chỉ / ghi chú giao hàng...");
            txtAddress.setForeground(Color.GRAY);
        }
        currentKhuyenMai = null;
        giamTuKMHienTai = 0;
        moTaKMHienTai = "";
        giamTuHangHienTai = 0;
        moTaHangHienTai = "";
        coGioiHan70 = false;
        if (lblInvCode != null) lblInvCode.setText(banHangDAO.phatSinhMaHoaDonMoi());
        if (lblInvDate != null) lblInvDate.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        taiLaiCache();
        capNhatTongTien();
    }

    private long tinhGopMoiThang(long conLai, int soThang) {
        if (conLai <= 0 || soThang <= 0) return 0;
        return BigDecimal.valueOf(conLai)
                .divide(BigDecimal.valueOf(soThang), 0, RoundingMode.CEILING)
                .longValue();
    }

    private void tinhTienThua() {
        long dua = parseSo(txtTienKhachDua.getText());
        long thua = dua - tongThanhToanHienTai;
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        if (thua >= 0) {
            lblTienThua.setBackground(new Color(236, 253, 245));
            lblTienThua.setForeground(new Color(22, 163, 74));
            lblTienThua.setText("Tiền thừa trả khách: " + nf.format(thua) + " đ");
        } else {
            lblTienThua.setBackground(new Color(254, 226, 226));
            lblTienThua.setForeground(new Color(220, 38, 38));
            lblTienThua.setText("Còn thiếu: " + nf.format(-thua) + " đ");
        }
    }

    private long parseSo(String s) {
        try {
            String clean = s.replaceAll("[^0-9]", "");
            return clean.isEmpty() ? 0 : Long.parseLong(clean);
        } catch (Exception e) {
            return 0;
        }
    }
}