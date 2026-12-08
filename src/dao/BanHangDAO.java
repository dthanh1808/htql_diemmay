package dao;

import connect.ConnectDB;
import connect.PhienDangNhap;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class BanHangDAO {

    public BanHangDAO() {
    }

    /**
     * Sinh mã hóa đơn mới theo chuẩn Word & SQL: HD + yyMMdd + 4 số thứ tự trong ngày
     * Ví dụ: HD2612080001 (đúng 12 ký tự, khớp CK_HD_maHD_format).
     */
    public String phatSinhMaHoaDonMoi() {
        String prefix = "HD" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String sql = "SELECT MAX(CAST(RIGHT(maHD, 4) AS INT)) FROM HoaDon WHERE maHD LIKE ?";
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
        return String.format("%s%04d", prefix, next);
    }

    /**
     * Lấy mã ca làm việc đang mở gần nhất của nhân viên đang đăng nhập (trả về null nếu chưa mở ca).
     */
    public String layMaCaDangMo() {
        return layMaCaDangMo(PhienDangNhap.getMaNV());
    }

    public String layMaCaDangMo(String maNV) {
        if (maNV == null || maNV.isBlank()) return null;
        String sql = "SELECT TOP 1 maCa FROM CaLamViec WHERE maNV = ? AND trangThai = N'Đang mở' ORDER BY thoiGianMoCa DESC";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNV);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("maCa");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Sinh mã giao dịch trả góp tiếp theo trong cùng transaction (TG01, TG02...).
     */
    private String phatSinhMaTraGopMoi(Connection conn) throws SQLException {
        String sql = "SELECT MAX(CAST(SUBSTRING(maTraGop, 3, 10) AS INT)) " +
                     "FROM GiaoDichTraGop WHERE maTraGop LIKE 'TG[0-9]%'";
        int next = 1;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                next = rs.getInt(1) + 1;
            }
        }
        return String.format("TG%02d", next);
    }

    /**
     * Lưu toàn bộ giao dịch bán hàng trong 1 transaction:
     * HoaDon + ChiTietHoaDon + Trừ slTon (tối giản) + Cộng chi tiêu KH + GiaoDichTraGop (nếu Trả góp).
     *
     * @return null nếu thành công; trả về chuỗi thông báo lỗi nếu thất bại (đã rollback).
     */
    public String thanhToanHoaDon(
            String maHD, String maNV, String maKH, String maKM, String maCa,
            BigDecimal tongTienHang, BigDecimal tienGiamGia, BigDecimal tongThanhToan,
            String pttt, boolean yeuCauGiao, String ghiChuGiao,
            Object[][] chiTietList,
            String doiTacTraGop, int kyHanTraGop,
            BigDecimal tienTraTruoc, BigDecimal tienGopMoiThang, BigDecimal soTienConLai) {

        if (chiTietList == null || chiTietList.length == 0) {
            return "Hóa đơn không có sản phẩm nào!";
        }

        String trangThaiHD = "Trả góp".equals(pttt) ? "Trả góp" : "Đã thanh toán";

        Connection conn = null;
        try {
            conn = ConnectDB.openConnection();
            conn.setAutoCommit(false);

            // 1. INSERT HoaDon
            String sqlHD = "INSERT INTO HoaDon (maHD, ngayLap, tongTienHang, tienGiamGia, tongThanhToan, " +
                           "phuongThucThanhToan, yeuCauGiaoHang, ghiChuGiaoHang, trangThai, maNV, maKH, maKM, maCa) " +
                           "VALUES (?, GETDATE(), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement psHD = conn.prepareStatement(sqlHD)) {
                psHD.setString(1, maHD);
                psHD.setBigDecimal(2, tongTienHang);
                psHD.setBigDecimal(3, tienGiamGia);
                psHD.setBigDecimal(4, tongThanhToan);
                psHD.setNString(5, pttt);
                psHD.setBoolean(6, yeuCauGiao);
                psHD.setNString(7, yeuCauGiao ? ghiChuGiao : null);
                psHD.setNString(8, trangThaiHD);
                psHD.setString(9, maNV);

                if (maKH != null && !maKH.isEmpty()) psHD.setString(10, maKH);
                else psHD.setNull(10, Types.VARCHAR);

                if (maKM != null && !maKM.isEmpty()) psHD.setString(11, maKM);
                else psHD.setNull(11, Types.VARCHAR);

                if (maCa != null && !maCa.isEmpty()) psHD.setString(12, maCa);
                else psHD.setNull(12, Types.VARCHAR);

                psHD.executeUpdate();
            }

            // 2. INSERT ChiTietHoaDon & trừ slTon có kiểm tra đủ hàng + còn kinh doanh
            String sqlCTHD = "INSERT INTO ChiTietHoaDon (maHD, maSKU, soLuong, donGia, thanhTien) VALUES (?, ?, ?, ?, ?)";
            String sqlUpdateTon = "UPDATE SanPham SET slTon = slTon - ? WHERE maSKU = ? AND trangThai = 1 AND slTon >= ?";

            try (PreparedStatement psCTHD = conn.prepareStatement(sqlCTHD);
                 PreparedStatement psTon = conn.prepareStatement(sqlUpdateTon)) {
                for (Object[] row : chiTietList) {
                    String maSKU = row[2].toString();
                    int soLuong = Integer.parseInt(row[4].toString());
                    BigDecimal donGia = new BigDecimal(row[3].toString().replaceAll("[^0-9]", ""));
                    BigDecimal thanhTien = new BigDecimal(row[5].toString().replaceAll("[^0-9]", ""));

                    // Kiểm tra & trừ tồn kho trước
                    psTon.setInt(1, soLuong);
                    psTon.setString(2, maSKU);
                    psTon.setInt(3, soLuong);
                    if (psTon.executeUpdate() != 1) {
                        conn.rollback();
                        return "Sản phẩm [" + maSKU + "] không đủ số lượng tồn hoặc đã ngừng kinh doanh!";
                    }

                    // Lưu chi tiết hóa đơn
                    psCTHD.setString(1, maHD);
                    psCTHD.setString(2, maSKU);
                    psCTHD.setInt(3, soLuong);
                    psCTHD.setBigDecimal(4, donGia);
                    psCTHD.setBigDecimal(5, thanhTien);
                    psCTHD.executeUpdate();
                }
            }

            // 3. Nếu Trả góp -> lưu GiaoDichTraGop trong cùng transaction
            if ("Trả góp".equals(pttt)) {
                String maTG = phatSinhMaTraGopMoi(conn);
                String sqlTG = "INSERT INTO GiaoDichTraGop (maTraGop, doiTacTaiChinh, kyHan, " +
                               "tienTraTruoc, tienGopMoiThang, soTienConLai, trangThai, maHD) " +
                               "VALUES (?, ?, ?, ?, ?, ?, N'Đang trả góp', ?)";
                try (PreparedStatement psTG = conn.prepareStatement(sqlTG)) {
                    psTG.setString(1, maTG);
                    psTG.setNString(2, doiTacTraGop);
                    psTG.setInt(3, kyHanTraGop);
                    psTG.setBigDecimal(4, tienTraTruoc);
                    psTG.setBigDecimal(5, tienGopMoiThang);
                    psTG.setBigDecimal(6, soTienConLai);
                    psTG.setString(7, maHD);
                    psTG.executeUpdate();
                }
            }

            // 4. Cộng chi tiêu tích lũy khách hàng (Trigger SQL tự đồng bộ hạng thành viên)
            if (maKH != null && !maKH.isEmpty()) {
                String sqlUpdateKH = "UPDATE KhachHang SET tongChiTieuTichLuy = tongChiTieuTichLuy + ? WHERE maKH = ?";
                try (PreparedStatement psKH = conn.prepareStatement(sqlUpdateKH)) {
                    psKH.setBigDecimal(1, tongThanhToan);
                    psKH.setString(2, maKH);
                    psKH.executeUpdate();
                }
            }

            conn.commit();
            return null; // Thành công

        } catch (SQLException e) {
            e.printStackTrace();
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            return "Lỗi lưu hóa đơn xuống SQL Server: " + e.getMessage();
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
