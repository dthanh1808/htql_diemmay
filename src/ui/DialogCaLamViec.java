package ui;

import connect.PhienDangNhap;
import dao.CaLamViec_DAO;
import dao.CaLamViec_DAO.ThongKeCa;
import entity.CaLamViec;
import service.ReportService;

import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Hộp thoại Mở ca làm việc và Kết ca làm việc (kiểm kê két tiền + đối soát chênh lệch + Report biên bản kết ca).
 */
public final class DialogCaLamViec {
    private static final Color COLOR_BLUE = new Color(37, 99, 235);
    private static final Color COLOR_GREEN = new Color(22, 163, 74);
    private static final Color COLOR_RED = new Color(220, 38, 38);
    private static final Color COLOR_DARK = new Color(30, 41, 59);
    private static final Color COLOR_GRAY = new Color(100, 116, 139);
    private static final Color COLOR_BG_SUB = new Color(248, 250, 252);
    private static final Color COLOR_BORDER = new Color(226, 232, 240);
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private DialogCaLamViec() {}

    // =========================================================================
    // 1. DIALOG MỞ CA LÀM VIỆC
    // =========================================================================

    public static CaLamViec moDialogMoCa(Component parent, CaLamViec_DAO dao) {
        final Window owner = (parent instanceof Window w)
                ? w : (parent != null ? SwingUtilities.getWindowAncestor(parent) : null);

        CaLamViec caDangMo = dao.layCaDangMo();
        if (caDangMo != null) {
            JOptionPane.showMessageDialog(owner,
                    "Hiện đang có ca [" + caDangMo.getMaCa() + "] mở. Vui lòng kết ca trước khi mở ca mới.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return caDangMo;
        }

        final CaLamViec[] result = {null};
        JDialog dialog = new JDialog(owner, "Mở ca làm việc", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(480, 410);
        dialog.setResizable(false);
        dialog.setLayout(new BorderLayout());

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(20, 24, 16, 24));

        JLabel lblTitle = new JLabel("MỞ CA LÀM VIỆC MỚI");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lblTitle.setForeground(COLOR_BLUE);
        lblTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblSub = new JLabel("Nhập số tiền mặt hiện có trong két để bắt đầu ca bán hàng.");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(COLOR_GRAY);
        lblSub.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(lblTitle);
        body.add(Box.createVerticalStrut(4));
        body.add(lblSub);
        body.add(Box.createVerticalStrut(14));

        // Thông tin ca mới
        String maCaDuKien = dao.phatSinhMaCaMoi();
        String nvStr = PhienDangNhap.getHoTen() + " (" + PhienDangNhap.getMaNV() + ")";
        String nowStr = LocalDateTime.now().format(DTF);

        JPanel pnlInfo = new JPanel(new GridLayout(3, 1, 0, 6));
        pnlInfo.setBackground(COLOR_BG_SUB);
        pnlInfo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER),
                new EmptyBorder(12, 14, 12, 14)
        ));
        pnlInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlInfo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        pnlInfo.add(metaLabel("Mã ca dự kiến: ", maCaDuKien, true));
        pnlInfo.add(metaLabel("Nhân viên mở ca: ", nvStr, false));
        pnlInfo.add(metaLabel("Thời gian mở ca: ", nowStr, false));

        body.add(pnlInfo);
        body.add(Box.createVerticalStrut(16));

        // Ô nhập tiền quỹ đầu ca
        JLabel lblMoney = new JLabel("Tiền quỹ đầu ca trong két (VNĐ) *");
        lblMoney.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblMoney.setForeground(COLOR_DARK);
        lblMoney.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtQuyDauCa = new JTextField("2000000");
        txtQuyDauCa.setFont(new Font("Segoe UI", Font.BOLD, 18));
        txtQuyDauCa.setForeground(COLOR_BLUE);
        txtQuyDauCa.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        txtQuyDauCa.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtQuyDauCa.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BLUE, 1),
                new EmptyBorder(6, 12, 6, 12)
        ));

        JPanel pnlQuick = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlQuick.setOpaque(false);
        pnlQuick.setAlignmentX(Component.LEFT_ALIGNMENT);
        String[] presets = {"0 đ", "1.000.000", "2.000.000", "5.000.000"};
        long[] presetVals = {0, 1_000_000L, 2_000_000L, 5_000_000L};
        for (int i = 0; i < presets.length; i++) {
            final long val = presetVals[i];
            JButton b = createBtn(presets[i], Color.WHITE, COLOR_DARK, COLOR_BORDER, 11);
            b.addActionListener(e -> txtQuyDauCa.setText(String.valueOf(val)));
            pnlQuick.add(b);
        }

        body.add(lblMoney);
        body.add(Box.createVerticalStrut(6));
        body.add(txtQuyDauCa);
        body.add(Box.createVerticalStrut(8));
        body.add(pnlQuick);

        // Nút hành động
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        footer.setBackground(COLOR_BG_SUB);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDER));

        JButton btnHuy = createBtn("Để sau", Color.WHITE, COLOR_DARK, COLOR_BORDER, 13);
        JButton btnMoCa = createBtn("✓ Xác nhận mở ca", COLOR_GREEN, Color.WHITE, COLOR_GREEN, 13);

        btnHuy.addActionListener(e -> dialog.dispose());
        btnMoCa.addActionListener(e -> {
            String raw = txtQuyDauCa.getText().trim().replaceAll("[.,\\s]", "");
            if (raw.isEmpty() || !raw.matches("\\d+")) {
                JOptionPane.showMessageDialog(dialog,
                        "Vui lòng nhập số tiền quỹ đầu ca hợp lệ (chỉ gồm chữ số, >= 0)!",
                        "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                txtQuyDauCa.requestFocusInWindow();
                txtQuyDauCa.selectAll();
                return;
            }
            try {
                BigDecimal quyDauCa = new BigDecimal(raw);
                CaLamViec opened = dao.moCa(quyDauCa);
                result[0] = opened;
                NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
                JOptionPane.showMessageDialog(dialog,
                        "Mở ca [" + opened.getMaCa() + "] thành công!\nTiền quỹ đầu ca: " + nf.format(quyDauCa) + " đ",
                        "Mở ca thành công", JOptionPane.INFORMATION_MESSAGE);
                dialog.dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Lỗi mở ca", JOptionPane.ERROR_MESSAGE);
            }
        });

        footer.add(btnHuy);
        footer.add(btnMoCa);

        dialog.add(body, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(btnMoCa);
        dialog.setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(() -> {
            txtQuyDauCa.requestFocusInWindow();
            txtQuyDauCa.selectAll();
        });
        dialog.setVisible(true);
        return result[0];
    }

    // =========================================================================
    // 2. DIALOG KẾT CA LÀM VIỆC
    // =========================================================================

    public static boolean moDialogKetCa(Component parent, CaLamViec_DAO dao, CaLamViec ca) {
        final Window owner = (parent instanceof Window w)
                ? w : (parent != null ? SwingUtilities.getWindowAncestor(parent) : null);

        if (ca == null) {
            JOptionPane.showMessageDialog(owner, "Hiện không có ca làm việc nào đang mở!",
                    "Thông báo", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        ThongKeCa tk = dao.thongKeCa(ca.getMaCa());
        BigDecimal quyDauCa = ca.getTienQuyDauCa() != null ? ca.getTienQuyDauCa() : BigDecimal.ZERO;
        BigDecimal tienMatLyThuyet = quyDauCa.add(tk.doanhThuTienMat());

        final boolean[] closed = {false};
        JDialog dialog = new JDialog(owner, "Kết ca làm việc - " + ca.getMaCa(), Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(680, 620);
        dialog.setResizable(false);
        dialog.setLayout(new BorderLayout());

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(18, 22, 14, 22));

        // 1. Khối thông tin ca
        String nvStr = PhienDangNhap.getHoTen() + " (" + PhienDangNhap.getMaNV() + ")";
        String tgMo = ca.getThoiGianMoCa() != null ? ca.getThoiGianMoCa().format(DTF) : "---";
        String tgDong = LocalDateTime.now().format(DTF);

        JPanel pnlMeta = new JPanel(new GridLayout(2, 2, 12, 6));
        pnlMeta.setBackground(COLOR_BG_SUB);
        pnlMeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER),
                new EmptyBorder(10, 14, 10, 14)
        ));
        pnlMeta.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlMeta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        pnlMeta.add(metaLabel("Mã ca: ", ca.getMaCa(), true));
        pnlMeta.add(metaLabel("Nhân viên kết ca: ", nvStr, true));
        pnlMeta.add(metaLabel("Giờ mở ca: ", tgMo, false));
        pnlMeta.add(metaLabel("Giờ kết ca: ", tgDong, false));

        body.add(pnlMeta);
        body.add(Box.createVerticalStrut(14));

        // 2. Khối 4 thẻ KPI doanh thu ca
        JLabel lblKpiTitle = new JLabel("Tổng hợp doanh thu trong ca");
        lblKpiTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblKpiTitle.setForeground(COLOR_DARK);
        lblKpiTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lblKpiTitle);
        body.add(Box.createVerticalStrut(8));

        JPanel pnlKpis = new JPanel(new GridLayout(1, 4, 10, 0));
        pnlKpis.setOpaque(false);
        pnlKpis.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlKpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        pnlKpis.add(createKpiTile("Số hóa đơn", tk.soHoaDon() + " HĐ", COLOR_DARK));
        pnlKpis.add(createKpiTile("Tiền mặt", nf.format(tk.doanhThuTienMat()) + " đ", COLOR_GREEN));
        pnlKpis.add(createKpiTile("Chuyển khoản", nf.format(tk.doanhThuChuyenKhoan()) + " đ", COLOR_BLUE));
        pnlKpis.add(createKpiTile("Trả góp", nf.format(tk.doanhThuTraGop()) + " đ", new Color(124, 58, 237)));
        body.add(pnlKpis);
        body.add(Box.createVerticalStrut(10));

        JPanel pnlTotalRev = new JPanel(new BorderLayout());
        pnlTotalRev.setBackground(new Color(239, 246, 255));
        pnlTotalRev.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(191, 219, 254)),
                new EmptyBorder(8, 14, 8, 14)
        ));
        pnlTotalRev.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlTotalRev.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JLabel lblTotRevKey = new JLabel("Tổng doanh thu toàn ca");
        lblTotRevKey.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTotRevKey.setForeground(COLOR_BLUE);
        JLabel lblTotRevVal = new JLabel(nf.format(tk.tongDoanhThu()) + " đ");
        lblTotRevVal.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTotRevVal.setForeground(COLOR_BLUE);
        pnlTotalRev.add(lblTotRevKey, BorderLayout.WEST);
        pnlTotalRev.add(lblTotRevVal, BorderLayout.EAST);
        body.add(pnlTotalRev);
        body.add(Box.createVerticalStrut(16));

        // 3. Khối kiểm kê két tiền & đối soát chênh lệch
        JLabel lblDrawerTitle = new JLabel("Kiểm kê & Đối soát két tiền mặt");
        lblDrawerTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblDrawerTitle.setForeground(COLOR_DARK);
        lblDrawerTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(lblDrawerTitle);
        body.add(Box.createVerticalStrut(8));

        JPanel pnlDrawer = new JPanel();
        pnlDrawer.setLayout(new BoxLayout(pnlDrawer, BoxLayout.Y_AXIS));
        pnlDrawer.setBackground(COLOR_BG_SUB);
        pnlDrawer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER),
                new EmptyBorder(12, 14, 12, 14)
        ));
        pnlDrawer.setAlignmentX(Component.LEFT_ALIGNMENT);

        pnlDrawer.add(drawerRow("Tiền quỹ đầu ca (khi mở ca):", nf.format(quyDauCa) + " đ", false, COLOR_DARK));
        pnlDrawer.add(Box.createVerticalStrut(6));
        pnlDrawer.add(drawerRow("+ Tiền mặt thu trong ca:", nf.format(tk.doanhThuTienMat()) + " đ", false, COLOR_GREEN));
        pnlDrawer.add(Box.createVerticalStrut(6));
        pnlDrawer.add(drawerRow("= Tiền mặt lý thuyết trong két:", nf.format(tienMatLyThuyet) + " đ", true, COLOR_BLUE));
        pnlDrawer.add(Box.createVerticalStrut(12));

        JLabel lblActual = new JLabel("Tiền mặt thực tế kiểm đếm trong két (VNĐ) *");
        lblActual.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblActual.setForeground(COLOR_DARK);
        lblActual.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextField txtThucTe = new JTextField(tienMatLyThuyet.toPlainString());
        txtThucTe.setFont(new Font("Segoe UI", Font.BOLD, 18));
        txtThucTe.setForeground(COLOR_DARK);
        txtThucTe.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        txtThucTe.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtThucTe.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BLUE, 1),
                new EmptyBorder(5, 12, 5, 12)
        ));

        JLabel lblDiff = new JLabel("✓ Khớp két (Chênh lệch: 0 đ)", SwingConstants.CENTER);
        lblDiff.setOpaque(true);
        lblDiff.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblDiff.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblDiff.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        lblDiff.setPreferredSize(new Dimension(100, 42));

        Runnable updateDiff = () -> {
            String raw = txtThucTe.getText().trim().replaceAll("[.,\\s]", "");
            if (raw.isEmpty() || !raw.matches("\\d+")) {
                lblDiff.setBackground(new Color(254, 242, 242));
                lblDiff.setForeground(COLOR_RED);
                lblDiff.setBorder(BorderFactory.createLineBorder(new Color(252, 165, 165)));
                lblDiff.setText("Vui lòng nhập số tiền thực tế hợp lệ");
                return;
            }
            BigDecimal thucTe = new BigDecimal(raw);
            BigDecimal chenh = thucTe.subtract(tienMatLyThuyet);
            int cmp = chenh.compareTo(BigDecimal.ZERO);
            if (cmp == 0) {
                lblDiff.setBackground(new Color(236, 253, 245));
                lblDiff.setForeground(COLOR_GREEN);
                lblDiff.setBorder(BorderFactory.createLineBorder(new Color(167, 243, 208)));
                lblDiff.setText("✓ Khớp két tiền mặt (Chênh lệch: 0 đ)");
            } else if (cmp > 0) {
                lblDiff.setBackground(new Color(239, 246, 255));
                lblDiff.setForeground(COLOR_BLUE);
                lblDiff.setBorder(BorderFactory.createLineBorder(new Color(147, 197, 253)));
                lblDiff.setText("▲ Thừa két: +" + nf.format(chenh) + " đ");
            } else {
                lblDiff.setBackground(new Color(254, 242, 242));
                lblDiff.setForeground(COLOR_RED);
                lblDiff.setBorder(BorderFactory.createLineBorder(new Color(252, 165, 165)));
                lblDiff.setText("▼ Thiếu két: " + nf.format(chenh) + " đ");
            }
        };
        updateDiff.run();

        txtThucTe.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateDiff.run(); }
            public void removeUpdate(DocumentEvent e) { updateDiff.run(); }
            public void changedUpdate(DocumentEvent e) { updateDiff.run(); }
        });

        pnlDrawer.add(lblActual);
        pnlDrawer.add(Box.createVerticalStrut(6));
        pnlDrawer.add(txtThucTe);
        pnlDrawer.add(Box.createVerticalStrut(10));
        pnlDrawer.add(lblDiff);

        body.add(pnlDrawer);

        // Thanh nút chân trang
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(COLOR_BG_SUB);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDER),
                new EmptyBorder(10, 18, 10, 18)
        ));

        JCheckBox chkInReport = new JCheckBox("Xem & In Report biên bản kết ca", true);
        chkInReport.setOpaque(false);
        chkInReport.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        footer.add(chkInReport, BorderLayout.WEST);

        JPanel pnlBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlBtns.setOpaque(false);
        JButton btnHuy = createBtn("Hủy", Color.WHITE, COLOR_DARK, COLOR_BORDER, 13);
        JButton btnXacNhan = createBtn("🔒 Xác nhận kết ca", new Color(217, 119, 6), Color.WHITE, new Color(217, 119, 6), 13);

        btnHuy.addActionListener(e -> dialog.dispose());
        btnXacNhan.addActionListener(e -> {
            String raw = txtThucTe.getText().trim().replaceAll("[.,\\s]", "");
            if (raw.isEmpty() || !raw.matches("\\d+")) {
                JOptionPane.showMessageDialog(dialog,
                        "Vui lòng nhập số tiền mặt thực tế trong két hợp lệ!",
                        "Dữ liệu không hợp lệ", JOptionPane.WARNING_MESSAGE);
                txtThucTe.requestFocusInWindow();
                return;
            }
            BigDecimal thucTe = new BigDecimal(raw);
            BigDecimal chenhLech = thucTe.subtract(tienMatLyThuyet);
            int confirm = JOptionPane.showConfirmDialog(dialog,
                    "Xác nhận kết ca [" + ca.getMaCa() + "]?\n"
                            + "• Tổng doanh thu: " + nf.format(tk.tongDoanhThu()) + " đ\n"
                            + "• Tiền mặt thực tế: " + nf.format(thucTe) + " đ\n"
                            + "• Chênh lệch két: " + nf.format(chenhLech) + " đ\n\n"
                            + "Sau khi kết ca sẽ không thể lập thêm hóa đơn cho ca này.",
                    "Xác nhận kết ca", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;

            try {
                dao.ketCa(ca.getMaCa(), tk.tongDoanhThu(), thucTe, chenhLech);
                closed[0] = true;
                dialog.dispose();

                if (chkInReport.isSelected()) {
                    ReportService.ShiftCloseData rData = new ReportService.ShiftCloseData(
                            ca.getMaCa(), nvStr, tgMo, LocalDateTime.now().format(DTF),
                            tk.soHoaDon(), tk.tongDoanhThu(),
                            tk.doanhThuTienMat(), tk.doanhThuChuyenKhoan(), tk.doanhThuTraGop(),
                            quyDauCa, tienMatLyThuyet, thucTe, chenhLech
                    );
                    var pages = ReportService.renderShiftClose(rData);
                    ReportService.showPreview(owner, "Biên bản kết ca - " + ca.getMaCa(),
                            "BienBanKetCa_" + ca.getMaCa(), pages, null);
                } else {
                    JOptionPane.showMessageDialog(owner, "Đã kết ca [" + ca.getMaCa() + "] thành công!",
                            "Kết ca thành công", JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Lỗi kết ca", JOptionPane.ERROR_MESSAGE);
            }
        });

        pnlBtns.add(btnHuy);
        pnlBtns.add(btnXacNhan);
        footer.add(pnlBtns, BorderLayout.EAST);

        dialog.add(body, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(() -> {
            txtThucTe.requestFocusInWindow();
            txtThucTe.selectAll();
        });
        dialog.setVisible(true);
        return closed[0];
    }

    // =========================================================================
    // HELPER UI
    // =========================================================================

    private static JLabel metaLabel(String key, String value, boolean bold) {
        String valHtml = bold ? "<b>" + value + "</b>" : value;
        JLabel lbl = new JLabel("<html><span style='color:#64748b;'>" + key
                + "</span><span style='color:#1e293b;'>" + valHtml + "</span></html>");
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        return lbl;
    }

    private static JPanel createKpiTile(String label, String value, Color valColor) {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, 2));
        p.setBackground(COLOR_BG_SUB);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER),
                new EmptyBorder(8, 10, 8, 10)
        ));
        JLabel l1 = new JLabel(label);
        l1.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        l1.setForeground(COLOR_GRAY);
        JLabel l2 = new JLabel(value);
        l2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l2.setForeground(valColor);
        p.add(l1);
        p.add(l2);
        return p;
    }

    private static JPanel drawerRow(String key, String value, boolean bold, Color valColor) {
        JPanel r = new JPanel(new BorderLayout());
        r.setOpaque(false);
        r.setAlignmentX(Component.LEFT_ALIGNMENT);
        r.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        JLabel k = new JLabel(key);
        k.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, 12));
        k.setForeground(bold ? COLOR_DARK : COLOR_GRAY);
        JLabel v = new JLabel(value);
        v.setFont(new Font("Segoe UI", Font.BOLD, bold ? 14 : 12));
        v.setForeground(valColor);
        r.add(k, BorderLayout.WEST);
        r.add(v, BorderLayout.EAST);
        return r;
    }

    private static JButton createBtn(String text, Color bg, Color fg, Color border, int fontSize) {
        JButton b = new JButton(text);
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setFont(new Font("Segoe UI", Font.BOLD, fontSize));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setRolloverEnabled(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1),
                new EmptyBorder(6, 12, 6, 12)
        ));
        return b;
    }
}
