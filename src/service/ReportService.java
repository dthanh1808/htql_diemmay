package service;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.awt.print.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.*;
import java.util.List;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Dịch vụ tạo, xem trước (Report Preview), in trực tiếp và xuất PDF dạng Report chuẩn A4
 * cho Hóa đơn bán hàng và Báo cáo thống kê (không phụ thuộc thư viện ngoài).
 */
public final class ReportService {
    private static final int PAGE_W = 1240;
    private static final int PAGE_H = 1754;
    private static final int MARGIN_X = 72;
    private static final int CONTENT_W = PAGE_W - MARGIN_X * 2;
    private static final int FOOTER_Y = 1690;
    private static final int MAX_BODY_Y = 1625;

    private static final Color COLOR_BLUE = new Color(37, 99, 235);
    private static final Color COLOR_NAVY = new Color(30, 58, 138);
    private static final Color COLOR_DARK = new Color(30, 41, 59);
    private static final Color COLOR_GRAY = new Color(100, 116, 139);
    private static final Color COLOR_LIGHT_BG = new Color(248, 250, 252);
    private static final Color COLOR_SOFT_BLUE = new Color(239, 246, 255);
    private static final Color COLOR_BORDER = new Color(203, 213, 225);
    private static final Color COLOR_ROW_ALT = new Color(248, 250, 252);
    private static final Color COLOR_GREEN = new Color(22, 163, 74);

    private static final String FONT_FAMILY = "Segoe UI";

    private ReportService() {}

    // =========================================================================
    // DATA MODELS
    // =========================================================================

    public record InvoiceItem(
            int stt, String maSKU, String tenSP, String baoHanh,
            int soLuong, long donGia, long thanhTien) {}

    public record InvoiceData(
            String maHD, String ngayLap, String thuNgan, String trangThai,
            String tenKH, String sdtKH, String phuongThucTT,
            boolean yeuCauGiao, String ghiChuGiao,
            List<InvoiceItem> items,
            long tamTinh, long tongGiamGia, long tongThanhToan,
            List<String[]> chiTietGiamGia,
            List<String[]> chiTietThanhToan) {}

    public record StatsRow(
            String nhom, int soHD, long soSP,
            BigDecimal tienHang, BigDecimal giamGia, BigDecimal doanhThu) {}

    public record StatsData(
            String tieuDe, String dieuKienLoc, String nguoiLap, String ngayXuat,
            List<StatsRow> rows) {}

    public record ShiftCloseData(
            String maCa, String nhanVienKetCa, String thoiGianMo, String thoiGianDong,
            int soHoaDon, BigDecimal tongDoanhThu,
            BigDecimal dtTienMat, BigDecimal dtChuyenKhoan, BigDecimal dtTraGop,
            BigDecimal tienQuyDauCa, BigDecimal tienMatLyThuyet,
            BigDecimal tienMatThucTe, BigDecimal tienChenhLech) {}

    // =========================================================================
    // 1. RENDER REPORT HÓA ĐƠN BÁN HÀNG (A4 NHIỀU TRANG)
    // =========================================================================

