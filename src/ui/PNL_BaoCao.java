package ui;

import com.toedter.calendar.JDateChooser;
import connect.PhienDangNhap;
import dao.BaoCao_DAO;
import dao.BaoCao_DAO.HoaDonBaoCao;
import dao.CaLamViec_DAO;
import service.BaoCaoService;
import service.BaoCaoService.Row;
import service.ExportService;
import service.ReportService;

import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class PNL_BaoCao extends JPanel implements ActionListener, HierarchyListener {
    private final BaoCao_DAO baoCaoDAO = new BaoCao_DAO();
    private final CaLamViec_DAO caLamViecDAO = new CaLamViec_DAO();
    private final BaoCaoService.Access access;

    private final JComboBox<String> type = new JComboBox<>(BaoCaoService.TYPES);
    private final JDateChooser dcFrom = new JDateChooser();
    private final JDateChooser dcTo = new JDateChooser();
    private final JComboBox<String> cboEmployee = new JComboBox<>();
    private final JComboBox<String> cboCategory = new JComboBox<>();
    private final JComboBox<String> tier = new JComboBox<>(
            new String[]{"Tất cả hạng", "Khách lẻ", "Member", "Silver", "Gold", "Diamond"});
    private final JComboBox<String> method = new JComboBox<>(
            new String[]{"Tất cả phương thức", "Tiền mặt", "Chuyển khoản", "Trả góp"});

    private final DefaultTableModel model = BusinessUI.model(
            "Nhóm thống kê", "Số HĐ", "Số SP", "Tiền hàng (đ)", "Giảm giá (đ)", "Doanh thu (đ)");
    private final JTable table = BusinessUI.table(model);
    private final JLabel summary = new JLabel("Chọn điều kiện và bấm Xem báo cáo để tải dữ liệu.");
    private final Chart chart = new Chart();

    private List<Row> rows = List.of();
    private String snapshotTitle = "", snapshotFilters = "";
    private boolean initializedFilters = false;

    private final JButton btnHomNay = new JButton("Hôm nay");
    private final JButton btnThangNay = new JButton("Tháng này");
    private final JButton btnNamNay = new JButton("Năm nay");
    private final JButton btnXemBaoCao = new JButton("Xem báo cáo");
    private final JButton btnXemInReport = new JButton("In / Xuất PDF");
    private final JButton btnXuatExcel = new JButton("Xuất Excel");

    public PNL_BaoCao() {
        this(new BaoCaoService.Access("", true));
    }

    public PNL_BaoCao(BaoCaoService.Access access) {
        this.access = access;
        if (!access.manager()) {
            type.removeAllItems();
            type.addItem(BaoCaoService.TYPES[4]); // Doanh số nhân viên
            type.addItem(BaoCaoService.TYPES[7]); // Sản phẩm bán chạy
        }

        setLayout(new BorderLayout(10, 12));
        setBackground(BusinessUI.BG);
        setBorder(BorderFactory.createEmptyBorder(15, 18, 15, 18));

        dcFrom.setDateFormatString("dd/MM/yyyy");
        dcFrom.setPreferredSize(new Dimension(125, 28));
        dcTo.setDateFormatString("dd/MM/yyyy");
        dcTo.setPreferredSize(new Dimension(125, 28));

        LocalDate today = BusinessUI.now().toLocalDate();
        setDateChoosers(today.withDayOfMonth(1), today);

        cboEmployee.setPreferredSize(new Dimension(185, 28));
        cboCategory.setPreferredSize(new Dimension(185, 28));
        cboEmployee.addItem("Tất cả nhân viên");
        cboCategory.addItem("Tất cả danh mục");
        if (!access.manager()) {
            cboEmployee.setEnabled(false);
        }

        table.getTableHeader().setReorderingAllowed(false);

        JPanel top = new JPanel(new GridLayout(0, 1, 0, 6));
        top.setOpaque(false);

        JPanel title = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        title.setOpaque(false);
        JLabel heading = new JLabel("THỐNG KÊ & BÁO CÁO");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 18));
        heading.setForeground(BusinessUI.BLUE);
        title.add(heading);
        title.add(type);
        top.add(title);

        JPanel dates = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        dates.setOpaque(false);
        dates.add(new JLabel("Từ ngày:"));
        dates.add(dcFrom);
        dates.add(new JLabel("Đến ngày:"));
        dates.add(dcTo);
        dates.add(btnHomNay);
        dates.add(btnThangNay);
        dates.add(btnNamNay);
        top.add(dates);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filters.setOpaque(false);
        filters.add(new JLabel("Nhân viên:"));
        filters.add(cboEmployee);
        filters.add(new JLabel("Danh mục:"));
        filters.add(cboCategory);
        filters.add(tier);
        filters.add(method);
        btnXemBaoCao.setBackground(BusinessUI.BLUE);
        btnXemBaoCao.setForeground(Color.WHITE);
        btnXemBaoCao.setFont(new Font("Segoe UI", Font.BOLD, 12));
        filters.add(btnXemBaoCao);
        top.add(filters);

        summary.setFont(new Font("Segoe UI", Font.BOLD, 12));
        top.add(summary);
        add(top, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridLayout(2, 1, 0, 10));
        content.setOpaque(false);
        JScrollPane scrollTbl = new JScrollPane(table);
        scrollTbl.getViewport().setBackground(Color.WHITE);
        content.add(scrollTbl);
        content.add(chart);
        add(content, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        JLabel note = new JLabel("Doanh thu = tiền hàng - giảm giá; giao dịch trả góp ghi nhận toàn bộ giá trị bán. Biểu đồ hiển thị tối đa 10 nhóm đầu.");
        note.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        note.setForeground(Color.DARK_GRAY);
        bottom.add(note, BorderLayout.WEST);

        JPanel exports = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        exports.setOpaque(false);
        btnXemInReport.setBackground(new Color(22, 163, 74));
        btnXemInReport.setForeground(Color.WHITE);
        btnXemInReport.setFont(new Font("Segoe UI", Font.BOLD, 12));
        exports.add(btnXemInReport);
        exports.add(btnXuatExcel);
        bottom.add(exports, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        dangKySuKien();
    }

    private void dangKySuKien() {
        JButton[] buttons = {btnHomNay, btnThangNay, btnNamNay, btnXemBaoCao, btnXemInReport, btnXuatExcel};
        Color borderNeutral = new Color(203, 213, 225);
        for (JButton button : buttons) {
            button.setUI(new javax.swing.plaf.basic.BasicButtonUI());
            button.setOpaque(true);
            button.setFocusPainted(false);
            button.setRolloverEnabled(false);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (button == btnXemBaoCao) {
                button.setBackground(BusinessUI.BLUE);
                button.setForeground(Color.WHITE);
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BusinessUI.BLUE, 1),
                        BorderFactory.createEmptyBorder(6, 12, 6, 12)));
            } else if (button == btnXemInReport) {
                Color green = new Color(22, 163, 74);
                button.setBackground(green);
                button.setForeground(Color.WHITE);
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(green, 1),
                        BorderFactory.createEmptyBorder(6, 12, 6, 12)));
            } else {
                button.setBackground(Color.WHITE);
                button.setForeground(new Color(30, 41, 59));
                button.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(borderNeutral, 1),
                        BorderFactory.createEmptyBorder(6, 12, 6, 12)));
            }
            button.addActionListener(this);
        }
        type.addActionListener(this);
        addHierarchyListener(this);
    }

    private void napBoLocTuDB() {
        if (initializedFilters) return;
        initializedFilters = true;
        new SwingWorker<Void, Void>() {
            List<String> dsNV = List.of();
            List<String> dsDM = List.of();
            @Override
            protected Void doInBackground() {
                dsNV = baoCaoDAO.layDanhSachNhanVien();
                dsDM = baoCaoDAO.layDanhSachDanhMuc();
                return null;
            }
            @Override
            protected void done() {
                cboEmployee.removeAllItems();
                cboEmployee.addItem("Tất cả nhân viên");
                for (String nv : dsNV) cboEmployee.addItem(nv);
                if (!access.manager()) {
                    for (int i = 1; i < cboEmployee.getItemCount(); i++) {
                        if (cboEmployee.getItemAt(i).startsWith(access.employee())) {
                            cboEmployee.setSelectedIndex(i);
                            break;
                        }
                    }
                }
                cboCategory.removeAllItems();
                cboCategory.addItem("Tất cả danh mục");
                for (String dm : dsDM) cboCategory.addItem(dm);
            }
        }.execute();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object source = e.getSource();
        if (source == btnHomNay || source == btnThangNay || source == btnNamNay) {
            LocalDate today = BusinessUI.now().toLocalDate();
            if (source == btnHomNay) setDates(today, today);
            else if (source == btnThangNay) setDates(today.withDayOfMonth(1), today);
            else setDates(today.withDayOfYear(1), today);
        } else if (source == btnXemBaoCao || source == type) {
            refresh(true);
        } else if (source == btnXemInReport) {
            xemVaInReport();
        } else if (source == btnXuatExcel) {
            exportExcel();
        }
    }

    @Override
    public void hierarchyChanged(HierarchyEvent e) {
        if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
            napBoLocTuDB();
            refresh();
        }
    }

    private void setDateChoosers(LocalDate a, LocalDate b) {
        dcFrom.setDate(Date.from(a.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        dcTo.setDate(Date.from(b.atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    private void setDates(LocalDate a, LocalDate b) {
        setDateChoosers(a, b);
        refresh();
    }

    private LocalDate getSelectedDate(JDateChooser dc, String label) {
        if (dc.getDate() == null) {
            throw new IllegalArgumentException("Vui lòng chọn " + label + " hợp lệ!");
        }
        return dc.getDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public void refresh() {
        refresh(false);
    }

    public void refresh(boolean userTriggered) {
        int selectedType = Arrays.asList(BaoCaoService.TYPES).indexOf(type.getSelectedItem());
        if (selectedType == 5 && caLamViecDAO.layCaDangMo() == null) {
            rows = List.of();
            snapshotTitle = "";
            snapshotFilters = "";
            model.setRowCount(0);
            chart.repaint();
            summary.setForeground(new Color(185, 28, 28));
            summary.setText("Chưa có ca làm việc đang mở! Vui lòng bấm 'Mở ca' trước khi xem thống kê theo ca đang mở.");
            if (userTriggered) {
                JOptionPane.showMessageDialog(this,
                        "Hiện chưa có ca làm việc nào đang mở nên không thể thực hiện thống kê ca đang mở.\n"
                                + "Vui lòng bấm nút 'Mở ca' trên thanh công cụ phía trên để mở ca làm việc trước!",
                        "Chưa mở ca làm việc", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }

        LocalDate fromDate, toDate;
        try {
            fromDate = getSelectedDate(dcFrom, "Từ ngày");
            toDate = getSelectedDate(dcTo, "Đến ngày");
            if (fromDate.isAfter(toDate)) {
                throw new IllegalArgumentException("Từ ngày phải trước hoặc bằng đến ngày.");
            }
        } catch (Exception ex) {
            BusinessUI.error(this, ex);
            return;
        }

        final LocalDate fDate = fromDate;
        final LocalDate tDate = toDate;
        BusinessUI.background(this, () -> baoCaoDAO.layDuLieuBaoCao(fDate, tDate),
                all -> applyReport(all, fDate, tDate));
    }

    private void applyReport(List<HoaDonBaoCao> all, LocalDate fromDate, LocalDate toDate) {
        try {
            String empFilter = (!access.manager())
                    ? access.employee()
                    : (cboEmployee.getSelectedIndex() <= 0 ? "" : cboEmployee.getSelectedItem().toString());
            String catFilter = cboCategory.getSelectedIndex() <= 0 ? "" : cboCategory.getSelectedItem().toString();
            String tierFilter = tier.getSelectedIndex() <= 0 ? "" : tier.getSelectedItem().toString();
            String methodFilter = method.getSelectedIndex() <= 0 ? "" : method.getSelectedItem().toString();

            BaoCaoService.Filter filter = new BaoCaoService.Filter(fromDate, toDate, empFilter, catFilter, tierFilter, methodFilter);
            int reportType = Arrays.asList(BaoCaoService.TYPES).indexOf(type.getSelectedItem());
            List<Row> computed = BaoCaoService.summarize(all, filter, reportType, access);

            rows = computed;
            snapshotTitle = type.getSelectedItem().toString();
            snapshotFilters = fromDate.format(BusinessUI.DATE) + " - " + toDate.format(BusinessUI.DATE)
                    + " | Nhân viên: " + (empFilter.isEmpty() ? "Tất cả" : empFilter)
                    + " | Danh mục: " + (catFilter.isEmpty() ? "Tất cả" : catFilter)
                    + " | " + tier.getSelectedItem() + " | " + method.getSelectedItem();

            var sortKeys = table.getRowSorter() != null ? table.getRowSorter().getSortKeys() : List.<RowSorter.SortKey>of();
            table.setRowSorter(null);
            model.setRowCount(0);

            BigDecimal revenue = BigDecimal.ZERO, discount = BigDecimal.ZERO;
            long quantity = 0;
            for (Row r : rows) {
                model.addRow(new Object[]{r.label(), r.invoices(), r.quantity(), r.gross(), r.discount(), r.revenue()});
                revenue = revenue.add(r.revenue());
                discount = discount.add(r.discount());
                quantity += r.quantity();
            }
            table.setRowSorter(new TableRowSorter<>(model));
            if (!sortKeys.isEmpty()) table.getRowSorter().setSortKeys(sortKeys);

            if (rows.isEmpty()) {
                summary.setForeground(new Color(185, 28, 28));
                summary.setText("Không tìm thấy dữ liệu báo cáo phù hợp với điều kiện tìm kiếm.");
            } else {
                summary.setForeground(new Color(30, 41, 59));
                summary.setText(rows.size() + " nhóm • Sản phẩm: " + quantity
                        + " • Giảm giá: " + BusinessUI.money(discount)
                        + " • Doanh thu: " + BusinessUI.money(revenue));
            }
            chart.repaint();
        } catch (Exception e) {
            BusinessUI.error(this, e);
        }
    }

    private ReportService.StatsData taoDuLieuReportThongKe() {
        List<ReportService.StatsRow> reportRows = new ArrayList<>();
        for (Row r : rows) {
            reportRows.add(new ReportService.StatsRow(
                    r.label(), (int) r.invoices(), r.quantity(), r.gross(), r.discount(), r.revenue()));
        }
        String nguoiLap = PhienDangNhap.getHoTen() != null && !PhienDangNhap.getHoTen().isBlank()
                ? PhienDangNhap.getHoTen() + " (" + PhienDangNhap.getMaNV() + ")"
                : "Quản trị hệ thống";
        String ngayXuat = BusinessUI.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        return new ReportService.StatsData(snapshotTitle, snapshotFilters, nguoiLap, ngayXuat, reportRows);
    }

    private void xemVaInReport() {
        if (snapshotTitle.isBlank()) {
            JOptionPane.showMessageDialog(this, "Vui lòng bấm Xem báo cáo trước khi mở Report.");
            return;
        }
        var pages = ReportService.renderStats(taoDuLieuReportThongKe());
        ReportService.showPreview(this, "Report - " + snapshotTitle, "Bao-cao-Gia-Thanh", pages, null);
    }

    private void exportExcel() {
        if (snapshotTitle.isBlank()) {
            JOptionPane.showMessageDialog(this, "Vui lòng bấm Xem báo cáo trước khi xuất tệp.");
            return;
        }
        Path p = BusinessUI.choose(this, "Bao-cao-Gia-Thanh", "xlsx");
        if (p == null) return;
        try {
            List<List<Object>> cells = new ArrayList<>();
            cells.add(List.of(snapshotTitle));
            cells.add(List.of(snapshotFilters));
            cells.add(List.of(summary.getText()));
            cells.add(List.of("Nhóm thống kê", "Số hóa đơn", "Số sản phẩm", "Tiền hàng (VNĐ)", "Giảm giá (VNĐ)", "Doanh thu (VNĐ)"));
            for (Row r : rows) {
                cells.add(List.of(r.label(), r.invoices(), r.quantity(), r.gross(), r.discount(), r.revenue()));
            }
            ExportService.excel(p, cells);
            JOptionPane.showMessageDialog(this, "Đã xuất tệp thành công:\n" + p, "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            BusinessUI.error(this, e);
        }
    }

    private final class Chart extends JPanel {
        Chart() {
            setPreferredSize(new Dimension(850, 230));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (rows.isEmpty()) {
                g.setColor(Color.GRAY);
                g.setFont(new Font("Segoe UI", Font.ITALIC, 13));
                g.drawString("Không tìm thấy dữ liệu báo cáo phù hợp với điều kiện tìm kiếm.", 28, 46);
                g.dispose();
                return;
            }

            int padL = 75, padR = 20, padT = 26, padB = 42;
            int w = getWidth() - padL - padR;
            int h = getHeight() - padT - padB;
            if (w <= 40 || h <= 40) { g.dispose(); return; }

            int count = Math.min(10, rows.size());
            double max = rows.stream().limit(count).map(Row::revenue).mapToDouble(BigDecimal::doubleValue).max().orElse(1);
            if (max <= 0) max = 1;

            // Đường lưới ngang trục Y
            g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            Stroke dashed = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{4, 4}, 0);
            for (int i = 0; i <= 4; i++) {
                int y = padT + h - (h * i / 4);
                g.setColor(new Color(236, 240, 245));
                g.setStroke(i == 0 ? new BasicStroke(1.2f) : dashed);
                g.drawLine(padL, y, padL + w, y);

                long tick = Math.round(max * i / 4.0);
                String lbl = tick >= 1_000_000L ? (tick / 1_000_000L) + " tr" : String.valueOf(tick);
                g.setColor(Color.GRAY);
                int sw = g.getFontMetrics().stringWidth(lbl);
                g.drawString(lbl, padL - sw - 8, y + 4);
            }

            int slotW = w / count;
            int barW = Math.min(54, Math.max(14, slotW - 18));
            int maxChars = Math.max(8, slotW / 7);

            for (int i = 0; i < count; i++) {
                Row r = rows.get(i);
                int barH = (int) Math.round(r.revenue().doubleValue() / max * h);
                int x = padL + i * slotW + (slotW - barW) / 2;
                int y = padT + h - barH;

                g.setColor(BusinessUI.BLUE);
                g.fillRoundRect(x, y, barW, barH, 6, 6);

                String valLbl = r.revenue().longValue() >= 1_000_000L
                        ? String.format("%.1f tr", r.revenue().doubleValue() / 1_000_000.0)
                        : BusinessUI.money(r.revenue());
                g.setColor(new Color(30, 41, 59));
                int vw = g.getFontMetrics().stringWidth(valLbl);
                g.drawString(valLbl, x + (barW - vw) / 2, Math.max(14, y - 5));

                String raw = r.label();
                String shortLbl = raw.length() > maxChars ? raw.substring(0, maxChars - 1) + "…" : raw;
                g.setColor(Color.DARK_GRAY);
                int lw = g.getFontMetrics().stringWidth(shortLbl);
                g.drawString(shortLbl, x + (barW - lw) / 2, padT + h + 18);
            }
            g.dispose();
        }
    }
}
