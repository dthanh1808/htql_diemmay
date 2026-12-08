package dao;

import connect.ConnectDB;
import entity.ChiTietHoaDon; 
import entity.HoaDon;
import entity.SanPham;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ChiTietHoaDon_DAO {

    public ChiTietHoaDon_DAO() {
    }

    private ChiTietHoaDon docDong(ResultSet rs) throws SQLException {
        ChiTietHoaDon cthd = new ChiTietHoaDon();
        
        HoaDon hd = new HoaDon();
        hd.setMaHD(rs.getString("maHD"));
        cthd.setHoaDon(hd);

        SanPham sp = new SanPham();
        sp.setMaSKU(rs.getString("maSKU"));
        sp.setTenSP(rs.getString("tenSP"));
        try {
            sp.setThoiGianBaoHanh(rs.getInt("thoiGianBaoHanh"));
        } catch (SQLException ignored) {
        }
        cthd.setSanPham(sp);

        cthd.setSoLuong(rs.getInt("soLuong"));
        cthd.setDonGia(rs.getBigDecimal("donGia"));
        cthd.setThanhTien(rs.getBigDecimal("thanhTien"));

        return cthd;
    }

    public List<ChiTietHoaDon> getByMaHD(String maHD) {
        List<ChiTietHoaDon> list = new ArrayList<>();
        String sql = "SELECT cthd.*, sp.tenSP, sp.thoiGianBaoHanh FROM ChiTietHoaDon cthd " +
                     "JOIN SanPham sp ON cthd.maSKU = sp.maSKU " +
                     "WHERE cthd.maHD = ?";
        
        // Đã sửa: Lấy connection bên trong try block
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, maHD);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    list.add(docDong(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean themChiTietHoaDon(ChiTietHoaDon cthd) {
        String sql = "INSERT INTO ChiTietHoaDon (maHD, maSKU, soLuong, donGia, thanhTien) VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, cthd.getHoaDon() != null ? cthd.getHoaDon().getMaHD() : null);
            pst.setString(2, cthd.getSanPham() != null ? cthd.getSanPham().getMaSKU() : null);
            pst.setInt(3, cthd.getSoLuong());
            pst.setBigDecimal(4, cthd.getDonGia() != null ? cthd.getDonGia() : BigDecimal.ZERO);
            pst.setBigDecimal(5, cthd.getThanhTien() != null ? cthd.getThanhTien() : BigDecimal.ZERO);
            
            return pst.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean xoaTheoMaHD(String maHD) {
        String sql = "DELETE FROM ChiTietHoaDon WHERE maHD = ?";
        
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, maHD);
            return pst.executeUpdate() >= 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}