    public static List<BufferedImage> renderInvoice(InvoiceData data) {
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        PageBuilder pb = new PageBuilder();
        pb.newPage();

        // Header doanh nghiệp
        drawCompanyHeader(pb.g, "HÓA ĐƠN BÁN HÀNG", "Mã hóa đơn: " + safe(data.maHD()));
        pb.y = 265;

        // Khối thông tin hóa đơn (2 cột)
        int boxH = data.yeuCauGiao() ? 195 : 158;
        pb.g.setColor(COLOR_LIGHT_BG);
        pb.g.fillRoundRect(MARGIN_X, pb.y, CONTENT_W, boxH, 16, 16);
        pb.g.setColor(COLOR_BORDER);
        pb.g.setStroke(new BasicStroke(1.2f));
        pb.g.drawRoundRect(MARGIN_X, pb.y, CONTENT_W, boxH, 16, 16);

        int col1X = MARGIN_X + 24;
        int col2X = MARGIN_X + CONTENT_W / 2 + 20;
        int rowY = pb.y + 38;
        drawMetaPair(pb.g, col1X, rowY, "Mã hóa đơn:", safe(data.maHD()), true);
        drawMetaPair(pb.g, col2X, rowY, "Ngày lập:", safe(data.ngayLap()), false);
        rowY += 36;
        drawMetaPair(pb.g, col1X, rowY, "Khách hàng:", safe(data.tenKH()), true);
        drawMetaPair(pb.g, col2X, rowY, "Số điện thoại:", safe(data.sdtKH()).isEmpty() ? "---" : data.sdtKH(), false);
        rowY += 36;
        drawMetaPair(pb.g, col1X, rowY, "Thu ngân:", safe(data.thuNgan()), false);
        drawMetaPair(pb.g, col2X, rowY, "Trạng thái:", safe(data.trangThai()), true);
        rowY += 36;
        drawMetaPair(pb.g, col1X, rowY, "Phương thức TT:", safe(data.phuongThucTT()), false);
        if (data.yeuCauGiao()) {
            rowY += 36;
            String shipText = safe(data.ghiChuGiao()).isEmpty() ? "Có yêu cầu giao hàng & lắp đặt" : data.ghiChuGiao();
            drawMetaPair(pb.g, col1X, rowY, "Giao hàng & Lắp đặt:", shipText, false);
        }
        pb.y += boxH + 28;

        // Bảng chi tiết sản phẩm
        int[] colW = {60, 125, 395, 115, 70, 165, 170}; // sum = 1100
        String[] headers = {"STT", "Mã SKU", "Tên sản phẩm", "Bảo hành", "SL", "Đơn giá (đ)", "Thành tiền (đ)"};
        int[] aligns = {0, 0, -1, 0, 0, 1, 1}; // -1 left, 0 center, 1 right

        drawTableHeader(pb.g, pb.y, colW, headers, aligns);
        pb.y += 46;

        Font rowFont = new Font(FONT_FAMILY, Font.PLAIN, 19);
        int idx = 0;
        for (InvoiceItem item : data.items()) {
            pb.g.setFont(rowFont);
            List<String> wrappedName = wrapText(pb.g.getFontMetrics(), safe(item.tenSP()), colW[2] - 20);
            int rowH = Math.max(44, wrappedName.size() * 26 + 18);

            if (pb.y + rowH > MAX_BODY_Y) {
                pb.newPage();
                pb.y = 95;
                drawTableHeader(pb.g, pb.y, colW, headers, aligns);
                pb.y += 46;
            }

            if (idx % 2 == 1) {
                pb.g.setColor(COLOR_ROW_ALT);
                pb.g.fillRect(MARGIN_X, pb.y, CONTENT_W, rowH);
            }

            String[] cells = {
                    String.valueOf(item.stt()),
                    safe(item.maSKU()),
                    safe(item.tenSP()),
                    safe(item.baoHanh()).isEmpty() ? "---" : item.baoHanh(),
                    String.valueOf(item.soLuong()),
                    nf.format(item.donGia()),
                    nf.format(item.thanhTien())
            };
            drawTableRow(pb.g, pb.y, rowH, colW, cells, aligns, rowFont, COLOR_DARK, wrappedName, 2);
            pb.y += rowH;
            idx++;
        }

        // Đường kết bảng
        pb.g.setColor(COLOR_NAVY);
        pb.g.setStroke(new BasicStroke(1.5f));
        pb.g.drawLine(MARGIN_X, pb.y, MARGIN_X + CONTENT_W, pb.y);
        pb.y += 28;

        // Ước lượng chiều cao khối tổng kết + chữ ký + lời cảm ơn để tránh tách rời xấu
        int discountLines = (data.chiTietGiamGia() != null && !data.chiTietGiamGia().isEmpty())
                ? data.chiTietGiamGia().size() : 1;
        int payLines = data.chiTietThanhToan() != null ? data.chiTietThanhToan().size() : 0;
        int summaryBoxH = 22 + 38 + discountLines * 38 + 16 + 62 + 16 + (payLines > 0 ? payLines * 38 + 10 : 0) + 14;
        int signatureAndThanksH = 275;
        if (pb.y + summaryBoxH + signatureAndThanksH > MAX_BODY_Y) {
            pb.newPage();
            pb.y = 100;
        }

        // Khối tổng kết dàn đều toàn chiều rộng bảng sản phẩm (CONTENT_W)
        int boxY = pb.y;
        pb.g.setColor(COLOR_LIGHT_BG);
        pb.g.fillRoundRect(MARGIN_X, boxY, CONTENT_W, summaryBoxH, 14, 14);
        pb.g.setColor(COLOR_BORDER);
        pb.g.setStroke(new BasicStroke(1.2f));
        pb.g.drawRoundRect(MARGIN_X, boxY, CONTENT_W, summaryBoxH, 14, 14);

        int innerX = MARGIN_X + 28;
        int innerW = CONTENT_W - 56;
        int curY = boxY + 20;

        curY = drawFullSummaryLine(pb.g, innerX, innerW, curY, "Tạm tính:", nf.format(data.tamTinh()) + " đ", COLOR_DARK);

        if (data.chiTietGiamGia() != null && !data.chiTietGiamGia().isEmpty()) {
            for (String[] pair : data.chiTietGiamGia()) {
                curY = drawFullSummaryLine(pb.g, innerX, innerW, curY, pair[0] + ":", pair[1], COLOR_GREEN);
            }
        } else {
            String giamStr = data.tongGiamGia() > 0 ? ("-" + nf.format(data.tongGiamGia()) + " đ") : "0 đ";
            Color giamColor = data.tongGiamGia() > 0 ? COLOR_GREEN : COLOR_DARK;
            curY = drawFullSummaryLine(pb.g, innerX, innerW, curY, "Khuyến mãi / Giảm giá:", giamStr, giamColor);
        }

        curY += 6;
        pb.g.setColor(COLOR_BORDER);
        pb.g.setStroke(new BasicStroke(1f));
        pb.g.drawLine(innerX, curY, innerX + innerW, curY);
        curY += 12;

        // Thanh nổi bật TỔNG THANH TOÁN dàn đều full-width
        int totalH = 60;
        pb.g.setColor(COLOR_SOFT_BLUE);
        pb.g.fillRoundRect(innerX, curY, innerW, totalH, 10, 10);
        pb.g.setColor(COLOR_BLUE);
        pb.g.setStroke(new BasicStroke(1.6f));
        pb.g.drawRoundRect(innerX, curY, innerW, totalH, 10, 10);

        pb.g.setFont(new Font(FONT_FAMILY, Font.BOLD, 23));
        pb.g.setColor(COLOR_NAVY);
        pb.g.drawString("TỔNG THANH TOÁN:", innerX + 20, curY + 39);

        String totalStr = nf.format(data.tongThanhToan()) + " đ";
        pb.g.setFont(new Font(FONT_FAMILY, Font.BOLD, 26));
        pb.g.setColor(COLOR_BLUE);
        int tw = pb.g.getFontMetrics().stringWidth(totalStr);
        pb.g.drawString(totalStr, innerX + innerW - tw - 20, curY + 40);
        curY += totalH + 14;

        if (data.chiTietThanhToan() != null && !data.chiTietThanhToan().isEmpty()) {
            for (String[] pair : data.chiTietThanhToan()) {
                curY = drawFullSummaryLine(pb.g, innerX, innerW, curY, pair[0] + ":", pair[1], COLOR_GRAY);
            }
        }

        pb.y = boxY + summaryBoxH + 46;

        // Khu vực chữ ký to rõ: tự điền tên khách hàng (khách vãng lai / khách lẻ để trống)
        String tenKhachKy = resolveCustomerSignatureName(data.tenKH());
        drawInvoiceSignatureBlock(pb.g, pb.y,
                "KHÁCH HÀNG", tenKhachKy,
                "THU NGÂN LẬP PHIẾU", safe(data.thuNgan()));

        // Lời cảm ơn cuối hóa đơn
        pb.y += 180;
        if (pb.y < MAX_BODY_Y) {
            pb.g.setFont(new Font(FONT_FAMILY, Font.ITALIC, 18));
            pb.g.setColor(COLOR_GRAY);
            drawCenteredString(pb.g, "Cảm ơn Quý khách đã mua sắm tại Điện Máy Gia Thành! Vui lòng giữ hóa đơn để được hỗ trợ bảo hành.", pb.y);
        }

        return pb.finish("Hóa đơn " + safe(data.maHD()));
    }

    // =========================================================================
    // 2. RENDER REPORT BÁO CÁO THỐNG KÊ (A4 NHIỀU TRANG + KPI + BIỂU ĐỒ)
    // =========================================================================

