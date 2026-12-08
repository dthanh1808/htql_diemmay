package ui;

import java.awt.*;
import java.awt.event.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;

import com.toedter.calendar.JDateChooser;

import connect.PhienDangNhap;
import dao.PhieuBaoHanh_DAO;
import entity.HoaDon;
import entity.KhachHang;
import entity.NhanVien;
import entity.PhieuBaoHanh;
import entity.SanPham;

public class PNL_BaoHanh extends JPanel {
    private Color bgMain = new Color(245, 247, 250);
    private Color bgWhite = Color.WHITE;
    private Color textDark = new Color(30, 30, 30);
    private Color textGray = new Color(130, 130, 130);
    private Color colorBlue = new Color(37, 99, 235);
    private Color bgHover = new Color(239, 246, 255);

    private CardLayout cardLayout;
    private JPanel pnlCardContainer;

    private JTable table;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> rowSorter;
    private final PhieuBaoHanh_DAO phieuBaoHanhDAO = new PhieuBaoHanh_DAO();

    private JTextField txtSearch;
    private JComboBox<String> cbStatus;
    private JComboBox<String> cbType;
    private JDateChooser txtDate; 
    
    private final String SEARCH_PLACEHOLDER = " Tìm mã phiếu, mã đơn hàng, tên khách hàng...";
    private String maNVHienTai = PhienDangNhap.getMaNV();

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

    class ActionRenderer extends JPanel implements TableCellRenderer {
        private JButton btnView = new JButton("Xem");
        private JButton btnEdit = new JButton("Sửa");

