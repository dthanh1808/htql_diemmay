package dao;

import connect.ConnectDB;
import java.math.BigDecimal;
import java.sql.*;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class TrangChu_DAO {

    public record TongQuanKPI(
            BigDecimal doanhThu,
            BigDecimal doanhThuThangTruoc,
            int soDonHang,
            int soDonHangThangTruoc,
            int khachHangMoi,
            int khachHangMoiThangTruoc,
            int sanPhamDaBan,
            int sanPhamDaBanThangTruoc
    ) {}

    public record DoanhThuNgay(int ngay, BigDecimal doanhThu) {}

    public TongQuanKPI layTongQuanKPI(int thang, int nam, String maNV) {
        YearMonth hienTai = YearMonth.of(nam, thang);
        YearMonth thangTruoc = hienTai.minusMonths(1);

        BigDecimal dtNay = BigDecimal.ZERO, dtTruoc = BigDecimal.ZERO;
        int donNay = 0, donTruoc = 0;
        int khNay = 0, khTruoc = 0;
        int spNay = 0, spTruoc = 0;

        try (Connection conn = ConnectDB.openConnection()) {
            dtNay   = truyVanDoanhThu(conn, hienTai.getMonthValue(), hienTai.getYear(), maNV);
            dtTruoc = truyVanDoanhThu(conn, thangTruoc.getMonthValue(), thangTruoc.getYear(), maNV);

            donNay   = truyVanSoDonHang(conn, hienTai.getMonthValue(), hienTai.getYear(), maNV);
            donTruoc = truyVanSoDonHang(conn, thangTruoc.getMonthValue(), thangTruoc.getYear(), maNV);

            khNay   = truyVanKhachHangMoi(conn, hienTai.getMonthValue(), hienTai.getYear());
            khTruoc = truyVanKhachHangMoi(conn, thangTruoc.getMonthValue(), thangTruoc.getYear());

            spNay   = truyVanSanPhamDaBan(conn, hienTai.getMonthValue(), hienTai.getYear(), maNV);
            spTruoc = truyVanSanPhamDaBan(conn, thangTruoc.getMonthValue(), thangTruoc.getYear(), maNV);
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return new TongQuanKPI(dtNay, dtTruoc, donNay, donTruoc, khNay, khTruoc, spNay, spTruoc);
    }

    public List<DoanhThuNgay> layDoanhThuTheoNgay(int thang, int nam, String maNV) {
        List<DoanhThuNgay> list = new ArrayList<>();
        boolean locNV = maNV != null && !maNV.isBlank();
        String sql = "SELECT DAY(ngayLap) AS ngay, COALESCE(SUM(tongThanhToan), 0) AS doanhThu "
                   + "FROM HoaDon "
                   + "WHERE YEAR(ngayLap) = ? AND MONTH(ngayLap) = ? "
                   + "  AND trangThai IN (N'Đã thanh toán', N'Trả góp') "
                   + (locNV ? "  AND maNV = ? " : "")
                   + "GROUP BY DAY(ngayLap) "
                   + "ORDER BY DAY(ngayLap)";

        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nam);
            ps.setInt(2, thang);
            if (locNV) ps.setString(3, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal val = rs.getBigDecimal("doanhThu");
                    list.add(new DoanhThuNgay(rs.getInt("ngay"), val != null ? val : BigDecimal.ZERO));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private BigDecimal truyVanDoanhThu(Connection conn, int thang, int nam, String maNV) throws SQLException {
        boolean locNV = maNV != null && !maNV.isBlank();
        String sql = "SELECT COALESCE(SUM(tongThanhToan), 0) FROM HoaDon "
                   + "WHERE YEAR(ngayLap) = ? AND MONTH(ngayLap) = ? "
                   + "AND trangThai IN (N'Đã thanh toán', N'Trả góp')"
                   + (locNV ? " AND maNV = ?" : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nam);
            ps.setInt(2, thang);
            if (locNV) ps.setString(3, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal v = rs.getBigDecimal(1);
                    return v != null ? v : BigDecimal.ZERO;
                }
            }
        }
        return BigDecimal.ZERO;
    }

    private int truyVanSoDonHang(Connection conn, int thang, int nam, String maNV) throws SQLException {
        boolean locNV = maNV != null && !maNV.isBlank();
        String sql = "SELECT COUNT(*) FROM HoaDon "
                   + "WHERE YEAR(ngayLap) = ? AND MONTH(ngayLap) = ? "
                   + "AND trangThai IN (N'Đã thanh toán', N'Trả góp')"
                   + (locNV ? " AND maNV = ?" : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nam);
            ps.setInt(2, thang);
            if (locNV) ps.setString(3, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int truyVanKhachHangMoi(Connection conn, int thang, int nam) throws SQLException {
        String sql = "SELECT COUNT(*) FROM KhachHang WHERE YEAR(ngayTao) = ? AND MONTH(ngayTao) = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nam);
            ps.setInt(2, thang);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private int truyVanSanPhamDaBan(Connection conn, int thang, int nam, String maNV) throws SQLException {
        boolean locNV = maNV != null && !maNV.isBlank();
        String sql = "SELECT COALESCE(SUM(ct.soLuong), 0) "
                   + "FROM ChiTietHoaDon ct JOIN HoaDon hd ON ct.maHD = hd.maHD "
                   + "WHERE YEAR(hd.ngayLap) = ? AND MONTH(hd.ngayLap) = ? "
                   + "AND hd.trangThai IN (N'Đã thanh toán', N'Trả góp')"
                   + (locNV ? " AND hd.maNV = ?" : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nam);
            ps.setInt(2, thang);
            if (locNV) ps.setString(3, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}
