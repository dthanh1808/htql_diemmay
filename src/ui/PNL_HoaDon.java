package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.HierarchyEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import com.toedter.calendar.JDateChooser;

import connect.PhienDangNhap;
import dao.CaLamViec_DAO;
import dao.HoaDon_DAO;
import entity.CaLamViec;
import entity.HoaDon;
import entity.ChiTietHoaDon;
import service.ExportService;
import service.ReportService;

public class PNL_HoaDon extends JPanel {
    private Color bgMain = new Color(245, 247, 250);
    private Color bgWhite = Color.WHITE;
    private Color textDark = new Color(30, 30, 30);
    private Color textGray = new Color(130, 130, 130);
    private Color colorBlue = new Color(37, 99, 235);
    private Color bgHover = new Color(239, 246, 255);

    private JTable table;
    private DefaultTableModel tableModel;
    private TableRowSorter<DefaultTableModel> rowSorter;
    private static final int MANAGER_DEFAULT_LIMIT = 12;
    private final HoaDon_DAO hoaDonDAO = new HoaDon_DAO();
    private final CaLamViec_DAO caLamViecDAO = new CaLamViec_DAO();
    private String shiftScopePrefix = "";
    private boolean isLimitedDefaultView = false;

    private JTextField txtSearch;
    private JComboBox<String> cbStatus;
    private JComboBox<String> cbMethod;
    private JDateChooser txtDateFrom;
    private JDateChooser txtDateTo;
    private JLabel lblSummary;
    
    private final String SEARCH_PLACEHOLDER = " Tìm mã hóa đơn, tên KH, hoặc SĐT...";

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

