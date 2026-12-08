package ui;

import connect.PhienDangNhap;
import dao.TrangChu_DAO;
import dao.TrangChu_DAO.DoanhThuNgay;
import dao.TrangChu_DAO.TongQuanKPI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PNL_TrangChu extends JPanel {
    private final Color bgMain = new Color(245, 247, 250);
    private final Color bgWhite = Color.WHITE;
    private final Color textDark = new Color(30, 41, 59);
    private final Color textGray = new Color(100, 116, 139);
    private final Color colorBlue = new Color(37, 99, 235);
    private final Color colorGreen = new Color(22, 163, 74);
    private final Color colorRed = new Color(220, 38, 38);

    private final TrangChu_DAO trangChuDAO = new TrangChu_DAO();
    private final NumberFormat nf = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));

    private JComboBox<String> cbThang;
    private JComboBox<Integer> cbNam;
    private JLabel lblDoanhThuVal, lblDoanhThuTrend;
    private JLabel lblDonHangVal, lblDonHangTrend;
    private JLabel lblKhachHangVal, lblKhachHangTrend;
    private JLabel lblSanPhamVal, lblSanPhamTrend;
    private JLabel lblChartTitle;
    private LineChartPanel chartPanel;

    private record DashboardSnapshot(TongQuanKPI kpi, List<DoanhThuNgay> daily, int thang, int nam) {}

    class RoundedPanel extends JPanel {
        private final int radius;
        RoundedPanel(int radius, Color bg) {
            this.radius = radius;
            setBackground(bg);
            setOpaque(false);
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(new Color(232, 236, 242));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public PNL_TrangChu() {
        setLayout(new BorderLayout(0, 16));
        setBackground(bgMain);
        setBorder(new EmptyBorder(18, 22, 18, 22));

        // 1. HEADER + BỘ LỌC THÁNG / NĂM
        JPanel pnlHeader = new JPanel(new BorderLayout(10, 0));
        pnlHeader.setOpaque(false);

        JPanel pnlTitle = new JPanel(new GridLayout(2, 1, 0, 2));
        pnlTitle.setOpaque(false);
        JLabel lblTitle = new JLabel("Tổng quan");
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTitle.setForeground(textDark);

        String subText = PhienDangNhap.isBanHang()
                ? "Hiệu suất bán hàng cá nhân của " + PhienDangNhap.getHoTen()
                : (PhienDangNhap.isCSKH()
                        ? "Tổng quan khách hàng và hoạt động chăm sóc khách hàng"
                        : "Dữ liệu kinh doanh gần đây và hiệu suất toàn trung tâm");
        JLabel lblSub = new JLabel(subText);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(textGray);
        pnlTitle.add(lblTitle);
        pnlTitle.add(lblSub);

        JPanel pnlControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        pnlControls.setOpaque(false);

        LocalDate today = LocalDate.now();
        String[] months = new String[12];
        for (int i = 0; i < 12; i++) months[i] = "Tháng " + (i + 1);
        cbThang = new JComboBox<>(months);
        cbThang.setSelectedIndex(today.getMonthValue() - 1);
        cbThang.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cbThang.setBackground(Color.WHITE);
        cbThang.setPreferredSize(new Dimension(105, 32));

        cbNam = new JComboBox<>(new Integer[]{2024, 2025, 2026, 2027});
        cbNam.setSelectedItem(today.getYear());
        cbNam.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cbNam.setBackground(Color.WHITE);
        cbNam.setPreferredSize(new Dimension(85, 32));

        JButton btnRefresh = new JButton("Làm mới");
        btnRefresh.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRefresh.setBackground(colorBlue);
        btnRefresh.setForeground(Color.WHITE);
        btnRefresh.setFocusPainted(false);
        btnRefresh.setBorderPainted(false);
        btnRefresh.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnRefresh.setPreferredSize(new Dimension(95, 32));

        cbThang.addActionListener(e -> refreshData());
        cbNam.addActionListener(e -> refreshData());
        btnRefresh.addActionListener(e -> refreshData());

        pnlControls.add(cbThang);
        pnlControls.add(cbNam);
        pnlControls.add(btnRefresh);

        pnlHeader.add(pnlTitle, BorderLayout.WEST);
        pnlHeader.add(pnlControls, BorderLayout.EAST);
        add(pnlHeader, BorderLayout.NORTH);

        // 2. PHẦN NỘI DUNG: 4 THẺ KPI + BIỂU ĐỒ ĐƯỜNG
        JPanel pnlCenter = new JPanel(new BorderLayout(0, 16));
        pnlCenter.setOpaque(false);

        JPanel pnlCardsKPI = new JPanel(new GridLayout(1, 4, 15, 0));
        pnlCardsKPI.setOpaque(false);
        pnlCardsKPI.setPreferredSize(new Dimension(0, 130));

        lblDoanhThuVal = new JLabel("0 đ");
        lblDoanhThuTrend = new JLabel("Đang tải...");
        lblDonHangVal = new JLabel("0 đơn");
        lblDonHangTrend = new JLabel("Đang tải...");
        lblKhachHangVal = new JLabel("0 người");
        lblKhachHangTrend = new JLabel("Đang tải...");
        lblSanPhamVal = new JLabel("0 sản phẩm");
        lblSanPhamTrend = new JLabel("Đang tải...");

        String tieuDeDT = PhienDangNhap.isBanHang() ? "Doanh số cá nhân" : "Tổng doanh thu";
        pnlCardsKPI.add(createKpiCard(tieuDeDT, "/icon/ic_doanhthu.png", new Color(239, 246, 255), lblDoanhThuVal, lblDoanhThuTrend));
        pnlCardsKPI.add(createKpiCard("Đơn hàng mới", "/icon/ic_hoadon2.png", new Color(236, 253, 245), lblDonHangVal, lblDonHangTrend));
        pnlCardsKPI.add(createKpiCard("Khách hàng mới", "/icon/ic_khachhang.png", new Color(254, 243, 199), lblKhachHangVal, lblKhachHangTrend));
        pnlCardsKPI.add(createKpiCard("Sản phẩm đã bán", "/icon/ic_sanpham.png", new Color(243, 232, 255), lblSanPhamVal, lblSanPhamTrend));

        pnlCenter.add(pnlCardsKPI, BorderLayout.NORTH);

        // 3. KHUNG BIỂU ĐỒ XU HƯỚNG DOANH THU
        RoundedPanel pnlChartWrap = new RoundedPanel(14, bgWhite);
        pnlChartWrap.setLayout(new BorderLayout(0, 10));
        pnlChartWrap.setBorder(new EmptyBorder(16, 18, 16, 18));

        lblChartTitle = new JLabel("Xu hướng doanh thu theo ngày");
        lblChartTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblChartTitle.setForeground(textDark);
        pnlChartWrap.add(lblChartTitle, BorderLayout.NORTH);

        if (PhienDangNhap.isCSKH()) {
            JLabel lblNote = new JLabel("Biểu đồ doanh thu chỉ hiển thị cho Quản lý và Nhân viên Bán hàng.", SwingConstants.CENTER);
            lblNote.setFont(new Font("Segoe UI", Font.ITALIC, 13));
            lblNote.setForeground(textGray);
            pnlChartWrap.add(lblNote, BorderLayout.CENTER);
        } else {
            chartPanel = new LineChartPanel();
            pnlChartWrap.add(chartPanel, BorderLayout.CENTER);
        }

        pnlCenter.add(pnlChartWrap, BorderLayout.CENTER);
        add(pnlCenter, BorderLayout.CENTER);

        refreshData();
    }

    private JPanel createKpiCard(String title, String iconPath, Color iconBg, JLabel lblVal, JLabel lblTrend) {
        RoundedPanel card = new RoundedPanel(14, bgWhite);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lblTitle.setForeground(textGray);

        JLabel lblIcon = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(iconBg);
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lblIcon.setPreferredSize(new Dimension(36, 36));
        lblIcon.setHorizontalAlignment(SwingConstants.CENTER);
        try {
            URL url = getClass().getResource(iconPath);
            if (url != null) {
                Image img = new ImageIcon(url).getImage().getScaledInstance(20, 20, Image.SCALE_SMOOTH);
                lblIcon.setIcon(new ImageIcon(img));
            }
        } catch (Exception ignored) {}

        top.add(lblTitle, BorderLayout.WEST);
        top.add(lblIcon, BorderLayout.EAST);

        lblVal.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblVal.setForeground(textDark);

        lblTrend.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblTrend.setForeground(textGray);

        card.add(top, BorderLayout.NORTH);
        card.add(lblVal, BorderLayout.CENTER);
        card.add(lblTrend, BorderLayout.SOUTH);
        return card;
    }

    public void refreshData() {
        int thang = cbThang.getSelectedIndex() + 1;
        int nam = (Integer) cbNam.getSelectedItem();
        String maNVLoc = PhienDangNhap.isBanHang() ? PhienDangNhap.getMaNV() : null;

        new SwingWorker<DashboardSnapshot, Void>() {
            @Override
            protected DashboardSnapshot doInBackground() {
                TongQuanKPI kpi = trangChuDAO.layTongQuanKPI(thang, nam, maNVLoc);
                List<DoanhThuNgay> daily = PhienDangNhap.isCSKH()
                        ? List.of()
                        : trangChuDAO.layDoanhThuTheoNgay(thang, nam, maNVLoc);
                return new DashboardSnapshot(kpi, daily, thang, nam);
            }

            @Override
            protected void done() {
                try {
                    DashboardSnapshot snap = get();
                    TongQuanKPI k = snap.kpi();

                    if (PhienDangNhap.isCSKH()) {
                        lblDoanhThuVal.setText("Ẩn theo quyền");
                        lblDoanhThuTrend.setText("Dành cho Quản lý / Bán hàng");
                        lblDoanhThuTrend.setForeground(textGray);
                    } else {
                        lblDoanhThuVal.setText(nf.format(k.doanhThu()) + " đ");
                        capNhatTrend(lblDoanhThuTrend, k.doanhThu(), k.doanhThuThangTruoc());
                    }

                    lblDonHangVal.setText(nf.format(k.soDonHang()) + " đơn");
                    capNhatTrend(lblDonHangTrend, BigDecimal.valueOf(k.soDonHang()), BigDecimal.valueOf(k.soDonHangThangTruoc()));

                    lblKhachHangVal.setText(nf.format(k.khachHangMoi()) + " người");
                    capNhatTrend(lblKhachHangTrend, BigDecimal.valueOf(k.khachHangMoi()), BigDecimal.valueOf(k.khachHangMoiThangTruoc()));

                    lblSanPhamVal.setText(nf.format(k.sanPhamDaBan()) + " sản phẩm");
                    capNhatTrend(lblSanPhamTrend, BigDecimal.valueOf(k.sanPhamDaBan()), BigDecimal.valueOf(k.sanPhamDaBanThangTruoc()));

                    lblChartTitle.setText("Xu hướng doanh thu tháng " + snap.thang() + "/" + snap.nam());
                    if (chartPanel != null) {
                        chartPanel.setData(snap.thang(), snap.nam(), snap.daily());
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }.execute();
    }

    private void capNhatTrend(JLabel label, BigDecimal nay, BigDecimal truoc) {
        if (truoc.compareTo(BigDecimal.ZERO) == 0) {
            if (nay.compareTo(BigDecimal.ZERO) == 0) {
                label.setText("0% so với tháng trước");
                label.setForeground(textGray);
            } else {
                label.setText("▲ +100% (mới phát sinh)");
                label.setForeground(colorGreen);
            }
            return;
        }
        BigDecimal pct = nay.subtract(truoc)
                .multiply(BigDecimal.valueOf(100))
                .divide(truoc, 1, RoundingMode.HALF_UP);
        if (pct.compareTo(BigDecimal.ZERO) >= 0) {
            label.setText("▲ +" + pct.toPlainString() + "% so với tháng trước");
            label.setForeground(colorGreen);
        } else {
            label.setText("▼ " + pct.toPlainString() + "% so với tháng trước");
            label.setForeground(colorRed);
        }
    }

    /** Biểu đồ đường doanh thu theo từng ngày trong tháng (có Gradient & Tooltip khi di chuột). */
    private class LineChartPanel extends JPanel {
        private int thang = LocalDate.now().getMonthValue();
        private int nam = LocalDate.now().getYear();
        private long[] values = new long[31];
        private int daysInMonth = 31;
        private final List<Point> plotPoints = new ArrayList<>();
        private int hoveredDay = -1;

        LineChartPanel() {
            setBackground(Color.WHITE);
            setOpaque(true);
            ToolTipManager.sharedInstance().registerComponent(this);
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int found = -1;
                    for (int i = 0; i < plotPoints.size(); i++) {
                        Point p = plotPoints.get(i);
                        if (p.distance(e.getPoint()) <= 12) {
                            found = i;
                            break;
                        }
                    }
                    if (found != hoveredDay) {
                        hoveredDay = found;
                        if (hoveredDay >= 0) {
                            int day = hoveredDay + 1;
                            setToolTipText(String.format("Ngày %02d/%02d/%d: %s đ",
                                    day, thang, nam, nf.format(values[hoveredDay])));
                        } else {
                            setToolTipText(null);
                        }
                        repaint();
                    }
                }
            });
        }

        void setData(int thang, int nam, List<DoanhThuNgay> daily) {
            this.thang = thang;
            this.nam = nam;
            this.daysInMonth = YearMonth.of(nam, thang).lengthOfMonth();
            this.values = new long[daysInMonth];
            if (daily != null) {
                for (DoanhThuNgay d : daily) {
                    if (d.ngay() >= 1 && d.ngay() <= daysInMonth) {
                        values[d.ngay() - 1] = d.doanhThu().longValue();
                    }
                }
            }
            this.hoveredDay = -1;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int padL = 78, padR = 24, padT = 20, padB = 36;
            int w = getWidth() - padL - padR;
            int h = getHeight() - padT - padB;
            if (w <= 40 || h <= 40) {
                g2.dispose();
                return;
            }

            long maxVal = 0;
            for (long v : values) if (v > maxVal) maxVal = v;
            long yMax = tinhMocMax(maxVal);

            // Lưới ngang + nhãn trục Y (5 mốc)
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            Stroke dashed = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{4, 4}, 0);
            for (int i = 0; i <= 4; i++) {
                int y = padT + h - (h * i / 4);
                long tickVal = yMax * i / 4;
                g2.setColor(new Color(235, 240, 246));
                g2.setStroke(i == 0 ? new BasicStroke(1.2f) : dashed);
                g2.drawLine(padL, y, padL + w, y);

                String lbl = formatTrucY(tickVal);
                g2.setColor(textGray);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(lbl, padL - fm.stringWidth(lbl) - 10, y + 4);
            }

            // Tính tọa độ từng ngày
            plotPoints.clear();
            int[] xs = new int[daysInMonth];
            int[] ys = new int[daysInMonth];
            for (int i = 0; i < daysInMonth; i++) {
                int x = padL + (daysInMonth == 1 ? w / 2 : (int) Math.round((double) i * w / (daysInMonth - 1)));
                int y = padT + h - (yMax == 0 ? 0 : (int) Math.round((double) values[i] * h / yMax));
                xs[i] = x;
                ys[i] = y;
                plotPoints.add(new Point(x, y));

                // Nhãn trục X (cách đều để không chồng chữ)
                if (i == 0 || i == daysInMonth - 1 || (i + 1) % 3 == 0) {
                    String dayLbl = String.valueOf(i + 1);
                    g2.setColor(textGray);
                    int sw = g2.getFontMetrics().stringWidth(dayLbl);
                    g2.drawString(dayLbl, x - sw / 2, padT + h + 18);
                }
            }

            if (maxVal == 0) {
                g2.setColor(textGray);
                g2.setFont(new Font("Segoe UI", Font.ITALIC, 13));
                String msg = "Chưa có dữ liệu doanh thu trong tháng " + thang + "/" + nam + ".";
                int sw = g2.getFontMetrics().stringWidth(msg);
                g2.drawString(msg, padL + (w - sw) / 2, padT + h / 2);
                g2.dispose();
                return;
            }

            // Tô vùng chuyển sắc dưới đường gấp khúc
            Polygon area = new Polygon();
            area.addPoint(xs[0], padT + h);
            for (int i = 0; i < daysInMonth; i++) area.addPoint(xs[i], ys[i]);
            area.addPoint(xs[daysInMonth - 1], padT + h);
            g2.setPaint(new GradientPaint(0, padT, new Color(37, 99, 235, 65), 0, padT + h, new Color(37, 99, 235, 5)));
            g2.fillPolygon(area);

            // Vẽ đường gấp khúc chính
            g2.setColor(colorBlue);
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolyline(xs, ys, daysInMonth);

            // Vẽ điểm tròn (nổi bật các ngày có doanh thu hoặc đang di chuột)
            for (int i = 0; i < daysInMonth; i++) {
                if (values[i] > 0 || i == hoveredDay) {
                    int r = (i == hoveredDay) ? 6 : 4;
                    g2.setColor(Color.WHITE);
                    g2.fillOval(xs[i] - r - 1, ys[i] - r - 1, (r + 1) * 2, (r + 1) * 2);
                    g2.setColor(i == hoveredDay ? new Color(29, 78, 216) : colorBlue);
                    g2.fillOval(xs[i] - r, ys[i] - r, r * 2, r * 2);
                }
            }

            g2.dispose();
        }

        private long tinhMocMax(long maxVal) {
            if (maxVal <= 0) return 10_000_000L;
            long step = 10_000_000L;
            if (maxVal <= 5_000_000L) step = 1_000_000L;
            else if (maxVal <= 20_000_000L) step = 5_000_000L;
            return ((maxVal + step - 1) / step) * step;
        }

        private String formatTrucY(long val) {
            if (val == 0) return "0 đ";
            if (val >= 1_000_000L) {
                long trieu = val / 1_000_000L;
                return trieu + " tr";
            }
            return nf.format(val);
        }
    }
}
