package dao;

import connect.ConnectDB;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BaoCao_DAO {

    public record DongBaoCao(
            String maSKU,
            String tenSP,
            String tenDanhMuc,
            int soLuong,
            BigDecimal donGia,
            BigDecimal thanhTien
    ) {}

    public record HoaDonBaoCao(
            String maHD,
            LocalDateTime ngayLap,
            BigDecimal tongTienHang,
            BigDecimal tienGiamGia,
            BigDecimal tongThanhToan,
            String phuongThucThanhToan,
            String trangThai,
            String maNV,
            String tenNV,
            String maKH,
            String tenKH,
            String sdtKH,
            String hangTV,
            String tenKM,
            String maCa,
            String doiTac,
            int kyHan,
            List<DongBaoCao> chiTiet
    ) {}

    public List<HoaDonBaoCao> layDuLieuBaoCao(LocalDate tuNgay, LocalDate denNgay) {
        String sql = "SELECT hd.maHD, hd.ngayLap, hd.tongTienHang, hd.tienGiamGia, hd.tongThanhToan, "
                   + "       hd.phuongThucThanhToan, hd.trangThai, COALESCE(hd.maCa, N'Chưa gắn ca') AS maCa, "
                   + "       hd.maNV, nv.hoTen AS tenNV, "
                   + "       hd.maKH, COALESCE(kh.tenKH, N'Khách lẻ') AS tenKH, "
                   + "       COALESCE(kh.sdt, '') AS sdtKH, COALESCE(kh.hangTV, N'Khách lẻ') AS hangTV, "
                   + "       COALESCE(km.tenKM, N'') AS tenKM, "
                   + "       COALESCE(tg.doiTacTaiChinh, N'') AS doiTac, COALESCE(tg.kyHan, 0) AS kyHan, "
                   + "       ct.maSKU, sp.tenSP, COALESCE(dm.tenDanhMuc, N'Khác') AS tenDanhMuc, "
                   + "       ct.soLuong, ct.donGia, ct.thanhTien "
                   + "FROM HoaDon hd "
                   + "JOIN NhanVien nv ON hd.maNV = nv.maNV "
                   + "LEFT JOIN KhachHang kh ON hd.maKH = kh.maKH "
                   + "LEFT JOIN KhuyenMai km ON hd.maKM = km.maKM "
                   + "LEFT JOIN GiaoDichTraGop tg ON hd.maHD = tg.maHD "
                   + "JOIN ChiTietHoaDon ct ON hd.maHD = ct.maHD "
                   + "JOIN SanPham sp ON ct.maSKU = sp.maSKU "
                   + "LEFT JOIN DanhMuc dm ON sp.maDanhMuc = dm.maDanhMuc "
                   + "WHERE hd.trangThai IN (N'Đã thanh toán', N'Trả góp') "
                   + "  AND CAST(hd.ngayLap AS DATE) BETWEEN ? AND ? "
                   + "ORDER BY hd.ngayLap DESC, hd.maHD DESC";

        Map<String, HoaDonBaoCao> map = new LinkedHashMap<>();

        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(tuNgay));
            ps.setDate(2, Date.valueOf(denNgay));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String maHD = rs.getString("maHD");
                    HoaDonBaoCao hd = map.get(maHD);
                    if (hd == null) {
                        Timestamp ts = rs.getTimestamp("ngayLap");
                        LocalDateTime ngay = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
                        hd = new HoaDonBaoCao(
                                maHD,
                                ngay,
                                nz(rs.getBigDecimal("tongTienHang")),
                                nz(rs.getBigDecimal("tienGiamGia")),
                                nz(rs.getBigDecimal("tongThanhToan")),
                                ns(rs.getString("phuongThucThanhToan")),
                                ns(rs.getString("trangThai")),
                                ns(rs.getString("maNV")),
                                ns(rs.getString("tenNV")),
                                rs.getString("maKH"),
                                ns(rs.getString("tenKH")),
                                ns(rs.getString("sdtKH")),
                                ns(rs.getString("hangTV")),
                                ns(rs.getString("tenKM")),
                                ns(rs.getString("maCa")),
                                ns(rs.getString("doiTac")),
                                rs.getInt("kyHan"),
                                new ArrayList<>()
                        );
                        map.put(maHD, hd);
                    }
                    hd.chiTiet().add(new DongBaoCao(
                            ns(rs.getString("maSKU")),
                            ns(rs.getString("tenSP")),
                            ns(rs.getString("tenDanhMuc")),
                            rs.getInt("soLuong"),
                            nz(rs.getBigDecimal("donGia")),
                            nz(rs.getBigDecimal("thanhTien"))
                    ));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Không thể tải dữ liệu báo cáo từ SQL Server: " + e.getMessage(), e);
        }
        return new ArrayList<>(map.values());
    }

    public List<String> layDanhSachNhanVien() {
        List<String> ds = new ArrayList<>();
        String sql = "SELECT maNV, hoTen FROM NhanVien ORDER BY maNV";
        try (Connection conn = ConnectDB.openConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                ds.add(rs.getString("maNV") + " - " + rs.getString("hoTen"));
            }
        } catch (SQLException ignored) {}
        return ds;
    }

    public List<String> layDanhSachDanhMuc() {
        List<String> ds = new ArrayList<>();
        String sql = "SELECT tenDanhMuc FROM DanhMuc ORDER BY maDanhMuc";
        try (Connection conn = ConnectDB.openConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                ds.add(rs.getString("tenDanhMuc"));
            }
        } catch (SQLException ignored) {}
        return ds;
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
    private static String ns(String s) { return s == null ? "" : s; }
}