    public PNL_HoaDon() {
        setLayout(new BorderLayout());
        setBackground(bgMain);
        setBorder(new EmptyBorder(12, 15, 12, 15));
        add(createDanhSachPanel(), BorderLayout.CENTER);
        loadData();
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                loadData();
            }
        });
    }

    private JPanel createDanhSachPanel() {
        JPanel pnlDanhSach = new JPanel(new BorderLayout(0, 12));
        pnlDanhSach.setOpaque(false);

        JPanel pnlMainNorth = new JPanel(new BorderLayout(0, 10));
        pnlMainNorth.setOpaque(false);

        // -- Bộ lọc (Filter) --
        RoundedPanel pnlFilter = new RoundedPanel(12, bgWhite);
        pnlFilter.setLayout(new BorderLayout(8, 0));
        pnlFilter.setBorder(new EmptyBorder(10, 12, 10, 12));

        JPanel pnlSearchBox = new JPanel(new BorderLayout(6, 0));
        pnlSearchBox.setBackground(Color.WHITE);
        pnlSearchBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(220, 224, 230)),
            new EmptyBorder(0, 8, 0, 8)
        ));
        pnlSearchBox.setPreferredSize(new Dimension(320, 32)); 

        JLabel lblSearchIcon = new JLabel("🔍");
        txtSearch = new JTextField(SEARCH_PLACEHOLDER);
        txtSearch.setForeground(textGray);
        txtSearch.setFont(new Font("Segoe UI", Font.PLAIN, 12)); 
        txtSearch.setBorder(null);
        pnlSearchBox.add(lblSearchIcon, BorderLayout.WEST);
        pnlSearchBox.add(txtSearch, BorderLayout.CENTER);

        JPanel pnlFilterControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlFilterControls.setOpaque(false);

        cbStatus = new JComboBox<>(new String[]{
            "Trạng thái: Tất cả", "Đã thanh toán", "Trả góp", "Chưa thanh toán", "Hủy"
        });
        styleComboBox(cbStatus, 140);

        cbMethod = new JComboBox<>(new String[]{
            "Phương thức: Tất cả", "Tiền mặt", "Chuyển khoản", "Trả góp"
        });
        styleComboBox(cbMethod, 145);
        
        txtDateFrom = new JDateChooser();
        txtDateFrom.setDateFormatString("dd/MM/yyyy"); 
        txtDateFrom.setPreferredSize(new Dimension(110, 32));
        txtDateFrom.setToolTipText("Từ ngày");

        txtDateTo = new JDateChooser();
        txtDateTo.setDateFormatString("dd/MM/yyyy"); 
        txtDateTo.setPreferredSize(new Dimension(110, 32));
        txtDateTo.setToolTipText("Đến ngày");

        JButton btnClearFilter = createFlatButton("Xóa bộ lọc", Color.WHITE, new Color(220, 38, 38), new Color(220, 38, 38));
        btnClearFilter.setPreferredSize(new Dimension(90, 32));

        pnlFilterControls.add(cbStatus);
        pnlFilterControls.add(cbMethod);
        pnlFilterControls.add(new JLabel("Từ:"));
        pnlFilterControls.add(txtDateFrom);
        pnlFilterControls.add(new JLabel("Đến:"));
        pnlFilterControls.add(txtDateTo);
        pnlFilterControls.add(btnClearFilter); 

        pnlFilter.add(pnlSearchBox, BorderLayout.WEST); 
        pnlFilter.add(pnlFilterControls, BorderLayout.EAST); 
        pnlMainNorth.add(pnlFilter, BorderLayout.NORTH);

        // -- Actions & Summary --
        JPanel pnlActions = new JPanel(new BorderLayout()); 
        pnlActions.setOpaque(false);
        
        JButton btnReload = createFlatButton("Làm mới dữ liệu", colorBlue, Color.WHITE, colorBlue);
        btnReload.setPreferredSize(new Dimension(140, 36));
        
        lblSummary = new JLabel("Đang tải dữ liệu...");
        lblSummary.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblSummary.setForeground(textGray);

        pnlActions.add(btnReload, BorderLayout.WEST);
        pnlActions.add(lblSummary, BorderLayout.EAST);
        pnlMainNorth.add(pnlActions, BorderLayout.CENTER); 
        
        pnlDanhSach.add(pnlMainNorth, BorderLayout.NORTH);

        // -- Listeners for Filters --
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
        cbMethod.addActionListener(e -> applyFilters());
        
        PropertyChangeListener dateListener = evt -> {
            if ("date".equals(evt.getPropertyName())) applyFilters();
        };
        txtDateFrom.addPropertyChangeListener(dateListener);
        txtDateTo.addPropertyChangeListener(dateListener);

        btnClearFilter.addActionListener(e -> {
            txtSearch.setText(SEARCH_PLACEHOLDER);
            txtSearch.setForeground(textGray);
            txtDateFrom.setDate(null); 
            txtDateTo.setDate(null);
            cbStatus.setSelectedIndex(0);
            cbMethod.setSelectedIndex(0);
            applyFilters();
        });
        
        btnReload.addActionListener(e -> loadData());

        // -- Bảng Dữ Liệu --
        RoundedPanel pnlTableContainer = new RoundedPanel(12, bgWhite);
        pnlTableContainer.setLayout(new BorderLayout(0, 10));
        pnlTableContainer.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel pnlTabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 25, 0));
        pnlTabs.setOpaque(false);
        pnlTabs.setBorder(new MatteBorder(0, 0, 1, 0, new Color(230, 232, 235)));

        JLabel lblTab1 = new JLabel("Danh sách Hóa Đơn");
        lblTab1.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTab1.setForeground(colorBlue);
        lblTab1.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 2, 0, colorBlue),
            new EmptyBorder(0, 0, 8, 0)
        ));
        pnlTabs.add(lblTab1);
        pnlTableContainer.add(pnlTabs, BorderLayout.NORTH);

        String[] columns = {"STT", "Mã Hóa Đơn", "Ngày Lập", "Khách Hàng", "SĐT", "Nhân Viên", "Tổng Tiền (VNĐ)", "Phương Thức", "Trạng Thái"};
        tableModel = new DefaultTableModel(null, columns) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };

        table = new JTable(tableModel);
        rowSorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(rowSorter);

        table.setRowHeight(36); 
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
        table.getColumnModel().getColumn(0).setCellRenderer(centerRenderer); // STT

        table.getColumnModel().getColumn(0).setPreferredWidth(40);   
        table.getColumnModel().getColumn(1).setPreferredWidth(110);  
        table.getColumnModel().getColumn(2).setPreferredWidth(130);  
        table.getColumnModel().getColumn(3).setPreferredWidth(150);  
        table.getColumnModel().getColumn(4).setPreferredWidth(90);   
        table.getColumnModel().getColumn(5).setPreferredWidth(120);  
        table.getColumnModel().getColumn(6).setPreferredWidth(120);  
        table.getColumnModel().getColumn(7).setPreferredWidth(110);  
        table.getColumnModel().getColumn(8).setPreferredWidth(120);  

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    hienThiChiTietHoaDon(table.getSelectedRow());
                }
            }
        });

        JScrollPane scrollTable = new JScrollPane(table);
        scrollTable.setBorder(BorderFactory.createLineBorder(new Color(230, 232, 235)));
        scrollTable.getViewport().setBackground(bgWhite);
        pnlTableContainer.add(scrollTable, BorderLayout.CENTER);

        JPanel pnlBottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        pnlBottom.setOpaque(false);
        JButton btnViewDetail = createFlatButton("Xem chi tiết", Color.WHITE, textDark, new Color(210, 214, 220));
        btnViewDetail.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) hienThiChiTietHoaDon(row);
            else JOptionPane.showMessageDialog(this, "Vui lòng chọn một hóa đơn để xem chi tiết.", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
        });
        pnlBottom.add(btnViewDetail);
        pnlTableContainer.add(pnlBottom, BorderLayout.SOUTH);

        pnlDanhSach.add(pnlTableContainer, BorderLayout.CENTER);
        return pnlDanhSach;
    }

    private void loadData() {
        if (tableModel == null) return;
        tableModel.setRowCount(0);
        
        try {
            List<HoaDon> ds;
            if (PhienDangNhap.isQuanLy() || PhienDangNhap.isCSKH()) {
                shiftScopePrefix = "";
                ds = hoaDonDAO.getAll();
            } else {
                CaLamViec caDangMo = caLamViecDAO.layCaDangMo();
                if (caDangMo == null) {
                    shiftScopePrefix = "";
                    if (rowSorter != null) rowSorter.setRowFilter(null);
                    lblSummary.setText("Chưa mở ca làm việc — Nhân viên chỉ xem được hóa đơn do mình lập trong ca đang mở.");
                    return;
                }
                shiftScopePrefix = "Ca " + caDangMo.getMaCa() + " • ";
                ds = hoaDonDAO.getByMaNVVaMaCa(PhienDangNhap.getMaNV(), caDangMo.getMaCa());
            }
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            java.text.NumberFormat nf = java.text.NumberFormat.getInstance(new java.util.Locale("vi", "VN"));
            int stt = 1;

            for (HoaDon hd : ds) {
                String tenKH = hd.getKhachHang() != null ? hd.getKhachHang().getTenKH() : "Khách Lẻ";
                String sdtKH = hd.getKhachHang() != null ? hd.getKhachHang().getSdt() : "";
                String tenNV = hd.getNhanVien() != null ? hd.getNhanVien().getHoTen() : "";
                String ngayLap = hd.getNgayLap() != null ? formatter.format(hd.getNgayLap()) : "";
                String tongTien = "0";
                if (hd.getTongThanhToan() != null) {
                    tongTien = nf.format(hd.getTongThanhToan());
                }
                
                String trangThai = hd.getTrangThai() == null ? "" : hd.getTrangThai().trim();
                String trangThaiHienThi = formatTrangThai(trangThai);

                // Dữ liệu ngầm: ta nhúng raw sku data (dưới dạng chuỗi ghép) vào cột cuối cùng bị ẩn nếu cần search nâng cao,
                // Nhưng với TableRowSorter, tốt nhất là search trên thông tin hiển thị. Nếu muốn search SKU, 
                // ta nên thực thi search ở tầng CSDL, hoặc map SKU vào một string ẩn.
                // Ở đây, áp dụng search trên các cột hiển thị: Mã, Tên, SĐT.
                tableModel.addRow(new Object[]{
                    stt++, hd.getMaHD(), ngayLap, tenKH, sdtKH, tenNV, tongTien, hd.getPhuongThucThanhToan(), trangThaiHienThi
                });
            }

            if (rowSorter != null) {
                rowSorter.setRowFilter(null);
                applyFilters();
            } else {
                updateSummary();
            }
            
        } catch (Exception ex) {
            ex.printStackTrace();
            lblSummary.setText("Lỗi tải dữ liệu.");
            JOptionPane.showMessageDialog(this, "Không thể tải danh sách hóa đơn.\n" + ex.getMessage(), "Lỗi tải dữ liệu", JOptionPane.ERROR_MESSAGE);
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
                           entry.getStringValue(3).toLowerCase().contains(lowerSearchText) || 
                           entry.getStringValue(4).contains(lowerSearchText);   
                }
            });
        }

        if (cbStatus.getSelectedIndex() > 0) { 
            String status = cbStatus.getSelectedItem().toString().toLowerCase();
            filters.add(new RowFilter<Object, Object>() {
                @Override
                public boolean include(Entry<?, ?> entry) {
                    return entry.getStringValue(8).toLowerCase().contains(status);
                }
            });
        }

        if (cbMethod.getSelectedIndex() > 0) { 
            String method = cbMethod.getSelectedItem().toString().toLowerCase();
            filters.add(new RowFilter<Object, Object>() {
                @Override
                public boolean include(Entry<?, ?> entry) {
                    return entry.getStringValue(7).toLowerCase().contains(method);
                }
            });
        }
        
        if (txtDateFrom.getDate() != null || txtDateTo.getDate() != null) {
            DateTimeFormatter rowFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
            LocalDate fromDate = txtDateFrom.getDate() == null
                    ? null
                    : txtDateFrom.getDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate toDate = txtDateTo.getDate() == null
                    ? null
                    : txtDateTo.getDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

            filters.add(new RowFilter<Object, Object>() {
                @Override
                public boolean include(Entry<?, ?> entry) {
                    try {
                        LocalDate rowLocalDate = LocalDateTime.parse(entry.getStringValue(2), rowFormatter).toLocalDate();
                        boolean afterFrom = fromDate == null || !rowLocalDate.isBefore(fromDate);
                        boolean beforeTo = toDate == null || !rowLocalDate.isAfter(toDate);
                        return afterFrom && beforeTo;
                    } catch (Exception e) {
                        return true;
                    }
                }
            });
        }

        boolean hasActiveFilter = !filters.isEmpty();
        if ((PhienDangNhap.isQuanLy() || PhienDangNhap.isCSKH()) && !hasActiveFilter) {
            isLimitedDefaultView = true;
            filters.add(new RowFilter<Object, Object>() {
                @Override
                public boolean include(Entry<?, ?> entry) {
                    Object id = entry.getIdentifier();
                    return !(id instanceof Integer idx) || idx < MANAGER_DEFAULT_LIMIT;
                }
            });
        } else {
            isLimitedDefaultView = false;
        }

        rowSorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        updateSummary();
    }

    private void updateSummary() {
        int rowCount = table.getRowCount();
        int totalModelRows = tableModel.getRowCount();
        double totalRevenue = 0;
        try {
            java.text.NumberFormat nf = java.text.NumberFormat.getInstance(new java.util.Locale("vi", "VN"));
            for (int i = 0; i < rowCount; i++) {
                String htmlStatus = table.getValueAt(i, 8).toString();
                // Chỉ cộng doanh thu nếu hóa đơn Đã thanh toán (hoặc trả góp thành công)
                if (htmlStatus.contains("Đã thanh toán") || htmlStatus.contains("Trả góp")) {
                    String moneyStr = table.getValueAt(i, 6).toString().replace(".", "").replace(",", "");
                    totalRevenue += Double.parseDouble(moneyStr);
                }
            }
            if (isLimitedDefaultView && totalModelRows > MANAGER_DEFAULT_LIMIT) {
                lblSummary.setText("Hiển thị " + rowCount + " hóa đơn mới nhất (tổng " + totalModelRows
                        + " hóa đơn) • Dùng tìm kiếm/bộ lọc để xem toàn bộ");
            } else {
                lblSummary.setText(shiftScopePrefix + "Hiển thị " + rowCount + " hóa đơn • Doanh thu theo bộ lọc: " + nf.format(totalRevenue) + " VNĐ");
            }
        } catch(Exception e) {
            lblSummary.setText(shiftScopePrefix + "Hiển thị " + rowCount + " hóa đơn.");
        }
    }

    private void hienThiChiTietHoaDon(int viewRow) {
        if (viewRow < 0) return;

        int modelRow = table.convertRowIndexToModel(viewRow);
        String maHD = tableModel.getValueAt(modelRow, 1).toString();

        // DAO lấy thông tin Entity gốc (bao gồm list ChiTietHoaDon)
        HoaDon hd = hoaDonDAO.getByMaHD(maHD);
        if (hd == null) {
            JOptionPane.showMessageDialog(this, "Không tìm thấy chi tiết hóa đơn.");
            return;
        }

        JDialog dialog = new JDialog((java.awt.Frame) SwingUtilities.getWindowAncestor(this),
                "Chi Tiết Hóa Đơn: " + maHD, true);
        dialog.setSize(780, 560);
        dialog.setMinimumSize(new Dimension(740, 500));
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout());

        JPanel pnlWrap = new JPanel(new BorderLayout(10, 12));
        pnlWrap.setBackground(Color.WHITE);
        pnlWrap.setBorder(new EmptyBorder(15, 20, 15, 20));

        // -- Panel Thông Tin --
        JPanel pnlInfo = new JPanel(new java.awt.GridLayout(0, 2, 16, 8));
        pnlInfo.setBackground(Color.WHITE);

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        String ngayLapStr = hd.getNgayLap() != null ? hd.getNgayLap().format(dtf) : "";
        String tenKH = hd.getKhachHang() != null ? hd.getKhachHang().getTenKH() : "Khách Lẻ";
        String sdtKH = hd.getKhachHang() != null ? hd.getKhachHang().getSdt() : "";
        String tenNV = hd.getNhanVien() != null ? hd.getNhanVien().getHoTen() : "";
        String pttt = hd.getPhuongThucThanhToan() != null ? hd.getPhuongThucThanhToan() : "";
        String trangThaiRaw = hd.getTrangThai() != null ? hd.getTrangThai().trim() : "";
        String ghiChu = hd.getGhiChuGiaoLapDat() != null ? hd.getGhiChuGiaoLapDat() : "";

        pnlInfo.add(new JLabel("Khách hàng: " + tenKH));
        pnlInfo.add(new JLabel("Ngày lập: " + ngayLapStr));
        pnlInfo.add(new JLabel("Số điện thoại: " + sdtKH));
        pnlInfo.add(new JLabel("Nhân viên: " + tenNV));
        pnlInfo.add(new JLabel("Phương thức TT: " + pttt));
        pnlInfo.add(new JLabel("<html>Trạng thái: " + formatTrangThaiInline(trangThaiRaw) + "</html>"));
        pnlInfo.add(new JLabel("Giao hàng: " + (hd.isYeuCauGiaoLapDat() ? "Có" : "Không")));
        pnlInfo.add(new JLabel("Ghi chú: " + ghiChu));

        // -- Table Chi Tiết Sản Phẩm --
        String[] cols = {"Mã SKU", "Sản Phẩm", "Bảo Hành", "SL", "Đơn Giá (đ)", "Thành Tiền (đ)"};
        DefaultTableModel dtmChiTiet = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        java.text.NumberFormat nf = java.text.NumberFormat.getInstance(new java.util.Locale("vi", "VN"));
        if (hd.getDsChiTiet() != null) {
            for (ChiTietHoaDon ct : hd.getDsChiTiet()) {
                String maSKU = ct.getSanPham() != null ? ct.getSanPham().getMaSKU() : "";
                String tenSP = ct.getSanPham() != null ? ct.getSanPham().getTenSP() : "";
                int bhThang = ct.getSanPham() != null ? ct.getSanPham().getThoiGianBaoHanh() : 0;
                String baoHanhStr = bhThang > 0 ? (bhThang + " tháng") : "Không BH";
                BigDecimal donGia = ct.getDonGia() != null ? ct.getDonGia() : BigDecimal.ZERO;
                BigDecimal thanhTien = ct.getThanhTien() != null ? ct.getThanhTien() : BigDecimal.ZERO;
                dtmChiTiet.addRow(new Object[]{
                    maSKU, tenSP, baoHanhStr, ct.getSoLuong(), nf.format(donGia), nf.format(thanhTien)
                });
            }
        }
        JTable tblChiTiet = new JTable(dtmChiTiet);
        tblChiTiet.setRowHeight(32);
        tblChiTiet.setBackground(Color.WHITE);
        tblChiTiet.setFillsViewportHeight(true);
        tblChiTiet.setShowVerticalLines(false);
        tblChiTiet.setGridColor(new Color(235, 238, 242));
        tblChiTiet.setSelectionBackground(bgHover);
        tblChiTiet.setSelectionForeground(textDark);
        tblChiTiet.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        tblChiTiet.getTableHeader().setBackground(new Color(248, 250, 252));
        tblChiTiet.getTableHeader().setForeground(textDark);
        tblChiTiet.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tblChiTiet.getTableHeader().setPreferredSize(new Dimension(0, 34));
        tblChiTiet.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer centerCell = new DefaultTableCellRenderer();
        centerCell.setHorizontalAlignment(SwingConstants.CENTER);
        DefaultTableCellRenderer rightCell = new DefaultTableCellRenderer();
        rightCell.setHorizontalAlignment(SwingConstants.RIGHT);

        tblChiTiet.getColumnModel().getColumn(0).setPreferredWidth(85);
        tblChiTiet.getColumnModel().getColumn(0).setCellRenderer(centerCell); // Mã SKU
        tblChiTiet.getColumnModel().getColumn(1).setPreferredWidth(250);       // Sản Phẩm (căn trái)
        tblChiTiet.getColumnModel().getColumn(2).setPreferredWidth(85);
        tblChiTiet.getColumnModel().getColumn(2).setCellRenderer(centerCell); // Bảo Hành
        tblChiTiet.getColumnModel().getColumn(3).setPreferredWidth(45);
        tblChiTiet.getColumnModel().getColumn(3).setCellRenderer(centerCell); // SL
        tblChiTiet.getColumnModel().getColumn(4).setPreferredWidth(120);
        tblChiTiet.getColumnModel().getColumn(4).setCellRenderer(rightCell);  // Đơn Giá
        tblChiTiet.getColumnModel().getColumn(5).setPreferredWidth(130);
        tblChiTiet.getColumnModel().getColumn(5).setCellRenderer(rightCell);  // Thành Tiền

        JScrollPane scrollChiTiet = new JScrollPane(tblChiTiet);
        scrollChiTiet.setBorder(BorderFactory.createLineBorder(new Color(230, 232, 235)));
        scrollChiTiet.getViewport().setBackground(Color.WHITE);

        // -- Bottom Totals (căn trái) + Nút Xuất PDF --
        BigDecimal tongTienHang = hd.getTongTienHang() != null ? hd.getTongTienHang() : BigDecimal.ZERO;
        BigDecimal tienGiamGia = hd.getTienGiamGia() != null ? hd.getTienGiamGia() : BigDecimal.ZERO;
        BigDecimal tongThanhToan = hd.getTongThanhToan() != null ? hd.getTongThanhToan() : BigDecimal.ZERO;

        JPanel pnlBottomDialog = new JPanel(new BorderLayout(0, 10));
        pnlBottomDialog.setBackground(Color.WHITE);

        JPanel pnlTotal = new JPanel(new java.awt.GridLayout(3, 1, 0, 5));
        pnlTotal.setBackground(Color.WHITE);
        JLabel lblTienHang = new JLabel("Tổng tiền hàng: " + nf.format(tongTienHang) + " đ", SwingConstants.LEFT);
        JLabel lblGiamGia = new JLabel("Giảm giá: " + nf.format(tienGiamGia) + " đ", SwingConstants.LEFT);
        JLabel lblThanhToan = new JLabel("Tổng thanh toán: " + nf.format(tongThanhToan) + " đ", SwingConstants.LEFT);
        lblThanhToan.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblThanhToan.setForeground(colorBlue);
        pnlTotal.add(lblTienHang);
        pnlTotal.add(lblGiamGia);
        pnlTotal.add(lblThanhToan);

        JPanel pnlDialogBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlDialogBtns.setBackground(Color.WHITE);
        JButton btnPreviewReport = createFlatButton("In / Xuất PDF", colorBlue, Color.WHITE, colorBlue);
        btnPreviewReport.setPreferredSize(new Dimension(125, 32));
        btnPreviewReport.addActionListener(e -> {
            ReportService.InvoiceData reportData = taoDuLieuReportHoaDon(hd, ngayLapStr, tenKH, sdtKH, tenNV,
                    tongTienHang, tienGiamGia, tongThanhToan);
            var pages = ReportService.renderInvoice(reportData);
            ReportService.showPreview(dialog, "Report Hóa đơn - " + hd.getMaHD(), "HoaDon_" + hd.getMaHD(), pages, null);
        });

        JButton btnClose = createFlatButton("Đóng", Color.WHITE, textDark, new Color(210, 214, 220));
        btnClose.setPreferredSize(new Dimension(80, 32));
        btnClose.addActionListener(e -> dialog.dispose());

        pnlDialogBtns.add(btnPreviewReport);
        pnlDialogBtns.add(btnClose);

        pnlBottomDialog.add(pnlTotal, BorderLayout.NORTH);
        pnlBottomDialog.add(pnlDialogBtns, BorderLayout.SOUTH);

        pnlWrap.add(pnlInfo, BorderLayout.NORTH);
        pnlWrap.add(scrollChiTiet, BorderLayout.CENTER);
        pnlWrap.add(pnlBottomDialog, BorderLayout.SOUTH);

        dialog.add(pnlWrap);
        dialog.setVisible(true);
    }

    private ReportService.InvoiceData taoDuLieuReportHoaDon(HoaDon hd, String ngayLapStr, String tenKH, String sdtKH,
            String tenNV, BigDecimal tongTienHang, BigDecimal tienGiamGia, BigDecimal tongThanhToan) {
        List<ReportService.InvoiceItem> items = new ArrayList<>();
        int idx = 1;
        if (hd.getDsChiTiet() != null) {
            for (ChiTietHoaDon ct : hd.getDsChiTiet()) {
                String sku = ct.getSanPham() != null ? ct.getSanPham().getMaSKU() : "";
                String tenSP = ct.getSanPham() != null ? ct.getSanPham().getTenSP() : "";
                int bhThang = ct.getSanPham() != null ? ct.getSanPham().getThoiGianBaoHanh() : 0;
                String bhStr = bhThang > 0 ? (bhThang + " tháng") : "Không BH";
                long donGia = ct.getDonGia() != null ? ct.getDonGia().longValue() : 0L;
                long thanhTien = ct.getThanhTien() != null ? ct.getThanhTien().longValue() : 0L;
                items.add(new ReportService.InvoiceItem(idx++, sku, tenSP, bhStr, ct.getSoLuong(), donGia, thanhTien));
            }
        }
        return new ReportService.InvoiceData(
                hd.getMaHD(),
                ngayLapStr,
                tenNV,
                hd.getTrangThai() != null ? hd.getTrangThai() : "",
                tenKH,
                sdtKH,
                hd.getPhuongThucThanhToan() != null ? hd.getPhuongThucThanhToan() : "",
                hd.isYeuCauGiaoLapDat(),
                hd.getGhiChuGiaoLapDat() != null ? hd.getGhiChuGiaoLapDat() : "",
                items,
                tongTienHang.longValue(),
                tienGiamGia.longValue(),
                tongThanhToan.longValue(),
                List.of(),
                List.of()
        );
    }

    // --- Utility Methods ---
    private String formatTrangThai(String trangThai) {
        if (trangThai.equalsIgnoreCase("Đã thanh toán")) return "<html><span style='color:#16a34a;'>Đã thanh toán</span></html>";
        if (trangThai.equalsIgnoreCase("Trả góp")) return "<html><span style='color:#2563eb;'>Trả góp</span></html>";
        if (trangThai.equalsIgnoreCase("Hủy")) return "<html><span style='color:#dc2626;'>Hủy</span></html>";
        return trangThai;
    }

    private String formatTrangThaiInline(String trangThai) {
        if (trangThai.equalsIgnoreCase("Đã thanh toán")) return "<span style='color:#16a34a; font-weight:bold;'>Đã thanh toán</span>";
        if (trangThai.equalsIgnoreCase("Trả góp")) return "<span style='color:#2563eb; font-weight:bold;'>Trả góp</span>";
        if (trangThai.equalsIgnoreCase("Hủy") || trangThai.equalsIgnoreCase("Đã hủy")) return "<span style='color:#dc2626; font-weight:bold;'>" + trangThai + "</span>";
        return trangThai;
    }

    private void styleComboBox(JComboBox<String> cb, int width) {
        cb.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cb.setBackground(Color.WHITE);
        cb.setPreferredSize(new Dimension(width, 32));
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
        return btn;
    }
}