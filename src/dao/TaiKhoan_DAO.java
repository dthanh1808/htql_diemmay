package dao;

import connect.ConnectDB;
import entity.NhanVien;
import entity.TaiKhoan;

import java.sql.*;

public class TaiKhoan_DAO {

    /**
     * Kết quả đăng nhập: nếu thanhCong() == true thì lấy taiKhoan; ngược lại lấy thongBaoLoi.
     */
    public record KetQuaDangNhap(TaiKhoan taiKhoan, String thongBaoLoi) {
        public boolean thanhCong() {
            return taiKhoan != null && thongBaoLoi == null;
        }
    }

    public KetQuaDangNhap dangNhap(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            return new KetQuaDangNhap(null, "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu!");
        }

        String sql = "SELECT tk.maTK, tk.username, tk.[password], tk.quyen, tk.trangThai AS tkTrangThai, "
                   + "nv.maNV, nv.hoTen, nv.chucVu, nv.trangThai AS nvTrangThai "
                   + "FROM TaiKhoan tk "
                   + "JOIN NhanVien nv ON tk.maNV = nv.maNV "
                   + "WHERE tk.username = ?";

        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new KetQuaDangNhap(null, "Tên đăng nhập không tồn tại!");
                }
                boolean nvDangLam = rs.getBoolean("nvTrangThai");
                if (!nvDangLam) {
                    return new KetQuaDangNhap(null, "Nhân viên này đã nghỉ việc / tạm nghỉ, không thể đăng nhập!");
                }
                String tkTrangThai = rs.getString("tkTrangThai");
                if (tkTrangThai == null || !tkTrangThai.equalsIgnoreCase("Hoạt động")) {
                    return new KetQuaDangNhap(null, "Tài khoản đang bị khóa! Vui lòng liên hệ Quản lý.");
                }
                String dbPass = rs.getString("password");
                if (dbPass == null || !dbPass.equals(password)) {
                    return new KetQuaDangNhap(null, "Mật khẩu không chính xác!");
                }

                NhanVien nv = new NhanVien();
                nv.setMaNV(rs.getString("maNV"));
                nv.setHoTen(rs.getString("hoTen"));
                nv.setChucVu(rs.getString("chucVu"));
                nv.setTrangThai(nvDangLam);

                TaiKhoan tk = new TaiKhoan();
                tk.setMaTK(rs.getString("maTK"));
                tk.setUsername(rs.getString("username"));
                tk.setPassword(dbPass);
                tk.setQuyen(rs.getString("quyen"));
                tk.setTrangThai(tkTrangThai);
                tk.setNhanVien(nv);

                return new KetQuaDangNhap(tk, null);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return new KetQuaDangNhap(null, "Không thể kết nối SQL Server: " + e.getMessage());
        }
    }

    public boolean taoTaiKhoanMacDinh(String maNV, String chucVu) {
        String sqlMax = "SELECT MAX(CAST(SUBSTRING(maTK, 3, 10) AS INT)) FROM TaiKhoan WHERE maTK LIKE 'TK[0-9]%'";
        String sqlInsert = "INSERT INTO TaiKhoan (maTK, username, [password], quyen, trangThai, maNV) "
                         + "VALUES (?, ?, '123456', ?, N'Hoạt động', ?)";
        try (Connection conn = ConnectDB.openConnection()) {
            int next = 1;
            try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sqlMax)) {
                if (rs.next()) next = rs.getInt(1) + 1;
            }
            String maTK = String.format("TK%03d", next);
            try (PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                ps.setString(1, maTK);
                ps.setString(2, maNV);
                ps.setNString(3, chucVu);
                ps.setString(4, maNV);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean capNhatQuyenTheoChucVu(String maNV, String chucVuMoi) {
        String sql = "UPDATE TaiKhoan SET quyen = ? WHERE maNV = ?";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, chucVuMoi);
            ps.setString(2, maNV);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean khoaHoacMoKhoa(String maNV, String trangThaiMoi) {
        String sql = "UPDATE TaiKhoan SET trangThai = ? WHERE maNV = ?";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setNString(1, trangThaiMoi);
            ps.setString(2, maNV);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean datLaiMatKhau(String maNV, String matKhauMoi) {
        String sql = "UPDATE TaiKhoan SET [password] = ? WHERE maNV = ?";
        try (Connection conn = ConnectDB.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, matKhauMoi);
            ps.setString(2, maNV);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public String doiMatKhau(String maNV, String matKhauCu, String matKhauMoi) {
        if (matKhauMoi == null || matKhauMoi.length() < 6) {
            return "Mật khẩu mới phải có ít nhất 6 ký tự!";
        }
        String sqlCheck = "SELECT [password] FROM TaiKhoan WHERE maNV = ?";
        String sqlUpdate = "UPDATE TaiKhoan SET [password] = ? WHERE maNV = ?";
        try (Connection conn = ConnectDB.openConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlCheck)) {
                ps.setString(1, maNV);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return "Không tìm thấy tài khoản!";
                    if (!rs.getString(1).equals(matKhauCu)) return "Mật khẩu hiện tại không đúng!";
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlUpdate)) {
                ps.setString(1, matKhauMoi);
                ps.setString(2, maNV);
                ps.executeUpdate();
            }
            return null;
        } catch (SQLException e) {
            e.printStackTrace();
            return "Lỗi đổi mật khẩu: " + e.getMessage();
        }
    }
}
