package dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import connect.ConnectDB;
import entity.PhieuBaoHanh;
import entity.SanPham;
import entity.KhachHang;
import entity.NhanVien;
import entity.HoaDon;

public class PhieuBaoHanh_DAO {

    // Helper method để map ResultSet sang Object (Giúp tránh lặp code)
    private PhieuBaoHanh mapResultSetToEntity(ResultSet rs) throws SQLException {
        PhieuBaoHanh phieu = new PhieuBaoHanh();
        phieu.setMaPhieu(rs.getString("maPhieu"));
        phieu.setSoSerial(rs.getString("soSerial"));
        phieu.setLoaiBaoHanh(rs.getString("loaiBaoHanh"));
        phieu.setNgayTiepNhan(rs.getDate("ngayTiepNhan"));
        phieu.setNgayHenTra(rs.getDate("ngayHenTra"));
        phieu.setGhiChu(rs.getString("ghiChu"));
        phieu.setChiPhiSuaChua(rs.getDouble("chiPhiSuaChua"));
        phieu.setTrangThai(rs.getString("trangThai"));
        
        // Khởi tạo các Entity liên quan dựa trên khóa ngoại (kèm tên KH, tên SP nếu JOIN có)
        SanPham sp = new SanPham();
        sp.setMaSKU(rs.getString("maSKU"));
        try { sp.setTenSP(rs.getString("tenSP")); } catch (SQLException ignored) {}
        phieu.setSanPham(sp);

        KhachHang kh = new KhachHang();
        kh.setMaKH(rs.getString("maKH"));
        try { kh.setTenKH(rs.getString("tenKH")); } catch (SQLException ignored) {}
        phieu.setKhachHang(kh);
        
        NhanVien nv = new NhanVien(); 
        nv.setMaNV(rs.getString("maNV")); 
        phieu.setNhanVien(nv);
        
        HoaDon hd = new HoaDon(); 
        hd.setMaHD(rs.getString("maHD")); 
        phieu.setHoaDon(hd);
        
        return phieu;
    }