    public static List<BufferedImage> renderStats(StatsData data) {
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        PageBuilder pb = new PageBuilder();
        pb.newPage();

        drawCompanyHeader(pb.g, "BÁO CÁO THỐNG KÊ KINH DOANH", safe(data.tieuDe()));
        pb.y = 265;

        // Khối thông tin điều kiện lọc
        pb.g.setColor(COLOR_LIGHT_BG);
        pb.g.fillRoundRect(MARGIN_X, pb.y, CONTENT_W, 118, 14, 14);
        pb.g.setColor(COLOR_BORDER);
        pb.g.setStroke(new BasicStroke(1.2f));
        pb.g.drawRoundRect(MARGIN_X, pb.y, CONTENT_W, 118, 14, 14);

        pb.g.setFont(new Font(FONT_FAMILY, Font.PLAIN, 18));
        drawMetaPair(pb.g, MARGIN_X + 22, pb.y + 36, "Người lập báo cáo:", safe(data.nguoiLap()), true);
        drawMetaPair(pb.g, MARGIN_X + CONTENT_W / 2 + 20, pb.y + 36, "Ngày xuất:", safe(data.ngayXuat()), false);

        pb.g.setFont(new Font(FONT_FAMILY, Font.BOLD, 18));
        pb.g.setColor(COLOR_GRAY);
        pb.g.drawString("Điều kiện lọc:", MARGIN_X + 22, pb.y + 74);
        pb.g.setFont(new Font(FONT_FAMILY, Font.PLAIN, 18));
        pb.g.setColor(COLOR_DARK);
        List<String> filterLines = wrapText(pb.g.getFontMetrics(), safe(data.dieuKienLoc()), CONTENT_W - 170);
        for (int i = 0; i < Math.min(2, filterLines.size()); i++) {
            pb.g.drawString(filterLines.get(i), MARGIN_X + 150, pb.y + 74 + i * 24);
        }
        pb.y += 140;

        // Tính tổng KPI
        long tongHD = 0;
        long tongSP = 0;
        BigDecimal tongTienHang = BigDecimal.ZERO;
        BigDecimal tongGiamGia = BigDecimal.ZERO;
        BigDecimal tongDoanhThu = BigDecimal.ZERO;
        for (StatsRow r : data.rows()) {
            tongHD += r.soHD();
            tongSP += r.soSP();
            tongTienHang = tongTienHang.add(r.tienHang());
            tongGiamGia = tongGiamGia.add(r.giamGia());
            tongDoanhThu = tongDoanhThu.add(r.doanhThu());
        }

        // 4 thẻ KPI
        int cardGap = 16;
        int cardW = (CONTENT_W - cardGap * 3) / 4;
        int cardH = 96;
        drawKpiCard(pb.g, MARGIN_X, pb.y, cardW, cardH, "TỔNG NHÓM / HÓA ĐƠN",
                data.rows().size() + " nhóm (" + tongHD + " HĐ)", COLOR_DARK);
        drawKpiCard(pb.g, MARGIN_X + (cardW + cardGap), pb.y, cardW, cardH, "TỔNG SẢN PHẨM BÁN",
                nf.format(tongSP) + " SP", COLOR_DARK);
        drawKpiCard(pb.g, MARGIN_X + (cardW + cardGap) * 2, pb.y, cardW, cardH, "TỔNG GIẢM GIÁ",
                nf.format(tongGiamGia) + " đ", COLOR_GREEN);
        drawKpiCard(pb.g, MARGIN_X + (cardW + cardGap) * 3, pb.y, cardW, cardH, "TỔNG DOANH THU",
                nf.format(tongDoanhThu) + " đ", COLOR_BLUE);
        pb.y += cardH + 26;

        // Bảng số liệu thống kê
        int[] colW = {58, 352, 85, 85, 175, 165, 180}; // sum = 1100
        String[] headers = {"STT", "Nhóm thống kê", "Số HĐ", "Số SP", "Tiền hàng (đ)", "Giảm giá (đ)", "Doanh thu (đ)"};
        int[] aligns = {0, -1, 0, 0, 1, 1, 1};

        drawTableHeader(pb.g, pb.y, colW, headers, aligns);
        pb.y += 46;

        Font rowFont = new Font(FONT_FAMILY, Font.PLAIN, 18);
        if (data.rows().isEmpty()) {
            pb.g.setColor(COLOR_GRAY);
            pb.g.setFont(new Font(FONT_FAMILY, Font.ITALIC, 19));
            drawCenteredString(pb.g, "Không có dữ liệu phù hợp với điều kiện lọc.", pb.y + 40);
            pb.y += 75;
        } else {
            int stt = 1;
            for (StatsRow r : data.rows()) {
                pb.g.setFont(rowFont);
                List<String> wrappedLabel = wrapText(pb.g.getFontMetrics(), safe(r.nhom()), colW[1] - 20);
                int rowH = Math.max(42, wrappedLabel.size() * 25 + 16);

                if (pb.y + rowH > MAX_BODY_Y) {
                    pb.newPage();
                    pb.y = 95;
                    drawTableHeader(pb.g, pb.y, colW, headers, aligns);
                    pb.y += 46;
                }

                if ((stt - 1) % 2 == 1) {
                    pb.g.setColor(COLOR_ROW_ALT);
                    pb.g.fillRect(MARGIN_X, pb.y, CONTENT_W, rowH);
                }

                String[] cells = {
                        String.valueOf(stt),
                        safe(r.nhom()),
                        String.valueOf(r.soHD()),
                        String.valueOf(r.soSP()),
                        nf.format(r.tienHang()),
                        nf.format(r.giamGia()),
                        nf.format(r.doanhThu())
                };
                drawTableRow(pb.g, pb.y, rowH, colW, cells, aligns, rowFont, COLOR_DARK, wrappedLabel, 1);
                pb.y += rowH;
                stt++;
            }

            // Dòng TỔNG CỘNG cuối bảng
            int totalRowH = 48;
            if (pb.y + totalRowH > MAX_BODY_Y) {
                pb.newPage();
                pb.y = 95;
            }
            pb.g.setColor(COLOR_SOFT_BLUE);
            pb.g.fillRect(MARGIN_X, pb.y, CONTENT_W, totalRowH);
            String[] totalCells = {
                    "",
                    "TỔNG CỘNG",
                    String.valueOf(tongHD),
                    String.valueOf(tongSP),
                    nf.format(tongTienHang),
                    nf.format(tongGiamGia),
                    nf.format(tongDoanhThu)
            };
            drawTableRow(pb.g, pb.y, totalRowH, colW, totalCells, aligns,
                    new Font(FONT_FAMILY, Font.BOLD, 19), COLOR_NAVY, List.of("TỔNG CỘNG"), 1);
            pb.y += totalRowH;
        }

        // Biểu đồ cột doanh thu (Top 10 nhóm)
        if (!data.rows().isEmpty()) {
            int chartH = 330;
            if (pb.y + chartH + 220 > MAX_BODY_Y) {
                pb.newPage();
                pb.y = 100;
            } else {
                pb.y += 30;
            }
            drawStatsBarChart(pb.g, MARGIN_X, pb.y, CONTENT_W, chartH, data.rows());
            pb.y += chartH + 34;
        } else {
            pb.y += 40;
        }

        // Chữ ký báo cáo
        if (pb.y + 160 > MAX_BODY_Y) {
            pb.newPage();
            pb.y = 100;
        }
        drawSignatureBlock(pb.g, pb.y, "NGƯỜI LẬP BÁO CÁO", safe(data.nguoiLap()),
                "QUẢN LÝ PHÊ DUYỆT", "(Ký, ghi rõ họ tên)");

        return pb.finish(safe(data.tieuDe()));
    }