        public ActionRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 4, 6));
            setOpaque(true);
            styleTableButton(btnView, colorBlue, new Color(239, 246, 255)); 
            styleTableButton(btnEdit, new Color(220, 38, 38), new Color(254, 226, 226)); 
            add(btnView);
            add(btnEdit);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    class ActionEditor extends DefaultCellEditor {
        private JPanel panel;
        private JButton btnView;
        private JButton btnEdit;
        private int currentRow;

        public ActionEditor() {
            super(new JCheckBox());
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 6));
            btnView = new JButton("Xem");
            btnEdit = new JButton("Sửa");
            styleTableButton(btnView, colorBlue, new Color(239, 246, 255)); 
            styleTableButton(btnEdit, new Color(220, 38, 38), new Color(254, 226, 226)); 

            btnView.addActionListener(e -> {
                fireEditingStopped();
                hienThiChiTiet(currentRow, false); 
            });
            
            btnEdit.addActionListener(e -> {
                fireEditingStopped();
                hienThiChiTiet(currentRow, true); 
            });

            panel.add(btnView);
            panel.add(btnEdit);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            this.currentRow = row;
            panel.setBackground(table.getSelectionBackground());
            return panel;
        }
        @Override
        public Object getCellEditorValue() { return ""; }
    }

    public PNL_BaoHanh() {
        setLayout(new BorderLayout());
        setBackground(bgMain);
        setBorder(new EmptyBorder(12, 15, 12, 15));

        cardLayout = new CardLayout();
        pnlCardContainer = new JPanel(cardLayout);
        pnlCardContainer.setOpaque(false);

        pnlCardContainer.add(createDanhSachPanel(), "DANH_SACH");
        pnlCardContainer.add(createLapPhieuPanel(), "LAP_PHIEU");

        add(pnlCardContainer, BorderLayout.CENTER);
        loadData();
        cardLayout.show(pnlCardContainer, "DANH_SACH");
    }

    private JPanel createDanhSachPanel() {
        JPanel pnlDanhSach = new JPanel(new BorderLayout(0, 12));
        pnlDanhSach.setOpaque(false);

        JPanel pnlMainNorth = new JPanel(new BorderLayout(0, 10));
        pnlMainNorth.setOpaque(false);

        RoundedPanel pnlFilter = new RoundedPanel(12, bgWhite);
        pnlFilter.setLayout(new BorderLayout(8, 0));
        pnlFilter.setBorder(new EmptyBorder(10, 12, 10, 12));

        JPanel pnlSearchBox = new JPanel(new BorderLayout(6, 0));
        pnlSearchBox.setBackground(Color.WHITE);
        pnlSearchBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 224, 230)),
            new EmptyBorder(0, 8, 0, 8)
        ));
        pnlSearchBox.setPreferredSize(new Dimension(300, 32)); 

        JLabel lblSearchIcon = new JLabel();
        setCustomIcon(lblSearchIcon, "/icon/ic_timkiem.png", 14, 14);

        txtSearch = new JTextField(SEARCH_PLACEHOLDER);
        txtSearch.setForeground(textGray);
        txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 12)); 
        txtSearch.setBorder(null);
        pnlSearchBox.add(lblSearchIcon, BorderLayout.WEST);
        pnlSearchBox.add(txtSearch, BorderLayout.CENTER);

        JPanel pnlFilterControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlFilterControls.setOpaque(false);

        cbStatus = new JComboBox<>(new String[]{
            "Trạng thái: Tất cả", "Đang tiếp nhận", "Đang xử lý", "Đã hoàn thành", "Từ chối"
        });
        cbStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cbStatus.setBackground(Color.WHITE);
        cbStatus.setPreferredSize(new Dimension(145, 32));

        cbType = new JComboBox<>(new String[]{
            "Loại: Tất cả", "Bảo hành chính hãng", "Sửa chữa dịch vụ"
        });
        cbType.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cbType.setBackground(Color.WHITE);
        cbType.setPreferredSize(new Dimension(155, 32));
        
        txtDate = new JDateChooser();
        txtDate.setDateFormatString("dd/MM/yyyy"); 
        txtDate.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtDate.setPreferredSize(new Dimension(130, 32));
        
        JTextField dateEditor = (JTextField) txtDate.getDateEditor().getUiComponent();
        dateEditor.setBackground(Color.WHITE);

        JButton btnClearFilter = createFlatButton("Xóa bộ lọc", Color.WHITE, new Color(220, 38, 38), new Color(220, 38, 38));
        btnClearFilter.setPreferredSize(new Dimension(90, 32));

        pnlFilterControls.add(cbStatus);
        pnlFilterControls.add(cbType);
        pnlFilterControls.add(txtDate);
        pnlFilterControls.add(btnClearFilter); 

        pnlFilter.add(pnlSearchBox, BorderLayout.WEST); 
        pnlFilter.add(pnlFilterControls, BorderLayout.EAST); 
        pnlMainNorth.add(pnlFilter, BorderLayout.NORTH);

        JPanel pnlActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)); 
        pnlActions.setOpaque(false);
        
        JButton btnCreate = createFlatButton("+ Tạo phiếu bảo hành", colorBlue, Color.WHITE, colorBlue);
        btnCreate.setPreferredSize(new Dimension(160, 36));
        btnCreate.setFont(new Font("Segoe UI", Font.BOLD, 13));
        
        btnCreate.addActionListener(e -> cardLayout.show(pnlCardContainer, "LAP_PHIEU"));

        pnlActions.add(btnCreate);
        pnlMainNorth.add(pnlActions, BorderLayout.CENTER); 
        pnlDanhSach.add(pnlMainNorth, BorderLayout.NORTH);

        txtSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilters(); }
            public void removeUpdate(DocumentEvent e) { applyFilters(); }
            public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });

        txtSearch.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (txtSearch.getText().equals(SEARCH_PLACEHOLDER)) {
                    txtSearch.setText("");
                    txtSearch.setForeground(textDark);
                }
            }
            public void focusLost(FocusEvent e) {
                if (txtSearch.getText().trim().isEmpty()) {
                    txtSearch.setText(SEARCH_PLACEHOLDER);
                    txtSearch.setForeground(textGray);
                }
            }
        });

        cbStatus.addActionListener(e -> applyFilters());
        cbType.addActionListener(e -> applyFilters());

        txtDate.addPropertyChangeListener(new PropertyChangeListener() {
            @Override
            public void propertyChange(PropertyChangeEvent evt) {
                if ("date".equals(evt.getPropertyName())) {
                    applyFilters();
                }
            }
        });

        btnClearFilter.addActionListener(e -> {
            txtSearch.setText(SEARCH_PLACEHOLDER);
            txtSearch.setForeground(textGray);
            txtDate.setDate(null); 
            cbStatus.setSelectedIndex(0);
            cbType.setSelectedIndex(0);
            if (rowSorter != null) {
                rowSorter.setRowFilter(null);
            }
        });

        RoundedPanel pnlTableContainer = new RoundedPanel(12, bgWhite);
        pnlTableContainer.setLayout(new BorderLayout(0, 10));
        pnlTableContainer.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel pnlTabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 25, 0));
        pnlTabs.setOpaque(false);
        pnlTabs.setBorder(new MatteBorder(0, 0, 1, 0, new Color(230, 232, 235)));

        JLabel lblTab1 = new JLabel("Danh sách phiếu bảo hành");
        lblTab1.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTab1.setForeground(colorBlue);
        lblTab1.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, colorBlue),
            new EmptyBorder(0, 0, 8, 0)
        ));
        pnlTabs.add(lblTab1);
        pnlTableContainer.add(pnlTabs, BorderLayout.NORTH);

        String[] columns = {"STT", "Mã phiếu", "Mã HĐ", "Ngày tạo", "Khách hàng", "Sản phẩm", "Loại bảo hành", "Trạng thái", "Thao tác"};
        tableModel = new DefaultTableModel(null, columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 8;
            }
        };

        table = new JTable(tableModel);
        rowSorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(rowSorter);

        table.setRowHeight(40); 
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(240, 240, 240));
        table.setSelectionBackground(bgHover);
        table.setSelectionForeground(textDark);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        table.getTableHeader().setBackground(new Color(248, 250, 252));
        table.getTableHeader().setForeground(textDark);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setPreferredSize(new Dimension(0, 36));
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(230, 230, 230)));
        table.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(centerRenderer);

        table.getColumnModel().getColumn(0).setPreferredWidth(40);   
        table.getColumnModel().getColumn(1).setPreferredWidth(85);
        table.getColumnModel().getColumn(2).setPreferredWidth(110);
        table.getColumnModel().getColumn(3).setPreferredWidth(95);  
        table.getColumnModel().getColumn(4).setPreferredWidth(150);  
        table.getColumnModel().getColumn(5).setPreferredWidth(170);  
        table.getColumnModel().getColumn(6).setPreferredWidth(140);  
        table.getColumnModel().getColumn(7).setPreferredWidth(125);  
        table.getColumnModel().getColumn(8).setPreferredWidth(115);  

        table.getColumnModel().getColumn(8).setCellRenderer(new ActionRenderer());
        table.getColumnModel().getColumn(8).setCellEditor(new ActionEditor());

        JScrollPane scrollTable = new JScrollPane(table);
        scrollTable.setBorder(BorderFactory.createLineBorder(new Color(230, 232, 235)));
        scrollTable.getViewport().setBackground(bgWhite);
        pnlTableContainer.add(scrollTable, BorderLayout.CENTER);

        pnlDanhSach.add(pnlTableContainer, BorderLayout.CENTER);
        return pnlDanhSach;
    }

    private JPanel createLapPhieuPanel() {
        RoundedPanel pnlLapPhieu = new RoundedPanel(12, bgWhite);
        pnlLapPhieu.setLayout(new BorderLayout(0, 15));
        pnlLapPhieu.setBorder(new EmptyBorder(20, 25, 20, 25));

        JLabel lblFormTitle = new JLabel("Lập Phiếu Bảo Hành Mới");
        lblFormTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblFormTitle.setForeground(textDark);
        pnlLapPhieu.add(lblFormTitle, BorderLayout.NORTH);

        JPanel pnlBody = new JPanel();
        pnlBody.setLayout(new BoxLayout(pnlBody, BoxLayout.Y_AXIS));
        pnlBody.setBackground(bgWhite);

        JPanel pnlVerifyCard = new JPanel(new BorderLayout(0, 10));
        pnlVerifyCard.setBackground(new Color(248, 250, 252));
        pnlVerifyCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 224, 230)),
            new EmptyBorder(12, 12, 12, 12)
        ));
        pnlVerifyCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

        JLabel lblVerifyTitle = new JLabel("1. Xác thực thông tin sản phẩm (Nhập Mã hóa đơn hoặc Số Serial)");
        lblVerifyTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblVerifyTitle.setForeground(colorBlue);

        JPanel pnlVerifyInput = new JPanel(new BorderLayout(10, 0));
        pnlVerifyInput.setOpaque(false);
        JTextField txtInputKey = new JTextField();
        txtInputKey.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        
        JButton btnCheck = createFlatButton("Kiểm tra", colorBlue, Color.WHITE, colorBlue);
        btnCheck.setPreferredSize(new Dimension(100, 32));

        pnlVerifyInput.add(txtInputKey, BorderLayout.CENTER);
        pnlVerifyInput.add(btnCheck, BorderLayout.EAST);

        JLabel lblCheckResult = new JLabel(" ");
        lblCheckResult.setFont(new Font("Segoe UI", Font.BOLD, 12));

        pnlVerifyCard.add(lblVerifyTitle, BorderLayout.NORTH);
        pnlVerifyCard.add(pnlVerifyInput, BorderLayout.CENTER);
        pnlVerifyCard.add(lblCheckResult, BorderLayout.SOUTH);

        pnlBody.add(pnlVerifyCard);
        pnlBody.add(Box.createVerticalStrut(15));

        JPanel pnlFormCard = new JPanel();
        pnlFormCard.setLayout(new BoxLayout(pnlFormCard, BoxLayout.Y_AXIS));
        pnlFormCard.setBackground(bgWhite);
        pnlFormCard.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(220, 224, 230)),
            " 2. Thông tin chi tiết bảo hành ",
            javax.swing.border.TitledBorder.LEFT,
            javax.swing.border.TitledBorder.TOP,
            new Font("Segoe UI", Font.BOLD, 12),
            textDark
        ));

        // Các thông tin cố định load từ hóa đơn
        JTextField txtTenKH = createReadOnlyTextField("");
        JTextField txtSDT = createReadOnlyTextField("");
        JTextField txtDiaChi = createReadOnlyTextField("");
        JComboBox<String> cbChonSP = new JComboBox<>();
        styleComboBox(cbChonSP);
        cbChonSP.setEnabled(false);
        JTextField txtMaSP = createReadOnlyTextField("");
        JTextField txtIMEI = new JTextField();
        txtIMEI.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtIMEI.setEditable(false);
        txtIMEI.setBackground(new Color(245, 247, 250));
        txtIMEI.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 224, 230)),
            new EmptyBorder(4, 8, 4, 8)
        ));

        // Loại bảo hành, Chi phí sửa chữa & Ngày hẹn trả
        JComboBox<String> cbLoaiBH = new JComboBox<>(new String[]{"Bảo hành chính hãng", "Sửa chữa dịch vụ"});
        styleComboBox(cbLoaiBH);
        cbLoaiBH.setEnabled(false);

        JTextField txtChiPhi = new JTextField("0");
        txtChiPhi.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtChiPhi.setEditable(false);
        txtChiPhi.setBackground(new Color(245, 247, 250));
        txtChiPhi.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 224, 230)),
            new EmptyBorder(4, 8, 4, 8)
        ));

        JDateChooser dcNgayHenTra = new JDateChooser();
        dcNgayHenTra.setDateFormatString("dd/MM/yyyy");
        dcNgayHenTra.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        dcNgayHenTra.setEnabled(false);

        // Mô tả sự cố (Nhân viên được nhập)
        JTextArea txtMoTa = new JTextArea();
        txtMoTa.setLineWrap(true);
        txtMoTa.setWrapStyleWord(true);
        txtMoTa.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtMoTa.setBackground(new Color(245, 247, 250));
        txtMoTa.setEditable(false);
        txtMoTa.setBorder(BorderFactory.createLineBorder(new Color(220, 224, 230)));
        JScrollPane scrollMoTa = new JScrollPane(txtMoTa);
        scrollMoTa.setPreferredSize(new Dimension(0, 65));

        pnlFormCard.add(createDetailSectionHeader("Thông tin khách hàng", "/icon/ic_khachhang.png"));
        pnlFormCard.add(createFieldRow("Tên KH:", txtTenKH));
        pnlFormCard.add(createFieldRow("SĐT:", txtSDT));
        pnlFormCard.add(createFieldRow("Địa chỉ:", txtDiaChi));
        pnlFormCard.add(Box.createVerticalStrut(10));

        pnlFormCard.add(createDetailSectionHeader("Thông tin sản phẩm & Bảo hành", "/icon/ic_sanpham.png"));
        pnlFormCard.add(createFieldRow("Sản phẩm:", cbChonSP));
        pnlFormCard.add(createFieldRow("Mã SP:", txtMaSP));
        pnlFormCard.add(createFieldRow("Số Serial:", txtIMEI));
        pnlFormCard.add(createFieldRow("Loại BH:", cbLoaiBH));
        pnlFormCard.add(createFieldRow("Chi phí (đ):", txtChiPhi));
        pnlFormCard.add(createFieldRow("Ngày hẹn trả:", dcNgayHenTra));
        pnlFormCard.add(Box.createVerticalStrut(10));

        pnlFormCard.add(createDetailSectionHeader("Mô tả / Ghi chú", "/icon/ic_baohanh.png"));
        JPanel pnlMoTaRow = new JPanel(new BorderLayout(10, 0));
        pnlMoTaRow.setBackground(bgWhite);
        JLabel lblMoTa = new JLabel("Mô tả sự cố:");
        lblMoTa.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblMoTa.setForeground(textGray);
        lblMoTa.setPreferredSize(new Dimension(80, 25));
        pnlMoTaRow.add(lblMoTa, BorderLayout.WEST);
        pnlMoTaRow.add(scrollMoTa, BorderLayout.CENTER);
        pnlFormCard.add(pnlMoTaRow);

        JScrollPane scrollForm = new JScrollPane(pnlFormCard);
        scrollForm.setBorder(null);
        scrollForm.getViewport().setBackground(bgWhite);

        pnlBody.add(scrollForm);
        pnlLapPhieu.add(pnlBody, BorderLayout.CENTER);

        JPanel pnlBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlBottom.setBackground(bgWhite);

        JButton btnBack = createFlatButton("Quay lại", Color.WHITE, textDark, new Color(210, 214, 220));
        JButton btnCreateTicket = createFlatButton("Tạo phiếu", new Color(22, 163, 74), Color.WHITE, new Color(22, 163, 74));
        btnCreateTicket.setEnabled(false);

        btnBack.addActionListener(e -> cardLayout.show(pnlCardContainer, "DANH_SACH"));

        // Lưu danh sách sản phẩm thuộc hóa đơn vừa tra cứu và thông tin [maHD, maKH, maSKU] đang chọn
        final List<String[]> dsSanPhamHD = new ArrayList<>();
        final String[] thongTinHD = new String[3];

        Runnable capNhatTrangThaiChiPhi = () -> {
            boolean laDichVu = "Sửa chữa dịch vụ".equals(cbLoaiBH.getSelectedItem());
            txtChiPhi.setEditable(laDichVu && cbLoaiBH.isEnabled());
            txtChiPhi.setBackground(laDichVu && cbLoaiBH.isEnabled() ? Color.WHITE : new Color(245, 247, 250));
            if (!laDichVu) txtChiPhi.setText("0");
        };
        cbLoaiBH.addActionListener(ev -> capNhatTrangThaiChiPhi.run());

        Runnable apDungSanPhamDangChon = () -> {
            int idx = cbChonSP.getSelectedIndex();
            if (idx < 0 || idx >= dsSanPhamHD.size()) return;
            String[] data = dsSanPhamHD.get(idx);
            thongTinHD[0] = data[0]; // maHD
            thongTinHD[1] = data[1]; // maKH
            thongTinHD[2] = data[5]; // maSKU

            txtTenKH.setText(data[2] != null ? data[2] : "Khách vãng lai");
            txtSDT.setText(data[3] != null ? data[3] : "---");
            txtDiaChi.setText(data[4] != null ? data[4] : "---");
            txtMaSP.setText(data[5] != null ? data[5] : "");
            txtIMEI.setText(data[9] != null && !data[9].isBlank() ? data[9] : "");
            txtIMEI.setEditable(true);
            txtIMEI.setBackground(Color.WHITE);

            // Kiểm tra hạn bảo hành thật dựa trên ngayLap + thoiGianBaoHanh
            int thangBH = 0;
            try { thangBH = Integer.parseInt(data[8]); } catch (Exception ignored) {}
            LocalDate ngayMua = null;
            try { if (data[7] != null) ngayMua = LocalDate.parse(data[7]); } catch (Exception ignored) {}

            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            if (ngayMua != null && thangBH > 0) {
                LocalDate hanBH = ngayMua.plusMonths(thangBH);
                if (LocalDate.now().isAfter(hanBH)) {
                    lblCheckResult.setText("<html><span style='color:#dc2626;'>Sản phẩm đã hết hạn bảo hành (hết hạn ngày "
                            + hanBH.format(fmt) + "). Đã chuyển sang Sửa chữa dịch vụ!</span></html>");
                    cbLoaiBH.setSelectedItem("Sửa chữa dịch vụ");
                } else {
                    lblCheckResult.setText("<html><span style='color:#16a34a;'>Còn hạn bảo hành đến ngày "
                            + hanBH.format(fmt) + " (" + thangBH + " tháng).</span></html>");
                    cbLoaiBH.setSelectedItem("Bảo hành chính hãng");
                }
            } else {
                lblCheckResult.setText("<html><span style='color:#d97706;'>Sản phẩm không có bảo hành chính hãng. Chuyển sang Sửa chữa dịch vụ.</span></html>");
                cbLoaiBH.setSelectedItem("Sửa chữa dịch vụ");
            }
            capNhatTrangThaiChiPhi.run();
        };

        cbChonSP.addActionListener(ev -> apDungSanPhamDangChon.run());

        btnCheck.addActionListener(e -> {
            String key = txtInputKey.getText().trim();
            if (key.isEmpty()) {
                JOptionPane.showMessageDialog(pnlLapPhieu, "Vui lòng nhập Mã hóa đơn hoặc Số Serial!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
                return;
            }

            List<String[]> found = phieuBaoHanhDAO.layDanhSachSanPhamLapPhieu(key);
            dsSanPhamHD.clear();
            cbChonSP.removeAllItems();

            if (found.isEmpty()) {
                lblCheckResult.setText("<html><span style='color:#dc2626;'>Không tìm thấy hóa đơn / Serial \"" + key + "\" trong CSDL!</span></html>");
                txtTenKH.setText("");
                txtSDT.setText("");
                txtDiaChi.setText("");
                txtMaSP.setText("");
                txtIMEI.setText("");
                txtIMEI.setEditable(false);
                txtIMEI.setBackground(new Color(245, 247, 250));
                thongTinHD[0] = thongTinHD[1] = thongTinHD[2] = null;

                cbChonSP.setEnabled(false);
                cbLoaiBH.setEnabled(false);
                txtChiPhi.setEditable(false);
                txtChiPhi.setText("0");
                dcNgayHenTra.setEnabled(false);
                txtMoTa.setEditable(false);
                txtMoTa.setBackground(new Color(245, 247, 250));
                btnCreateTicket.setEnabled(false);
            } else {
                dsSanPhamHD.addAll(found);
                for (String[] item : dsSanPhamHD) {
                    cbChonSP.addItem("[" + item[5] + "] " + item[6]);
                }
                cbChonSP.setEnabled(dsSanPhamHD.size() > 1);
                cbLoaiBH.setEnabled(true);
                dcNgayHenTra.setEnabled(true);
                dcNgayHenTra.setDate(java.sql.Date.valueOf(LocalDate.now().plusDays(5)));
                txtMoTa.setEditable(true);
                txtMoTa.setBackground(Color.WHITE);
                txtMoTa.setText("");
                btnCreateTicket.setEnabled(true);

                cbChonSP.setSelectedIndex(0);
                apDungSanPhamDangChon.run();
            }
        });

        btnCreateTicket.addActionListener(e -> {
            if (thongTinHD[2] == null) {
                JOptionPane.showMessageDialog(pnlLapPhieu, "Vui lòng kiểm tra hóa đơn hợp lệ trước khi tạo phiếu!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (txtMoTa.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(pnlLapPhieu, "Vui lòng nhập mô tả sự cố bảo hành!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
                return;
            }

            double chiPhi = 0;
            String chiPhiStr = txtChiPhi.getText().trim().replace(".", "").replace(",", "");
            if (!chiPhiStr.isEmpty()) {
                try {
                    chiPhi = Double.parseDouble(chiPhiStr);
                    if (chiPhi < 0) throw new NumberFormatException();
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(pnlLapPhieu, "Chi phí sửa chữa phải là số không âm hợp lệ!", "Cảnh báo", JOptionPane.WARNING_MESSAGE);
                    txtChiPhi.requestFocus();
                    return;
                }
            }

            PhieuBaoHanh phieu = new PhieuBaoHanh();
            phieu.setMaPhieu(phieuBaoHanhDAO.phatSinhMaPhieuMoi());
            phieu.setSoSerial(txtIMEI.getText().trim());
            phieu.setLoaiBaoHanh(cbLoaiBH.getSelectedItem().toString());
            phieu.setNgayTiepNhan(new java.util.Date());
            phieu.setNgayHenTra(dcNgayHenTra.getDate());
            phieu.setChiPhiSuaChua(chiPhi);
            phieu.setGhiChu(txtMoTa.getText().trim());
            phieu.setTrangThai("Đang tiếp nhận");

            SanPham sp = new SanPham();
            sp.setMaSKU(thongTinHD[2]);
            phieu.setSanPham(sp);

            if (thongTinHD[1] != null) {
                KhachHang kh = new KhachHang();
                kh.setMaKH(thongTinHD[1]);
                phieu.setKhachHang(kh);
            }

            HoaDon hd = new HoaDon();
            hd.setMaHD(thongTinHD[0]);
            phieu.setHoaDon(hd);

            NhanVien nv = new NhanVien();
            nv.setMaNV(maNVHienTai);
            phieu.setNhanVien(nv);

            boolean thanhCong = phieuBaoHanhDAO.themPhieuBaoHanh(phieu);
            if (thanhCong) {
                JOptionPane.showMessageDialog(pnlLapPhieu, "Lập phiếu bảo hành thành công (" + phieu.getMaPhieu() + ")!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                loadData();
                cardLayout.show(pnlCardContainer, "DANH_SACH");
            } else {
                JOptionPane.showMessageDialog(pnlLapPhieu, "Lưu phiếu thất bại vào CSDL!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        });

        pnlBottom.add(btnBack);
        pnlBottom.add(btnCreateTicket);
        pnlLapPhieu.add(pnlBottom, BorderLayout.SOUTH);

        return pnlLapPhieu;
    }

    /** Tải danh sách phiếu bảo hành trực tiếp từ SQL Server. */
    private void loadData() {
        if (tableModel == null) return;

        tableModel.setRowCount(0);
        try {
            List<PhieuBaoHanh> ds = phieuBaoHanhDAO.getAll();
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            int stt = 1;

            for (PhieuBaoHanh p : ds) {
                String maHD = p.getHoaDon() != null && p.getHoaDon().getMaHD() != null
                        ? p.getHoaDon().getMaHD() : "";
                String khHienThi = p.getKhachHang() != null && p.getKhachHang().getTenKH() != null && !p.getKhachHang().getTenKH().isBlank()
                        ? p.getKhachHang().getTenKH()
                        : (p.getKhachHang() != null && p.getKhachHang().getMaKH() != null ? p.getKhachHang().getMaKH() : "Khách lẻ");
                String spHienThi = p.getSanPham() != null && p.getSanPham().getTenSP() != null && !p.getSanPham().getTenSP().isBlank()
                        ? p.getSanPham().getTenSP()
                        : (p.getSanPham() != null && p.getSanPham().getMaSKU() != null ? p.getSanPham().getMaSKU() : "");
                String ngayTiepNhan = p.getNgayTiepNhan() != null
                        ? sdf.format(p.getNgayTiepNhan()) : "";
                String trangThai = p.getTrangThai() == null ? "" : p.getTrangThai().trim();
                String trangThaiHienThi = trangThai;

                if (trangThai.equalsIgnoreCase("Đang xử lý") || trangThai.equalsIgnoreCase("Đang tiếp nhận")) {
                    trangThaiHienThi = "<html><span style='background-color:#ffedd5;color:#ea580c;padding:4px 10px;'>● "
                            + trangThai + "</span></html>";
                } else if (trangThai.equalsIgnoreCase("Hoàn thành") || trangThai.equalsIgnoreCase("Đã hoàn thành")) {
                    trangThaiHienThi = "<html><span style='background-color:#dcfce7;color:#16a34a;padding:4px 10px;'>● "
                            + trangThai + "</span></html>";
                } else if (trangThai.equalsIgnoreCase("Từ chối")) {
                    trangThaiHienThi = "<html><span style='background-color:#fee2e2;color:#dc2626;padding:4px 10px;'>● "
                            + trangThai + "</span></html>";
                }

                tableModel.addRow(new Object[]{stt++, p.getMaPhieu(), maHD, ngayTiepNhan,
                        khHienThi, spHienThi, p.getLoaiBaoHanh(), trangThaiHienThi, ""});
            }

            if (rowSorter != null) {
                rowSorter.setRowFilter(null);
                applyFilters();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this,
                    "Không thể tải danh sách phiếu bảo hành từ SQL Server.\n" + ex.getMessage(),
                    "Lỗi tải dữ liệu", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void applyFilters() {
        if (rowSorter == null) return;
        
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        
        String searchText = txtSearch.getText();
        if (!searchText.equals(SEARCH_PLACEHOLDER) && !searchText.trim().isEmpty()) {
            String lowerSearchText = searchText.trim().toLowerCase();
            filters.add(new RowFilter<Object, Object>() {
                @Override
                public boolean include(Entry<?, ?> entry) {
                    return entry.getStringValue(1).toLowerCase().contains(lowerSearchText) ||
                           entry.getStringValue(2).toLowerCase().contains(lowerSearchText) ||
                           entry.getStringValue(4).toLowerCase().contains(lowerSearchText) ||
                           entry.getStringValue(5).toLowerCase().contains(lowerSearchText);
                }
            });
        }

        if (cbStatus.getSelectedIndex() > 0) { 
            String status = cbStatus.getSelectedItem().toString().toLowerCase();
            filters.add(new RowFilter<Object, Object>() {
                @Override
                public boolean include(Entry<?, ?> entry) {
                    return entry.getStringValue(7).toLowerCase().contains(status);
                }
            });
        }

        if (cbType.getSelectedIndex() > 0) { 
            String type = cbType.getSelectedItem().toString().toLowerCase();
            filters.add(new RowFilter<Object, Object>() {
                @Override
                public boolean include(Entry<?, ?> entry) {
                    return entry.getStringValue(6).toLowerCase().contains(type);
                }
            });
        }
        
        if (txtDate.getDate() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            String dateStr = sdf.format(txtDate.getDate());
            filters.add(new RowFilter<Object, Object>() {
                @Override
                public boolean include(Entry<?, ?> entry) {
                    return entry.getStringValue(3).contains(dateStr); 
                }
            });
        }

        if (filters.isEmpty()) {
            rowSorter.setRowFilter(null);
        } else {
            rowSorter.setRowFilter(RowFilter.andFilter(filters));
        }
    }

    private void hienThiChiTiet(int row, boolean startInEditMode) {
        int modelRow = table.convertRowIndexToModel(row);
        String maPhieu = tableModel.getValueAt(modelRow, 1).toString();

        // Lấy dữ liệu thật từ SQL Server theo maPhieu
        String[] ct = phieuBaoHanhDAO.layChiTietPhieu(maPhieu);
        if (ct == null) {
            JOptionPane.showMessageDialog(this, "Không tìm thấy chi tiết phiếu " + maPhieu, "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Thông tin KH và SP chỉ xem (khóa không cho sửa bừa làm lệch hóa đơn)
        JTextField txtTenKH = createReadOnlyTextField(ct[1] != null ? ct[1] : "Khách vãng lai");
        JTextField txtSDT = createReadOnlyTextField(ct[2] != null ? ct[2] : "---");
        JTextField txtDiaChi = createReadOnlyTextField(ct[3] != null ? ct[3] : "---");
        JTextField txtSanPham = createReadOnlyTextField(ct[4] != null ? ct[4] : "");
        JTextField txtMaSP = createReadOnlyTextField(ct[5] != null ? ct[5] : "");
        JTextField txtIMEI = createReadOnlyTextField(ct[6] != null ? ct[6] : "");

        // Các trường được phép cập nhật: Loại BH, Trạng thái, Ghi chú
        JComboBox<String> cbLoaiBH = new JComboBox<>(new String[]{"Bảo hành chính hãng", "Sửa chữa dịch vụ"});
        cbLoaiBH.setSelectedItem(ct[7]);
        styleComboBox(cbLoaiBH);

        JComboBox<String> cbTrangThai = new JComboBox<>(new String[]{"Đang tiếp nhận", "Đang xử lý", "Đã hoàn thành", "Từ chối"});
        cbTrangThai.setSelectedItem(ct[8]);
        styleComboBox(cbTrangThai);

        JTextArea txtGhiChu = new JTextArea(ct[9] != null ? ct[9] : "");
        txtGhiChu.setLineWrap(true);
        txtGhiChu.setWrapStyleWord(true);
        txtGhiChu.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtGhiChu.setBorder(BorderFactory.createLineBorder(new Color(220, 224, 230)));

        JComponent[] editables = {cbLoaiBH, cbTrangThai, txtGhiChu};

        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Phiếu Bảo Hành: " + maPhieu, true);
        dialog.setSize(460, 620);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel pnlWrap = new JPanel(new BorderLayout());
        pnlWrap.setBackground(Color.WHITE);
        pnlWrap.setBorder(new EmptyBorder(15, 20, 15, 20));

        JPanel pnlContent = new JPanel();
        pnlContent.setLayout(new BoxLayout(pnlContent, BoxLayout.Y_AXIS));
        pnlContent.setBackground(Color.WHITE);

        pnlContent.add(createDetailSectionHeader("Thông tin khách hàng", "/icon/ic_khachhang.png"));
        pnlContent.add(createFieldRow("Tên KH:", txtTenKH));
        pnlContent.add(createFieldRow("SĐT:", txtSDT));
        pnlContent.add(createFieldRow("Địa chỉ:", txtDiaChi));
        pnlContent.add(Box.createVerticalStrut(12));

        pnlContent.add(createDetailSectionHeader("Thông tin sản phẩm & Bảo hành", "/icon/ic_sanpham.png"));
        pnlContent.add(createFieldRow("Sản phẩm:", txtSanPham));
        pnlContent.add(createFieldRow("Mã SP:", txtMaSP));
        pnlContent.add(createFieldRow("Serial:", txtIMEI));
        pnlContent.add(createFieldRow("Loại BH:", cbLoaiBH));
        pnlContent.add(createFieldRow("Trạng thái:", cbTrangThai));
        pnlContent.add(Box.createVerticalStrut(12));

        pnlContent.add(createDetailSectionHeader("Mô tả / Ghi chú", "/icon/ic_baohanh.png"));
        JScrollPane scrollNote = new JScrollPane(txtGhiChu);
        scrollNote.setPreferredSize(new Dimension(0, 75));
        pnlContent.add(scrollNote);

        pnlWrap.add(pnlContent, BorderLayout.CENTER);

        JPanel pnlBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlBottom.setBackground(Color.WHITE);
        pnlBottom.setBorder(new EmptyBorder(15, 0, 0, 0));

        JButton btnClose = createFlatButton("Đóng", Color.WHITE, textDark, new Color(210, 214, 220));
        JButton btnEdit = createFlatButton("Chỉnh sửa", colorBlue, Color.WHITE, colorBlue);
        JButton btnCancel = createFlatButton("Hủy", Color.WHITE, textDark, new Color(210, 214, 220));
        JButton btnSave = createFlatButton("Lưu cập nhật", new Color(22, 163, 74), Color.WHITE, new Color(22, 163, 74));

        Runnable updateBottomPanel = () -> {
            pnlBottom.removeAll();
            if (txtGhiChu.isEditable()) {
                pnlBottom.add(btnCancel);
                pnlBottom.add(btnSave);
            } else {
                pnlBottom.add(btnClose);
                pnlBottom.add(btnEdit);
            }
            pnlBottom.revalidate();
            pnlBottom.repaint();
        };

        toggleEditMode(editables, startInEditMode);
        updateBottomPanel.run();

        btnClose.addActionListener(e -> dialog.dispose());
        btnEdit.addActionListener(e -> { toggleEditMode(editables, true); updateBottomPanel.run(); });
        btnCancel.addActionListener(e -> { toggleEditMode(editables, false); updateBottomPanel.run(); });

        btnSave.addActionListener(e -> {
            boolean ok = phieuBaoHanhDAO.capNhatThongTinPhieu(
                maPhieu,
                cbLoaiBH.getSelectedItem().toString(),
                cbTrangThai.getSelectedItem().toString(),
                txtGhiChu.getText().trim()
            );
            if (ok) {
                JOptionPane.showMessageDialog(dialog, "Cập nhật phiếu " + maPhieu + " thành công!");
                loadData(); // Tải lại bảng danh sách ngay
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog, "Cập nhật thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        });

        pnlWrap.add(pnlBottom, BorderLayout.SOUTH);
        dialog.add(pnlWrap);
        dialog.setVisible(true);
    }

    private JButton createFlatButton(String text, Color bg, Color fg, Color border) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRect(0, 0, getWidth(), getHeight()); 
                super.paintComponent(g2);
                g2.dispose();
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setBorder(BorderFactory.createLineBorder(border, 1));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false); 
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(110, 32));
        return btn;
    }
    
    private void styleTableButton(JButton btn, Color fgColor, Color bgColor) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btn.setForeground(fgColor);
        btn.setBackground(bgColor); 
        btn.setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5)); 
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false); 
        btn.setOpaque(true);             
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(50, 26)); 
    }

    private void setCustomIcon(JLabel label, String iconPath, int width, int height) {
        try {
            java.net.URL url = getClass().getResource(iconPath);
            if (url != null) {
                Image img = new ImageIcon(url).getImage().getScaledInstance(width, height, Image.SCALE_SMOOTH);
                label.setIcon(new ImageIcon(img));
            }
        } catch (Exception e) {}
    }

    private JTextField createTextField(String text) {
        JTextField txt = new JTextField(text);
        txt.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txt.setForeground(textDark);
        return txt;
    }

    private JTextField createReadOnlyTextField(String text) {
        JTextField txt = new JTextField(text);
        txt.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txt.setForeground(textDark);
        txt.setEditable(false);
        txt.setBackground(new Color(245, 247, 250));
        txt.setBorder(BorderFactory.createEmptyBorder());
        return txt;
    }

    private void styleComboBox(JComboBox<String> cb) {
        cb.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cb.setBackground(Color.WHITE);
    }

    private JPanel createDetailSectionHeader(String title, String iconPath) {
        JPanel pnl = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        pnl.setBackground(Color.WHITE);
        JLabel lblIcon = new JLabel();
        setCustomIcon(lblIcon, iconPath, 14, 14);
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblTitle.setForeground(colorBlue);
        pnl.add(lblIcon);
        pnl.add(lblTitle);
        return pnl;
    }

    private JPanel createFieldRow(String label, JComponent field) {
        JPanel pnl = new JPanel(new BorderLayout(10, 0));
        pnl.setBackground(Color.WHITE);
        pnl.setBorder(new EmptyBorder(4, 4, 4, 4));
        JLabel lblKey = new JLabel(label);
        lblKey.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblKey.setForeground(textGray);
        lblKey.setPreferredSize(new Dimension(80, 25));
        pnl.add(lblKey, BorderLayout.WEST);
        pnl.add(field, BorderLayout.CENTER);
        return pnl;
    }

    private void toggleEditMode(JComponent[] components, boolean isEditable) {
        for (JComponent c : components) {
            if (c instanceof JTextField) {
                JTextField txt = (JTextField) c;
                txt.setEditable(isEditable);
                txt.setOpaque(isEditable);
                txt.setBorder(isEditable ? BorderFactory.createLineBorder(new Color(210, 214, 220)) : BorderFactory.createEmptyBorder());
            } else if (c instanceof JTextArea) {
                JTextArea txtArea = (JTextArea) c;
                txtArea.setEditable(isEditable);
                txtArea.setBackground(isEditable ? Color.WHITE : new Color(245, 247, 250));
            } else if (c instanceof JComboBox) {
                JComboBox<?> cb = (JComboBox<?>) c;
                cb.setEnabled(isEditable);
            }
        }
    }
}