package dao;

import connect.ConnectDB;
import connect.PhienDangNhap;
import entity.CaLamViec;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class CaLamViec_DAO {

    public record ThongKeCa(
            int soHoaDon,
            BigDecimal tongDoanhThu,
            BigDecimal doanhThuTienMat,
            BigDecimal doanhThuChuyenKhoan,
            BigDecimal doanhThuTraGop) {}

    public CaLamViec layCaDangMo() {
        return layCaDangMo(PhienDangNhap.getMaNV());
    }

    public CaLamViec layCaDangMo(String maNV) {
        if (maNV == null || maNV.isBlank()) return null;
        String sql = "SELECT TOP 1 maCa, maNV, thoiGianMoCa, thoiGianDongCa, tienQuyDauCa, tongDoanhThu, "
                + "tienMatThucTe, tienChenhLech, trangThai "
                + "FROM CaLamViec WHERE maNV = ? AND trangThai = N'Đang mở' ORDER BY thoiGianMoCa DESC";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return docDong(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public String phatSinhMaCaMoi() {
        String prefix = "CA" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String sql = "SELECT MAX(CAST(RIGHT(maCa, 2) AS INT)) FROM CaLamViec WHERE maCa LIKE ? AND LEN(maCa) = 12";
        int next = 1;
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    next = rs.getInt(1) + 1;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return String.format("%s%02d", prefix, next);
    }

    public CaLamViec moCa(BigDecimal tienQuyDauCa) {
        return moCa(PhienDangNhap.getMaNV(), tienQuyDauCa);
    }

    public CaLamViec moCa(String maNV, BigDecimal tienQuyDauCa) {
        if (maNV == null || maNV.isBlank()) {
            throw new IllegalStateException("Không xác định được nhân viên đang đăng nhập.");
        }
        if (tienQuyDauCa == null || tienQuyDauCa.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Tiền quỹ đầu ca phải lớn hơn hoặc bằng 0.");
        }
        if (layCaDangMo(maNV) != null) {
            throw new IllegalStateException("Bạn hiện đã có ca làm việc đang mở. Vui lòng kết ca trước khi mở ca mới.");
        }

        String maCa = phatSinhMaCaMoi();
        String sql = "INSERT INTO CaLamViec (maCa, maNV, thoiGianMoCa, thoiGianDongCa, tienQuyDauCa, tongDoanhThu, "
                + "tienMatThucTe, tienChenhLech, trangThai) "
                + "VALUES (?, ?, GETDATE(), NULL, ?, 0, NULL, NULL, N'Đang mở')";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maCa);
            ps.setString(2, maNV);
            ps.setBigDecimal(3, tienQuyDauCa);
            ps.executeUpdate();
            return layCaDangMo(maNV);
        } catch (SQLException e) {
            throw new IllegalStateException("Không thể mở ca làm việc: " + e.getMessage(), e);
        }
    }

    public ThongKeCa thongKeCa(String maCa) {
        if (maCa == null || maCa.isBlank()) {
            return new ThongKeCa(0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }
        String sql = "SELECT COUNT(*) AS soHD, "
                + "COALESCE(SUM(tongThanhToan), 0) AS tongDT, "
                + "COALESCE(SUM(CASE WHEN phuongThucThanhToan = N'Tiền mặt' THEN tongThanhToan ELSE 0 END), 0) AS dtTienMat, "
                + "COALESCE(SUM(CASE WHEN phuongThucThanhToan = N'Chuyển khoản' THEN tongThanhToan ELSE 0 END), 0) AS dtChuyenKhoan, "
                + "COALESCE(SUM(CASE WHEN phuongThucThanhToan = N'Trả góp' THEN tongThanhToan ELSE 0 END), 0) AS dtTraGop "
                + "FROM HoaDon "
                + "WHERE maCa = ? AND COALESCE(trangThai, N'') NOT IN (N'Hủy', N'Đã hủy')";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maCa);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new ThongKeCa(
                            rs.getInt("soHD"),
                            nz(rs.getBigDecimal("tongDT")),
                            nz(rs.getBigDecimal("dtTienMat")),
                            nz(rs.getBigDecimal("dtChuyenKhoan")),
                            nz(rs.getBigDecimal("dtTraGop"))
                    );
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Không thể thống kê dữ liệu ca " + maCa + ": " + e.getMessage(), e);
        }
        return new ThongKeCa(0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public void ketCa(String maCa, BigDecimal tongDoanhThu, BigDecimal tienMatThucTe, BigDecimal tienChenhLech) {
        if (maCa == null || maCa.isBlank()) {
            throw new IllegalArgumentException("Mã ca không hợp lệ.");
        }
        if (tienMatThucTe == null || tienMatThucTe.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Tiền mặt thực tế trong két không được âm.");
        }
        String sql = "UPDATE CaLamViec "
                + "SET thoiGianDongCa = GETDATE(), tongDoanhThu = ?, tienMatThucTe = ?, "
                + "    tienChenhLech = ?, trangThai = N'Đã đóng' "
                + "WHERE maCa = ? AND trangThai = N'Đang mở'";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, nz(tongDoanhThu));
            ps.setBigDecimal(2, tienMatThucTe);
            ps.setBigDecimal(3, nz(tienChenhLech));
            ps.setString(4, maCa);
            if (ps.executeUpdate() != 1) {
                throw new IllegalStateException("Ca làm việc [" + maCa + "] đã đóng hoặc không tồn tại.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Không thể kết ca làm việc: " + e.getMessage(), e);
        }
    }

    private CaLamViec docDong(ResultSet rs) throws SQLException {
        Timestamp mo = rs.getTimestamp("thoiGianMoCa");
        Timestamp dong = rs.getTimestamp("thoiGianDongCa");
        return new CaLamViec(
                rs.getString("maCa"),
                rs.getString("maNV"),
                mo != null ? mo.toLocalDateTime() : null,
                dong != null ? dong.toLocalDateTime() : null,
                nz(rs.getBigDecimal("tienQuyDauCa")),
                nz(rs.getBigDecimal("tongDoanhThu")),
                rs.getBigDecimal("tienMatThucTe"),
                rs.getBigDecimal("tienChenhLech"),
                rs.getString("trangThai")
        );
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