    // =========================================================================
    // 2B. RENDER REPORT BIÊN BẢN KẾT CA LÀM VIỆC (A4)
    // =========================================================================

    public static List<BufferedImage> renderShiftClose(ShiftCloseData data) {
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        PageBuilder pb = new PageBuilder();
        pb.newPage();

        drawCompanyHeader(pb.g, "BIÊN BẢN KẾT CA LÀM VIỆC", "Mã ca: " + safe(data.maCa()));
        pb.y = 265;

        // Khối thông tin ca
        pb.g.setColor(COLOR_LIGHT_BG);
        pb.g.fillRoundRect(MARGIN_X, pb.y, CONTENT_W, 120, 14, 14);
        pb.g.setColor(COLOR_BORDER);
        pb.g.setStroke(new BasicStroke(1.2f));
        pb.g.drawRoundRect(MARGIN_X, pb.y, CONTENT_W, 120, 14, 14);

        int col1X = MARGIN_X + 24;
        int col2X = MARGIN_X + CONTENT_W / 2 + 20;
        drawMetaPair(pb.g, col1X, pb.y + 42, "Mã ca làm việc:", safe(data.maCa()), true);
        drawMetaPair(pb.g, col2X, pb.y + 42, "Nhân viên kết ca:", safe(data.nhanVienKetCa()), true);
        drawMetaPair(pb.g, col1X, pb.y + 84, "Thời gian mở ca:", safe(data.thoiGianMo()), false);
        drawMetaPair(pb.g, col2X, pb.y + 84, "Thời gian đóng ca:", safe(data.thoiGianDong()), false);
        pb.y += 148;

        // 4 thẻ KPI doanh thu ca
        int cardGap = 16;
        int cardW = (CONTENT_W - cardGap * 3) / 4;
        int cardH = 96;
        drawKpiCard(pb.g, MARGIN_X, pb.y, cardW, cardH, "SỐ HÓA ĐƠN",
                data.soHoaDon() + " hóa đơn", COLOR_DARK);
        drawKpiCard(pb.g, MARGIN_X + (cardW + cardGap), pb.y, cardW, cardH, "THU TIỀN MẶT",
                nf.format(data.dtTienMat()) + " đ", COLOR_GREEN);
        drawKpiCard(pb.g, MARGIN_X + (cardW + cardGap) * 2, pb.y, cardW, cardH, "CHUYỂN KHOẢN",
                nf.format(data.dtChuyenKhoan()) + " đ", COLOR_BLUE);
        drawKpiCard(pb.g, MARGIN_X + (cardW + cardGap) * 3, pb.y, cardW, cardH, "TRẢ GÓP",
                nf.format(data.dtTraGop()) + " đ", COLOR_NAVY);
        pb.y += cardH + 28;

        // Bảng đối soát doanh thu & két tiền
        int[] colW = {70, 680, 350}; // sum = 1100
        String[] headers = {"STT", "Hạng mục đối soát", "Số tiền (VNĐ)"};
        int[] aligns = {0, -1, 1};
        drawTableHeader(pb.g, pb.y, colW, headers, aligns);
        pb.y += 46;

        String[][] rows = {
                {"1", "Tổng doanh thu toàn ca (" + data.soHoaDon() + " hóa đơn)", nf.format(data.tongDoanhThu()) + " đ"},
                {"2", "   • Doanh thu thanh toán Tiền mặt", nf.format(data.dtTienMat()) + " đ"},
                {"3", "   • Doanh thu thanh toán Chuyển khoản", nf.format(data.dtChuyenKhoan()) + " đ"},
                {"4", "   • Doanh thu thanh toán Trả góp", nf.format(data.dtTraGop()) + " đ"},
                {"5", "Tiền quỹ đầu ca (tiền mặt có sẵn trong két khi mở ca)", nf.format(data.tienQuyDauCa()) + " đ"},
                {"6", "Tiền mặt lý thuyết trong két (Quỹ đầu ca + Thu tiền mặt)", nf.format(data.tienMatLyThuyet()) + " đ"},
                {"7", "Tiền mặt thực tế kiểm đếm cuối ca", nf.format(data.tienMatThucTe()) + " đ"}
        };

        Font rowFont = new Font(FONT_FAMILY, Font.PLAIN, 19);
        Font boldFont = new Font(FONT_FAMILY, Font.BOLD, 19);
        for (int i = 0; i < rows.length; i++) {
            int rowH = 48;
            boolean highlight = (i == 0 || i == 5 || i == 6);
            if (highlight) {
                pb.g.setColor(COLOR_SOFT_BLUE);
                pb.g.fillRect(MARGIN_X, pb.y, CONTENT_W, rowH);
            } else if (i % 2 == 1) {
                pb.g.setColor(COLOR_ROW_ALT);
                pb.g.fillRect(MARGIN_X, pb.y, CONTENT_W, rowH);
            }
            drawTableRow(pb.g, pb.y, rowH, colW, rows[i], aligns,
                    highlight ? boldFont : rowFont, highlight ? COLOR_NAVY : COLOR_DARK, null, -1);
            pb.y += rowH;
        }

        // Hộp kết luận chênh lệch két tiền
        pb.y += 28;
        int cmp = data.tienChenhLech().compareTo(BigDecimal.ZERO);
        Color diffBg = cmp == 0 ? new Color(236, 253, 245) : (cmp > 0 ? COLOR_SOFT_BLUE : new Color(254, 242, 242));
        Color diffFg = cmp == 0 ? COLOR_GREEN : (cmp > 0 ? COLOR_BLUE : new Color(220, 38, 38));
        String diffLabel = cmp == 0
                ? "KHỚP KÉT TIỀN MẶT (CHÊNH LỆCH: 0 đ)"
                : (cmp > 0 ? "THỪA KÉT TIỀN MẶT: +" + nf.format(data.tienChenhLech()) + " đ"
                           : "THIẾU KÉT TIỀN MẶT: " + nf.format(data.tienChenhLech()) + " đ");

        pb.g.setColor(diffBg);
        pb.g.fillRoundRect(MARGIN_X, pb.y, CONTENT_W, 66, 14, 14);
        pb.g.setColor(diffFg);
        pb.g.setStroke(new BasicStroke(1.6f));
        pb.g.drawRoundRect(MARGIN_X, pb.y, CONTENT_W, 66, 14, 14);
        pb.g.setFont(new Font(FONT_FAMILY, Font.BOLD, 24));
        drawCenteredString(pb.g, diffLabel, pb.y + 42);
        pb.y += 116;

        drawSignatureBlock(pb.g, pb.y, "NHÂN VIÊN BÀN GIAO CA", safe(data.nhanVienKetCa()),
                "QUẢN LÝ XÁC NHẬN", "(Ký, ghi rõ họ tên)");

        return pb.finish("Biên bản kết ca " + safe(data.maCa()));
    }

