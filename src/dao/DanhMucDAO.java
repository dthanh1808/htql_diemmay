package dao;

import connect.ConnectDB;
import entity.DanhMuc;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class DanhMucDAO {

    public DanhMucDAO() {
    }

    public ArrayList<DanhMuc> layTatCa() {
        ArrayList<DanhMuc> list = new ArrayList<>();
        String sql = "SELECT maDanhMuc, tenDanhMuc, moTa FROM DanhMuc ORDER BY maDanhMuc";

        try (Connection conn = ConnectDB.openConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                DanhMuc dm = new DanhMuc();
                dm.setMaDanhMuc(rs.getString("maDanhMuc"));
                dm.setTenDanhMuc(rs.getString("tenDanhMuc"));
                dm.setMoTa(rs.getString("moTa"));
                list.add(dm);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tải danh mục: " + e.getMessage(), e);
        }
        return list;
    }

    public Map<String, Integer> demTheoDanhMuc() {
        Map<String, Integer> counts = new HashMap<>();
        String sql = "SELECT maDanhMuc, COUNT(*) AS soLuong FROM SanPham GROUP BY maDanhMuc";

        try (Connection conn = ConnectDB.openConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                counts.put(rs.getString("maDanhMuc"), rs.getInt("soLuong"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi đếm sản phẩm theo danh mục: " + e.getMessage(), e);
        }
        return counts;
    }

    public DanhMuc getByMa(String maDanhMuc) {
        String sql = "SELECT maDanhMuc, tenDanhMuc, moTa FROM DanhMuc WHERE maDanhMuc = ?";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, maDanhMuc);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return new DanhMuc(
                            rs.getString("maDanhMuc"),
                            rs.getString("tenDanhMuc"),
                            rs.getString("moTa")
                    );
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi tìm danh mục: " + e.getMessage(), e);
        }
        return null;
    }

    public String phatSinhMaMoi() {
        // Ưu tiên dùng Sequence trong SQL Server
        try (Connection conn = ConnectDB.openConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT NEXT VALUE FOR dbo.SeqMaDanhMuc")) {
            if (rs.next()) {
                return String.format("DM%02d", rs.getLong(1));
            }
        } catch (SQLException ignored) {
            // Dự phòng nếu DB chưa tạo dbo.SeqMaDanhMuc: lấy mã lớn nhất + 1
        }

        String fallbackSql = "SELECT MAX(CAST(SUBSTRING(maDanhMuc, 3, 20) AS INT)) FROM DanhMuc WHERE maDanhMuc LIKE 'DM[0-9]%'";
        try (Connection conn = ConnectDB.openConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(fallbackSql)) {
            int next = 1;
            if (rs.next()) {
                next = rs.getInt(1) + 1;
            }
            return String.format("DM%02d", next);
        } catch (SQLException e) {
            throw new RuntimeException("Không thể phát sinh mã danh mục mới: " + e.getMessage(), e);
        }
    }

    public DanhMuc themDanhMuc(DanhMuc dm) {
        if (dm.getMaDanhMuc() == null || dm.getMaDanhMuc().isBlank()) {
            dm.setMaDanhMuc(phatSinhMaMoi());
        }

        String sql = "INSERT INTO DanhMuc (maDanhMuc, tenDanhMuc, moTa) VALUES (?, ?, ?)";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, dm.getMaDanhMuc());
            pst.setString(2, dm.getTenDanhMuc());
            pst.setString(3, dm.getMoTa());
            pst.executeUpdate();
            return dm;
        } catch (SQLException e) {
            if (e.getErrorCode() == 2601 || e.getErrorCode() == 2627) {
                throw new RuntimeException("Tên danh mục hoặc mã danh mục đã tồn tại.", e);
            }
            throw new RuntimeException("Lỗi thêm danh mục: " + e.getMessage(), e);
        }
    }

    public DanhMuc capNhatDanhMuc(DanhMuc dm) {
        String sql = "UPDATE DanhMuc SET tenDanhMuc = ?, moTa = ? WHERE maDanhMuc = ?";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, dm.getTenDanhMuc());
            pst.setString(2, dm.getMoTa());
            pst.setString(3, dm.getMaDanhMuc());
            pst.executeUpdate();
            return dm;
        } catch (SQLException e) {
            if (e.getErrorCode() == 2601 || e.getErrorCode() == 2627) {
                throw new RuntimeException("Tên danh mục đã tồn tại.", e);
            }
            throw new RuntimeException("Lỗi cập nhật danh mục: " + e.getMessage(), e);
        }
    }

    public void xoa(String maDanhMuc) {
        String sql = "DELETE FROM DanhMuc WHERE maDanhMuc = ?";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, maDanhMuc);
            pst.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Không thể xóa danh mục này do đang chứa sản phẩm!", e);
        }
    }
}