    // Lấy toàn bộ danh sách phiếu bảo hành (kèm tên khách hàng và tên sản phẩm)
    public List<PhieuBaoHanh> getAll() {
        List<PhieuBaoHanh> list = new ArrayList<>();
        String sql = "SELECT pbh.*, kh.tenKH, sp.tenSP "
                   + "FROM PhieuBaoHanh pbh "
                   + "LEFT JOIN KhachHang kh ON pbh.maKH = kh.maKH "
                   + "LEFT JOIN SanPham sp ON pbh.maSKU = sp.maSKU "
                   + "ORDER BY pbh.ngayTiepNhan DESC, pbh.maPhieu DESC";
        
        try (Connection conn = ConnectDB.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            
            while (rs.next()) {
                list.add(mapResultSetToEntity(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new IllegalStateException("Không thể tải danh sách phiếu bảo hành từ cơ sở dữ liệu.", e);
        }
        return list;
    }
    
    // Thêm mới phiếu bảo hành
    public boolean themPhieuBaoHanh(PhieuBaoHanh phieu) {
        String sql = "INSERT INTO PhieuBaoHanh (maPhieu, soSerial, maSKU, maKH, maNV, maHD, ngayTiepNhan, ngayHenTra, chiPhiSuaChua, trangThai, loaiBaoHanh, ghiChu) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setString(1, phieu.getMaPhieu());
            pst.setString(2, phieu.getSoSerial());
            pst.setString(3, phieu.getSanPham() != null ? phieu.getSanPham().getMaSKU() : null); 
            pst.setString(4, phieu.getKhachHang() != null ? phieu.getKhachHang().getMaKH() : null);  
            pst.setString(5, phieu.getNhanVien() != null ? phieu.getNhanVien().getMaNV() : null); 
            pst.setString(6, phieu.getHoaDon() != null ? phieu.getHoaDon().getMaHD() : null); 
            
            pst.setDate(7, phieu.getNgayTiepNhan() != null ? new java.sql.Date(phieu.getNgayTiepNhan().getTime()) : null);
            pst.setDate(8, phieu.getNgayHenTra() != null ? new java.sql.Date(phieu.getNgayHenTra().getTime()) : null);
            
            pst.setDouble(9, phieu.getChiPhiSuaChua());
            pst.setString(10, phieu.getTrangThai());
            pst.setString(11, phieu.getLoaiBaoHanh());
            pst.setString(12, phieu.getGhiChu());

            return pst.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // Cập nhật thông tin phiếu bảo hành (Dựa vào maPhieu)
    public boolean capNhatPhieuBaoHanh(PhieuBaoHanh phieu) {
        String sql = "UPDATE PhieuBaoHanh SET soSerial = ?, maSKU = ?, maKH = ?, maNV = ?, maHD = ?, "
                   + "ngayTiepNhan = ?, ngayHenTra = ?, chiPhiSuaChua = ?, trangThai = ?, "
                   + "loaiBaoHanh = ?, ghiChu = ? WHERE maPhieu = ?";
        
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setString(1, phieu.getSoSerial());
            pst.setString(2, phieu.getSanPham() != null ? phieu.getSanPham().getMaSKU() : null);
            pst.setString(3, phieu.getKhachHang() != null ? phieu.getKhachHang().getMaKH() : null);
            pst.setString(4, phieu.getNhanVien() != null ? phieu.getNhanVien().getMaNV() : null);
            pst.setString(5, phieu.getHoaDon() != null ? phieu.getHoaDon().getMaHD() : null);
            
            pst.setDate(6, phieu.getNgayTiepNhan() != null ? new java.sql.Date(phieu.getNgayTiepNhan().getTime()) : null);
            pst.setDate(7, phieu.getNgayHenTra() != null ? new java.sql.Date(phieu.getNgayHenTra().getTime()) : null);
            
            pst.setDouble(8, phieu.getChiPhiSuaChua());
            pst.setString(9, phieu.getTrangThai());
            pst.setString(10, phieu.getLoaiBaoHanh());
            pst.setString(11, phieu.getGhiChu());
            pst.setString(12, phieu.getMaPhieu()); 

            return pst.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // Cập nhật riêng trạng thái phiếu (Ví dụ: Đang xử lý -> Đã hoàn thành)
    public boolean capNhatTrangThai(String maPhieu, String trangThaiMoi) {
        String sql = "UPDATE PhieuBaoHanh SET trangThai = ? WHERE maPhieu = ?";
        
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setString(1, trangThaiMoi);
            pst.setString(2, maPhieu);
            
            return pst.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    // =========================================================================
    // CÁC HÀM BỔ SUNG CHO NGHIỆP VỤ LẬP PHIẾU VÀ QUẢN LÝ
    // =========================================================================

    // 1. Lấy thông tin phiếu bảo hành theo Mã Phiếu
    public PhieuBaoHanh getByMaPhieu(String maPhieu) {
        String sql = "SELECT * FROM PhieuBaoHanh WHERE maPhieu = ?";
        
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setString(1, maPhieu);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToEntity(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // 2. Lấy danh sách toàn bộ sản phẩm trong hóa đơn (tìm theo Mã hóa đơn hoặc Số Serial đã từng bảo hành)
    // Mỗi phần tử String[]: [0]maHD, [1]maKH, [2]tenKH, [3]sdt, [4]diaChi, [5]maSKU, [6]tenSP, [7]ngayLap(yyyy-MM-dd), [8]thoiGianBaoHanh(tháng), [9]soSerialCu
    public List<String[]> layDanhSachSanPhamLapPhieu(String key) {
        List<String[]> result = new ArrayList<>();
        String sql = "SELECT hd.maHD, kh.maKH, kh.tenKH, kh.sdt, kh.diaChi, "
                   + "sp.maSKU, sp.tenSP, CONVERT(VARCHAR(10), hd.ngayLap, 23) AS ngayLapStr, "
                   + "COALESCE(sp.thoiGianBaoHanh, 0) AS thoiGianBaoHanh, "
                   + "(SELECT TOP 1 p.soSerial FROM PhieuBaoHanh p WHERE p.maHD = hd.maHD AND p.maSKU = sp.maSKU) AS soSerialCu "
                   + "FROM HoaDon hd "
                   + "JOIN ChiTietHoaDon cthd ON hd.maHD = cthd.maHD "
                   + "LEFT JOIN KhachHang kh ON hd.maKH = kh.maKH "
                   + "JOIN SanPham sp ON cthd.maSKU = sp.maSKU "
                   + "WHERE hd.maHD = ? OR EXISTS (SELECT 1 FROM PhieuBaoHanh p2 WHERE p2.maHD = hd.maHD AND p2.maSKU = cthd.maSKU AND p2.soSerial = ?)";

        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, key);
            pst.setString(2, key);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    result.add(new String[] {
                        rs.getString("maHD"),
                        rs.getString("maKH"),
                        rs.getString("tenKH"),
                        rs.getString("sdt"),
                        rs.getString("diaChi"),
                        rs.getString("maSKU"),
                        rs.getString("tenSP"),
                        rs.getString("ngayLapStr"),
                        String.valueOf(rs.getInt("thoiGianBaoHanh")),
                        rs.getString("soSerialCu")
                    });
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    // Giữ lại hàm cũ gọi sang hàm mới để tương thích ngược
    public String[] layThongTinLapPhieu(String key) {
        List<String[]> ds = layDanhSachSanPhamLapPhieu(key);
        return ds.isEmpty() ? null : ds.get(0);
    }

    // 3. Tự động sinh mã phiếu bảo hành theo giá trị số (tránh lỗi sắp chuỗi PBH9 > PBH10)
    public String phatSinhMaPhieuMoi() {
        String sql = "SELECT MAX(CAST(SUBSTRING(maPhieu, 4, 10) AS INT)) FROM PhieuBaoHanh WHERE maPhieu LIKE 'PBH[0-9]%'";
        int next = 1;
        try (Connection conn = ConnectDB.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                next = rs.getInt(1) + 1;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return String.format("PBH%02d", next);
    }
    
 // Lấy đầy đủ thông tin chi tiết 1 phiếu bảo hành để hiển thị lên Dialog Xem/Sửa
    public String[] layChiTietPhieu(String maPhieu) {
        String sql = "SELECT pbh.maPhieu, kh.tenKH, kh.sdt, kh.diaChi, "
                   + "sp.tenSP, pbh.maSKU, pbh.soSerial, pbh.loaiBaoHanh, pbh.trangThai, pbh.ghiChu "
                   + "FROM PhieuBaoHanh pbh "
                   + "LEFT JOIN KhachHang kh ON pbh.maKH = kh.maKH "
                   + "JOIN SanPham sp ON pbh.maSKU = sp.maSKU "
                   + "WHERE pbh.maPhieu = ?";

        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, maPhieu);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    return new String[] {
                        rs.getString("maPhieu"),     // 0
                        rs.getString("tenKH"),       // 1
                        rs.getString("sdt"),         // 2
                        rs.getString("diaChi"),      // 3
                        rs.getString("tenSP"),       // 4
                        rs.getString("maSKU"),       // 5
                        rs.getString("soSerial"),    // 6
                        rs.getString("loaiBaoHanh"), // 7
                        rs.getString("trangThai"),   // 8
                        rs.getString("ghiChu")       // 9
                    };
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // Cập nhật Loại BH, Trạng thái và Ghi chú của phiếu bảo hành
    public boolean capNhatThongTinPhieu(String maPhieu, String loaiBH, String trangThai, String ghiChu) {
        String sql = "UPDATE PhieuBaoHanh SET loaiBaoHanh = ?, trangThai = ?, ghiChu = ? WHERE maPhieu = ?";
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, loaiBH);
            pst.setString(2, trangThai);
            pst.setString(3, ghiChu);
            pst.setString(4, maPhieu);
            return pst.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}