    // =========================================================================
    // 3. XUẤT PDF TỪ DANH SÁCH TRANG REPORT ĐÃ RENDER
    // =========================================================================

    public static void exportPdf(Path file, List<BufferedImage> pages) throws IOException {
        if (pages == null || pages.isEmpty()) {
            throw new IllegalArgumentException("Không có trang nào để xuất PDF.");
        }
        int count = pages.size();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        writeAscii(out, "%PDF-1.4\n");
        offsets.add(0);
        writePdfObject(out, offsets, 1, "<< /Type /Catalog /Pages 2 0 R >>");

        StringBuilder kids = new StringBuilder();
        for (int p = 0; p < count; p++) {
            kids.append(3 + p * 3).append(" 0 R ");
        }
        writePdfObject(out, offsets, 2, "<< /Type /Pages /Count " + count + " /Kids [" + kids + "] >>");

        for (int p = 0; p < count; p++) {
            byte[] jpegBytes = encodeHighQualityJpeg(pages.get(p));
            int id = 3 + p * 3;
            writePdfObject(out, offsets, id,
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /XObject << /Im0 "
                            + (id + 2) + " 0 R >> >> /Contents " + (id + 1) + " 0 R >>");
            String draw = "q 595 0 0 842 0 0 cm /Im0 Do Q";
            writePdfObject(out, offsets, id + 1,
                    "<< /Length " + draw.length() + " >>\nstream\n" + draw + "\nendstream");

            offsets.add(out.size());
            writeAscii(out, (id + 2) + " 0 obj\n<< /Type /XObject /Subtype /Image /Width "
                    + PAGE_W + " /Height " + PAGE_H
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length "
                    + jpegBytes.length + " >>\nstream\n");
            out.write(jpegBytes);
            writeAscii(out, "\nendstream\nendobj\n");
        }

        int xref = out.size();
        writeAscii(out, "xref\n0 " + offsets.size() + "\n0000000000 65535 f \n");
        for (int i = 1; i < offsets.size(); i++) {
            writeAscii(out, String.format("%010d 00000 n \n", offsets.get(i)));
        }
        writeAscii(out, "trailer\n<< /Size " + offsets.size() + " /Root 1 0 R >>\nstartxref\n" + xref + "\n%%EOF");
        Files.write(file, out.toByteArray());
    }

    // =========================================================================
    // 4. IN TRỰC TIẾP QUA MÁY IN (JAVA PRINT API)
    // =========================================================================

    public static void print(Component parent, List<BufferedImage> pages, String jobName) {
        if (pages == null || pages.isEmpty()) return;
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(jobName != null ? jobName : "Report - Dien May Gia Thanh");

        PageFormat pf = job.defaultPage();
        Paper paper = pf.getPaper();
        // A4 in points (595 x 842), lề mỏng 12pt
        paper.setSize(595.28, 841.89);
        paper.setImageableArea(12, 12, 595.28 - 24, 841.89 - 24);
        pf.setPaper(paper);
        pf.setOrientation(PageFormat.PORTRAIT);

        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex < 0 || pageIndex >= pages.size()) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g2 = (Graphics2D) graphics;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            BufferedImage pageImg = pages.get(pageIndex);
            double iw = pageFormat.getImageableWidth();
            double ih = pageFormat.getImageableHeight();
            double scale = Math.min(iw / pageImg.getWidth(), ih / pageImg.getHeight());
            int drawW = (int) Math.round(pageImg.getWidth() * scale);
            int drawH = (int) Math.round(pageImg.getHeight() * scale);
            int dx = (int) Math.round(pageFormat.getImageableX() + (iw - drawW) / 2.0);
            int dy = (int) Math.round(pageFormat.getImageableY() + (ih - drawH) / 2.0);

