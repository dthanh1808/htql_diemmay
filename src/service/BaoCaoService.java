package service;

import dao.BaoCao_DAO.DongBaoCao;
import dao.BaoCao_DAO.HoaDonBaoCao;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.WeekFields;
import java.util.*;

public final class BaoCaoService {

    public record Access(String employee, boolean manager) {
        public Access {
            if (!manager && (employee == null || employee.isBlank())) {
                throw new IllegalArgumentException("Thiếu mã nhân viên đăng nhập.");
            }
        }
    }

    public static final String[] TYPES = {
            "Doanh thu theo ngày",
            "Doanh thu theo tuần",
            "Doanh thu theo tháng",
            "Doanh thu theo năm",
            "Doanh số nhân viên",
            "Doanh thu theo ca",
            "Phương thức thanh toán",
            "Sản phẩm bán chạy",
            "Khách hàng thân thiết",
            "Hiệu quả khuyến mãi",
            "Giao dịch trả góp"
    };

    public record Filter(LocalDate from, LocalDate to, String employee, String category, String tier, String method) {
        public Filter {
            if (from != null && to != null && from.isAfter(to)) {
                throw new IllegalArgumentException("Từ ngày phải trước hoặc bằng đến ngày.");
            }
        }

        public boolean matches(HoaDonBaoCao h) {
            LocalDate ngay = h.ngayLap().toLocalDate();
            if (from != null && ngay.isBefore(from)) return false;
            if (to != null && ngay.isAfter(to)) return false;
            String nvText = h.maNV() + " - " + h.tenNV();
            return contains(nvText, employee)
                    && (tier == null || tier.isBlank() || h.hangTV().equalsIgnoreCase(tier.trim()))
                    && (method == null || method.isBlank() || h.phuongThucThanhToan().equalsIgnoreCase(method.trim()));
        }
    }

    public record Row(String label, int invoices, long quantity, BigDecimal gross, BigDecimal discount, BigDecimal revenue) {}

    private static boolean contains(String value, String query) {
        if (query == null || query.isBlank()) return true;
        return (value == null ? "" : value).toLowerCase(Locale.ROOT).contains(query.trim().toLowerCase(Locale.ROOT));
    }

    public static List<Row> summarize(List<HoaDonBaoCao> source, Filter filter, int type) {
        return summarize(source, filter, type, new Access("", true));
    }

    public static List<Row> summarize(List<HoaDonBaoCao> source, Filter filter, int type, Access access) {
        if (!access.manager() && type != 4 && type != 7) {
            throw new IllegalArgumentException("Nhân viên bán hàng chỉ được xem Doanh số nhân viên và Sản phẩm bán chạy.");
        }
        Map<String, Row> groups = new TreeMap<>();
        for (HoaDonBaoCao h : source) {
            if (!access.manager() && type == 4 && !h.maNV().equalsIgnoreCase(access.employee())) continue;
            if (!filter.matches(h)) continue;
            if (type == 10 && !"Trả góp".equalsIgnoreCase(h.phuongThucThanhToan())) continue;

            Map<String, List<DongBaoCao>> items = new LinkedHashMap<>();
            for (DongBaoCao d : h.chiTiet()) {
                if (filter.category() != null && !filter.category().isBlank()
                        && !d.tenDanhMuc().equalsIgnoreCase(filter.category().trim())) {
                    continue;
                }
                String key = switch (type) {
                    case 0 -> h.ngayLap().toLocalDate().toString();
                    case 1 -> {
                        WeekFields w = WeekFields.ISO;
                        yield h.ngayLap().get(w.weekBasedYear()) + "-W"
                                + String.format("%02d", h.ngayLap().get(w.weekOfWeekBasedYear()));
                    }
                    case 2 -> YearMonth.from(h.ngayLap()).toString();
                    case 3 -> String.valueOf(h.ngayLap().getYear());
                    case 4 -> h.maNV() + " - " + h.tenNV();
                    case 5 -> h.maCa();
                    case 6 -> h.phuongThucThanhToan();
                    case 7 -> d.maSKU() + " - " + d.tenSP();
                    case 8 -> h.sdtKH().isBlank() ? "Khách lẻ" : h.sdtKH() + " - " + h.tenKH();
                    case 9 -> h.tenKM().isBlank() ? "Không áp dụng khuyến mãi" : h.tenKM();
                    case 10 -> (h.doiTac().isBlank() ? "Chưa rõ đối tác" : h.doiTac()) + " / " + h.kyHan() + " tháng";
                    default -> throw new IllegalArgumentException("Loại báo cáo không hợp lệ.");
                };
                items.computeIfAbsent(key, k -> new ArrayList<>()).add(d);
            }

            if (items.isEmpty()) continue;

            Map<DongBaoCao, BigDecimal> allocations = allocate(h);
            items.forEach((key, lines) -> {
                BigDecimal gross = BigDecimal.ZERO;
                BigDecimal discount = BigDecimal.ZERO;
                long qty = 0;
                for (DongBaoCao d : lines) {
                    gross = gross.add(d.thanhTien());
                    discount = discount.add(allocations.getOrDefault(d, BigDecimal.ZERO));
                    qty += d.soLuong();
                }
                BigDecimal rev = gross.subtract(discount).max(BigDecimal.ZERO);
                Row old = groups.getOrDefault(key, new Row(key, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
                groups.put(key, new Row(key, old.invoices() + 1, old.quantity() + qty,
                        old.gross().add(gross), old.discount().add(discount), old.revenue().add(rev)));
            });
        }

        List<Row> rows = new ArrayList<>(groups.values());
        if (type >= 4) {
            rows.sort(type == 7
                    ? Comparator.comparingLong(Row::quantity).reversed()
                    : Comparator.comparing(Row::revenue).reversed());
        }
        return rows;
    }

    /** Phân bổ tiền giảm giá hóa đơn theo tỷ lệ thành tiền từng dòng (chống chia cho 0). */
    private static Map<DongBaoCao, BigDecimal> allocate(HoaDonBaoCao h) {
        Map<DongBaoCao, BigDecimal> result = new IdentityHashMap<>();
        List<DongBaoCao> lines = h.chiTiet();
        if (lines == null || lines.isEmpty()) return result;

        BigDecimal totalGross = h.tongTienHang();
        BigDecimal totalDisc = h.tienGiamGia();
        if (totalDisc == null || totalDisc.signum() <= 0 || totalGross == null || totalGross.signum() <= 0) {
            for (DongBaoCao d : lines) result.put(d, BigDecimal.ZERO);
            return result;
        }

        BigDecimal used = BigDecimal.ZERO;
        for (int i = 0; i < lines.size(); i++) {
            DongBaoCao d = lines.get(i);
            BigDecimal part = (i == lines.size() - 1)
                    ? totalDisc.subtract(used).max(BigDecimal.ZERO)
                    : totalDisc.multiply(d.thanhTien()).divide(totalGross, 0, RoundingMode.DOWN);
            result.put(d, part);
            used = used.add(part);
        }
        return result;
    }
}