            g2.drawImage(pageImg, dx, dy, drawW, drawH, null);
            return Printable.PAGE_EXISTS;
        }, pf);

        if (job.printDialog()) {
            try {
                job.print();
                JOptionPane.showMessageDialog(parent, "Đã gửi lệnh in thành công!", "In thành công",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(parent, "Lỗi khi in: " + ex.getMessage(), "Lỗi in ấn",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // =========================================================================
    // 5. HỘP THOẠI XEM TRƯỚC REPORT (REPORT VIEWER)
    // =========================================================================

    public static void showPreview(Component parent, String dialogTitle, String defaultFileName,
            List<BufferedImage> pages, Runnable onClose) {
        if (pages == null || pages.isEmpty()) return;

        Window owner = parent != null ? SwingUtilities.getWindowAncestor(parent) : null;
        JDialog dialog = new JDialog(owner, dialogTitle, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(760, 760);
        dialog.setMinimumSize(new Dimension(640, 560));
        dialog.setLayout(new BorderLayout());

        final int[] currentPage = {0};

        // Toolbar trên cùng
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(Color.WHITE);
        toolbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDER),
                new EmptyBorder(10, 16, 10, 16)
        ));

        JPanel pnlNav = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlNav.setOpaque(false);
        JButton btnPrev = createToolbarBtn("◀ Trước", Color.WHITE, COLOR_DARK, COLOR_BORDER);
        JButton btnNext = createToolbarBtn("Sau ▶", Color.WHITE, COLOR_DARK, COLOR_BORDER);
        JLabel lblPage = new JLabel("Trang 1 / " + pages.size());
        lblPage.setFont(new Font(FONT_FAMILY, Font.BOLD, 13));
        lblPage.setForeground(COLOR_DARK);
        pnlNav.add(btnPrev);
        pnlNav.add(lblPage);
        pnlNav.add(btnNext);

        JPanel pnlActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlActions.setOpaque(false);
        JButton btnPrint = createToolbarBtn("🖨 In ngay", COLOR_BLUE, Color.WHITE, COLOR_BLUE);
        JButton btnPdf = createToolbarBtn("📄 Xuất PDF", new Color(22, 163, 74), Color.WHITE, new Color(22, 163, 74));
        JButton btnClose = createToolbarBtn("Đóng", Color.WHITE, COLOR_DARK, COLOR_BORDER);
        pnlActions.add(btnPrint);
        pnlActions.add(btnPdf);
        pnlActions.add(btnClose);

        toolbar.add(pnlNav, BorderLayout.WEST);
        toolbar.add(pnlActions, BorderLayout.EAST);
        dialog.add(toolbar, BorderLayout.NORTH);

        // Vùng hiển thị trang A4 có đổ bóng
        JPanel pageCanvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

                BufferedImage img = pages.get(currentPage[0]);
                int viewW = Math.min(640, getWidth() - 48);
                int viewH = (int) Math.round(viewW * (double) PAGE_H / PAGE_W);
                int x = Math.max(24, (getWidth() - viewW) / 2);
                int y = 20;

                // Bóng trang giấy
                g2.setColor(new Color(0, 0, 0, 28));
                g2.fillRect(x + 5, y + 6, viewW, viewH);

                g2.drawImage(img, x, y, viewW, viewH, null);
                g2.setColor(COLOR_BORDER);
                g2.drawRect(x, y, viewW, viewH);
                g2.dispose();
            }

            @Override
            public Dimension getPreferredSize() {
                int w = 688;
                int h = (int) Math.round(640 * (double) PAGE_H / PAGE_W) + 44;
                return new Dimension(w, h);
            }
        };
        pageCanvas.setBackground(new Color(226, 232, 240));

        JScrollPane scroll = new JScrollPane(pageCanvas);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        dialog.add(scroll, BorderLayout.CENTER);

        Runnable updateNav = () -> {
            lblPage.setText("Trang " + (currentPage[0] + 1) + " / " + pages.size());
            btnPrev.setEnabled(currentPage[0] > 0);
            btnNext.setEnabled(currentPage[0] < pages.size() - 1);
            pageCanvas.repaint();
            scroll.getVerticalScrollBar().setValue(0);
        };
        updateNav.run();

        btnPrev.addActionListener(e -> {
            if (currentPage[0] > 0) {
                currentPage[0]--;
                updateNav.run();
            }
        });
        btnNext.addActionListener(e -> {
            if (currentPage[0] < pages.size() - 1) {
                currentPage[0]++;
                updateNav.run();
            }
        });
        btnPrint.addActionListener(e -> print(dialog, pages, dialogTitle));
        btnPdf.addActionListener(e -> chooseAndExportPdf(dialog, defaultFileName, pages));
        btnClose.addActionListener(e -> dialog.dispose());

        if (onClose != null) {
            dialog.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    onClose.run();
                }
            });
        }
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    public static void chooseAndExportPdf(Component parent, String defaultFileName, List<BufferedImage> pages) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Lưu báo cáo dạng PDF");
        chooser.setFileFilter(new FileNameExtensionFilter("PDF Document (*.pdf)", "pdf"));
        String baseName = (defaultFileName == null || defaultFileName.isBlank()) ? "Report" : defaultFileName;
        if (!baseName.toLowerCase(Locale.ROOT).endsWith(".pdf")) baseName += ".pdf";
        chooser.setSelectedFile(new File(baseName));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;

        String pathStr = chooser.getSelectedFile().getAbsolutePath();
        if (!pathStr.toLowerCase(Locale.ROOT).endsWith(".pdf")) pathStr += ".pdf";

        try {
            exportPdf(Path.of(pathStr), pages);
            JOptionPane.showMessageDialog(parent, "Đã xuất file PDF thành công:\n" + pathStr,
                    "Thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, "Lỗi xuất PDF: " + ex.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================================================================
    // CÁC HÀM VẼ HỖ TRỢ (PRIVATE)
    // =========================================================================

    private static final class PageBuilder {
        final List<BufferedImage> pages = new ArrayList<>();
        Graphics2D g;
        int y;

        void newPage() {
            if (g != null) g.dispose();
            BufferedImage img = new BufferedImage(PAGE_W, PAGE_H, BufferedImage.TYPE_INT_RGB);
            g = img.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, PAGE_W, PAGE_H);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            pages.add(img);
            y = 70;
        }

        List<BufferedImage> finish(String footerLeft) {
            if (g != null) g.dispose();
            int total = pages.size();
            for (int i = 0; i < total; i++) {
                Graphics2D fg = pages.get(i).createGraphics();
                fg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                fg.setColor(COLOR_BORDER);
                fg.setStroke(new BasicStroke(1f));
                fg.drawLine(MARGIN_X, FOOTER_Y - 24, MARGIN_X + CONTENT_W, FOOTER_Y - 24);
                fg.setFont(new Font(FONT_FAMILY, Font.PLAIN, 16));
                fg.setColor(COLOR_GRAY);
                fg.drawString("Điện Máy Gia Thành  •  " + footerLeft, MARGIN_X, FOOTER_Y);
                String pageTxt = "Trang " + (i + 1) + " / " + total;
                int pw = fg.getFontMetrics().stringWidth(pageTxt);
                fg.drawString(pageTxt, MARGIN_X + CONTENT_W - pw, FOOTER_Y);
                fg.dispose();
            }
            return pages;
        }
    }

    private static void drawCompanyHeader(Graphics2D g, String docTitle, String subtitle) {
        // Thanh xanh nhấn trên cùng
        g.setColor(COLOR_BLUE);
        g.fillRect(MARGIN_X, 46, CONTENT_W, 8);

        g.setColor(COLOR_NAVY);
        g.setFont(new Font(FONT_FAMILY, Font.BOLD, 28));
        g.drawString("TRUNG TÂM MUA SẮM ĐIỆN MÁY GIA THÀNH", MARGIN_X, 94);

        g.setColor(COLOR_GRAY);
        g.setFont(new Font(FONT_FAMILY, Font.PLAIN, 17));
        g.drawString("Hệ thống bán lẻ điện tử - điện máy chính hãng  |  Hotline: 1900 1234  |  www.dienmaygiathanh.vn", MARGIN_X, 122);

        g.setColor(COLOR_BORDER);
        g.setStroke(new BasicStroke(1.2f));
        g.drawLine(MARGIN_X, 142, MARGIN_X + CONTENT_W, 142);

        g.setColor(COLOR_BLUE);
        g.setFont(new Font(FONT_FAMILY, Font.BOLD, 34));
        drawCenteredString(g, docTitle, 198);

        if (subtitle != null && !subtitle.isBlank()) {
            g.setColor(COLOR_DARK);
            g.setFont(new Font(FONT_FAMILY, Font.BOLD, 20));
            drawCenteredString(g, subtitle, 234);
        }
    }

    private static void drawMetaPair(Graphics2D g, int x, int y, String key, String value, boolean boldValue) {
        g.setFont(new Font(FONT_FAMILY, Font.PLAIN, 18));
        g.setColor(COLOR_GRAY);
        g.drawString(key, x, y);
        int kw = g.getFontMetrics().stringWidth(key) + 10;
        g.setFont(new Font(FONT_FAMILY, boldValue ? Font.BOLD : Font.PLAIN, 18));
        g.setColor(COLOR_DARK);
        g.drawString(value, x + kw, y);
    }

    private static void drawKpiCard(Graphics2D g, int x, int y, int w, int h, String label, String value, Color valColor) {
        g.setColor(COLOR_LIGHT_BG);
        g.fillRoundRect(x, y, w, h, 14, 14);
        g.setColor(COLOR_BORDER);
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(x, y, w, h, 14, 14);

        g.setColor(COLOR_GRAY);
        g.setFont(new Font(FONT_FAMILY, Font.BOLD, 14));
        g.drawString(label, x + 16, y + 30);

        g.setColor(valColor);
        g.setFont(new Font(FONT_FAMILY, Font.BOLD, 22));
        FontMetrics fm = g.getFontMetrics();
        String v = value;
        if (fm.stringWidth(v) > w - 28) {
            g.setFont(new Font(FONT_FAMILY, Font.BOLD, 18));
        }
        g.drawString(v, x + 16, y + 68);
    }

    private static void drawTableHeader(Graphics2D g, int y, int[] colW, String[] headers, int[] aligns) {
        int h = 46;
        g.setColor(COLOR_NAVY);
        g.fillRect(MARGIN_X, y, CONTENT_W, h);

        g.setColor(Color.WHITE);
        g.setFont(new Font(FONT_FAMILY, Font.BOLD, 18));
        FontMetrics fm = g.getFontMetrics();
        int x = MARGIN_X;
        for (int i = 0; i < headers.length; i++) {
            drawCellText(g, fm, headers[i], x, y, colW[i], h, aligns[i]);
            x += colW[i];
        }
    }

    private static void drawTableRow(Graphics2D g, int y, int h, int[] colW, String[] cells, int[] aligns,
            Font font, Color textColor, List<String> wrappedLines, int wrapCol) {
        g.setColor(COLOR_BORDER);
        g.setStroke(new BasicStroke(0.9f));
        g.drawRect(MARGIN_X, y, CONTENT_W, h);

        g.setFont(font);
        g.setColor(textColor);
        FontMetrics fm = g.getFontMetrics();
        int x = MARGIN_X;
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                g.setColor(COLOR_BORDER);
                g.drawLine(x, y, x, y + h);
            }
            g.setColor(textColor);
            if (i == wrapCol && wrappedLines != null && wrappedLines.size() > 1) {
                int startY = y + 26;
                for (String line : wrappedLines) {
                    g.drawString(line, x + 10, startY);
                    startY += 25;
                }
            } else {
                drawCellText(g, fm, cells[i], x, y, colW[i], h, aligns[i]);
            }
            x += colW[i];
        }
    }

    private static void drawCellText(Graphics2D g, FontMetrics fm, String text, int x, int y, int w, int h, int align) {
        int textY = y + (h - fm.getHeight()) / 2 + fm.getAscent();
        int tw = fm.stringWidth(text);
        int textX;
        if (align == 0) {
            textX = x + (w - tw) / 2;
        } else if (align > 0) {
            textX = x + w - tw - 10;
        } else {
            textX = x + 10;
        }
        g.drawString(text, textX, textY);
    }

    private static int drawSummaryLine(Graphics2D g, int x, int w, int y, String key, String val, boolean bold, Color valColor) {
        g.setFont(new Font(FONT_FAMILY, bold ? Font.BOLD : Font.PLAIN, 19));
        g.setColor(COLOR_GRAY);
        g.drawString(key, x, y + 22);
        g.setFont(new Font(FONT_FAMILY, bold ? Font.BOLD : Font.BOLD, 19));
        g.setColor(valColor);
        int vw = g.getFontMetrics().stringWidth(val);
        g.drawString(val, x + w - vw - 6, y + 22);
        return y + 34;
    }

    private static int drawFullSummaryLine(Graphics2D g, int x, int w, int y, String key, String val, Color valColor) {
        g.setFont(new Font(FONT_FAMILY, Font.PLAIN, 20));
        g.setColor(COLOR_GRAY);
        g.drawString(key, x, y + 24);

        g.setFont(new Font(FONT_FAMILY, Font.BOLD, 20));
        g.setColor(valColor);
        int vw = g.getFontMetrics().stringWidth(val);
        g.drawString(val, x + w - vw, y + 24);
        return y + 38;
    }

    private static String resolveCustomerSignatureName(String tenKH) {
        String s = safe(tenKH);
        if (s.isEmpty() || s.equals("---")) return "";
        String lower = s.toLowerCase(Locale.ROOT);
        if (lower.equals("khách hàng vãng lai") || lower.equals("khách vãng lai") || lower.equals("khách lẻ")) {
            return "";
        }
        return s;
    }

    private static void drawInvoiceSignatureBlock(Graphics2D g, int y,
            String leftTitle, String leftName, String rightTitle, String rightName) {
        int leftCenter = MARGIN_X + CONTENT_W / 4;
        int rightCenter = MARGIN_X + (CONTENT_W * 3) / 4;

        g.setColor(COLOR_NAVY);
        g.setFont(new Font(FONT_FAMILY, Font.BOLD, 23));
        drawCenteredAt(g, leftTitle, leftCenter, y);
        drawCenteredAt(g, rightTitle, rightCenter, y);

        g.setColor(COLOR_GRAY);
        g.setFont(new Font(FONT_FAMILY, Font.ITALIC, 18));
        drawCenteredAt(g, "(Ký, ghi rõ họ tên)", leftCenter, y + 30);
        drawCenteredAt(g, "(Ký, ghi rõ họ tên)", rightCenter, y + 30);

        int areaTop = y + 36;
        int lineY = y + 132;
        g.setColor(COLOR_DARK);
        g.setFont(new Font(FONT_FAMILY, Font.BOLD, 22));
        FontMetrics fm = g.getFontMetrics();
        int nameY = areaTop + (lineY - areaTop - fm.getHeight()) / 2 + fm.getAscent();
        if (leftName != null && !leftName.isBlank()) {
            drawCenteredAt(g, leftName, leftCenter, nameY);
        }
        if (rightName != null && !rightName.isBlank()) {
            drawCenteredAt(g, rightName, rightCenter, nameY);
        }

        g.setColor(COLOR_BORDER);
        g.setStroke(new BasicStroke(1.1f));
        g.drawLine(leftCenter - 135, lineY, leftCenter + 135, lineY);
        g.drawLine(rightCenter - 135, lineY, rightCenter + 135, lineY);
    }

    private static void drawSignatureBlock(Graphics2D g, int y, String leftTitle, String leftSub, String rightTitle, String rightSub) {
        int leftCenter = MARGIN_X + CONTENT_W / 4;
        int rightCenter = MARGIN_X + (CONTENT_W * 3) / 4;

        g.setColor(COLOR_DARK);
        g.setFont(new Font(FONT_FAMILY, Font.BOLD, 19));
        drawCenteredAt(g, leftTitle, leftCenter, y);
        drawCenteredAt(g, rightTitle, rightCenter, y);

        g.setColor(COLOR_GRAY);
        g.setFont(new Font(FONT_FAMILY, Font.ITALIC, 16));
        drawCenteredAt(g, leftSub, leftCenter, y + 26);
        drawCenteredAt(g, rightSub, rightCenter, y + 26);

        g.setColor(COLOR_BORDER);
        g.drawLine(leftCenter - 110, y + 118, leftCenter + 110, y + 118);
        g.drawLine(rightCenter - 110, y + 118, rightCenter + 110, y + 118);
    }

    private static void drawStatsBarChart(Graphics2D g, int x, int y, int w, int h, List<StatsRow> rows) {
        g.setColor(Color.WHITE);
        g.fillRoundRect(x, y, w, h, 14, 14);
        g.setColor(COLOR_BORDER);
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(x, y, w, h, 14, 14);

        g.setColor(COLOR_NAVY);
        g.setFont(new Font(FONT_FAMILY, Font.BOLD, 18));
        g.drawString("BIỂU ĐỒ DOANH THU (TỐI ĐA 10 NHÓM ĐẦU)", x + 20, y + 32);

        int padL = 95, padR = 26, padT = 56, padB = 56;
        int cw = w - padL - padR;
        int ch = h - padT - padB;
        int count = Math.min(10, rows.size());
        double max = rows.stream().limit(count).map(StatsRow::doanhThu).mapToDouble(BigDecimal::doubleValue).max().orElse(1);
        if (max <= 0) max = 1;

        g.setFont(new Font(FONT_FAMILY, Font.PLAIN, 14));
        for (int i = 0; i <= 4; i++) {
            int gy = y + padT + ch - (ch * i / 4);
            g.setColor(new Color(226, 232, 240));
            g.setStroke(new BasicStroke(1f));
            g.drawLine(x + padL, gy, x + padL + cw, gy);

            long tick = Math.round(max * i / 4.0);
            String lbl = tick >= 1_000_000L ? (tick / 1_000_000L) + " tr" : String.valueOf(tick);
            g.setColor(COLOR_GRAY);
            int sw = g.getFontMetrics().stringWidth(lbl);
            g.drawString(lbl, x + padL - sw - 10, gy + 5);
        }

        int slotW = cw / count;
        int barW = Math.min(64, Math.max(20, slotW - 22));
        for (int i = 0; i < count; i++) {
            StatsRow r = rows.get(i);
            int barH = (int) Math.round(r.doanhThu().doubleValue() / max * ch);
            int bx = x + padL + i * slotW + (slotW - barW) / 2;
            int by = y + padT + ch - barH;

            g.setColor(COLOR_BLUE);
            g.fillRoundRect(bx, by, barW, Math.max(2, barH), 8, 8);

            String shortLbl = r.nhom().length() > 12 ? r.nhom().substring(0, 11) + "…" : r.nhom();
            g.setColor(COLOR_DARK);
            g.setFont(new Font(FONT_FAMILY, Font.PLAIN, 13));
            int lw = g.getFontMetrics().stringWidth(shortLbl);
            g.drawString(shortLbl, bx + (barW - lw) / 2, y + padT + ch + 24);
        }
    }

    private static List<String> wrapText(FontMetrics fm, String text, int maxW) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            lines.add("");
            return lines;
        }
        String remaining = text.trim();
        while (fm.stringWidth(remaining) > maxW && remaining.length() > 1) {
            int limit = remaining.length();
            while (limit > 1 && fm.stringWidth(remaining.substring(0, limit)) > maxW) limit--;
            int cut = remaining.lastIndexOf(' ', limit);
            if (cut < 1) cut = limit;
            lines.add(remaining.substring(0, cut).trim());
            remaining = remaining.substring(cut).stripLeading();
        }
        lines.add(remaining);
        return lines;
    }

    private static void drawCenteredString(Graphics2D g, String text, int y) {
        int tw = g.getFontMetrics().stringWidth(text);
        g.drawString(text, (PAGE_W - tw) / 2, y);
    }

    private static void drawCenteredAt(Graphics2D g, String text, int centerX, int y) {
        int tw = g.getFontMetrics().stringWidth(text);
        g.drawString(text, centerX - tw / 2, y);
    }

    private static JButton createToolbarBtn(String text, Color bg, Color fg, Color border) {
        JButton b = new JButton(text);
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setFont(new Font(FONT_FAMILY, Font.BOLD, 13));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setRolloverEnabled(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1),
                new EmptyBorder(7, 14, 7, 14)
        ));
        return b;
    }

    private static byte[] encodeHighQualityJpeg(BufferedImage img) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        if (writers.hasNext()) {
            ImageWriter writer = writers.next();
            try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
                writer.setOutput(ios);
                ImageWriteParam param = writer.getDefaultWriteParam();
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(0.94f);
                writer.write(null, new IIOImage(img, null, null), param);
            } finally {
                writer.dispose();
            }
        } else {
            ImageIO.write(img, "jpg", baos);
        }
        return baos.toByteArray();
    }

    private static void writePdfObject(ByteArrayOutputStream out, List<Integer> offsets, int id, String body) throws IOException {
        offsets.add(out.size());
        writeAscii(out, id + " 0 obj\n" + body + "\nendobj\n");
    }

    private static void writeAscii(ByteArrayOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.US_ASCII));
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
