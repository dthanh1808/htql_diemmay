package dao;

import connect.ConnectDB;
import entity.HoaDon;
import entity.KhachHang;
import entity.KhuyenMai;
import entity.NhanVien;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class HoaDon_DAO {

    public HoaDon_DAO() {
    }

    private HoaDon docDong(ResultSet rs) throws SQLException {
        HoaDon hd = new HoaDon();
        hd.setMaHD(rs.getString("maHD"));
        
        Timestamp tsNgayLap = rs.getTimestamp("ngayLap");
        if (tsNgayLap != null) {
            hd.setNgayLap(tsNgayLap.toLocalDateTime());
        }
        
        hd.setTongTienHang(rs.getBigDecimal("tongTienHang"));
        hd.setTienGiamGia(rs.getBigDecimal("tienGiamGia"));
        hd.setTongThanhToan(rs.getBigDecimal("tongThanhToan"));
        hd.setPhuongThucThanhToan(rs.getString("phuongThucThanhToan"));
        hd.setYeuCauGiaoLapDat(rs.getBoolean("yeuCauGiaoHang")); 
        hd.setGhiChuGiaoLapDat(rs.getString("ghiChuGiaoHang")); 
        hd.setTrangThai(rs.getString("trangThai"));

        // Map Nhân Viên
        String maNV = rs.getString("maNV");
        if (maNV != null) {
            NhanVien nv = new NhanVien();
            nv.setMaNV(maNV);
            try { nv.setHoTen(rs.getString("hoTen")); } catch (Exception e) {} // Lấy thêm tên NV từ SQL
            hd.setNhanVien(nv);
        }

        // Map Khách Hàng
        String maKH = rs.getString("maKH");
        if (maKH != null) {
            KhachHang kh = new KhachHang();
            kh.setMaKH(maKH);
            try {
                kh.setTenKH(rs.getString("tenKH")); 
                kh.setSdt(rs.getString("sdt")); 
            } catch (Exception e) {}
            hd.setKhachHang(kh);
        }

        // Map Khuyến Mãi
        String maKM = rs.getString("maKM");
        if (maKM != null) {
            KhuyenMai km = new KhuyenMai();
            km.setMaKM(maKM);
            hd.setKhuyenMai(km);
        }

        return hd;
    }

    public List<HoaDon> getAll() {
        List<HoaDon> list = new ArrayList<>();
        // Đã sửa: JOIN thêm NhanVien và SELECT thêm sdt, hoTen
        String sql = "SELECT hd.*, kh.tenKH, kh.sdt, nv.hoTen " +
                     "FROM HoaDon hd " +
                     "LEFT JOIN KhachHang kh ON hd.maKH = kh.maKH " +
                     "LEFT JOIN NhanVien nv ON hd.maNV = nv.maNV " +
                     "ORDER BY hd.ngayLap DESC";
        
        // Đã sửa: Lấy connection bên trong khối try
        try (Connection conn = ConnectDB.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(docDong(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<HoaDon> getByMaNVVaMaCa(String maNV, String maCa) {
        List<HoaDon> list = new ArrayList<>();
        if (maNV == null || maNV.isBlank() || maCa == null || maCa.isBlank()) {
            return list;
        }
        String sql = "SELECT hd.*, kh.tenKH, kh.sdt, nv.hoTen " +
                     "FROM HoaDon hd " +
                     "LEFT JOIN KhachHang kh ON hd.maKH = kh.maKH " +
                     "LEFT JOIN NhanVien nv ON hd.maNV = nv.maNV " +
                     "WHERE hd.maNV = ? AND hd.maCa = ? " +
                     "ORDER BY hd.ngayLap DESC";

        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, maNV);
            pst.setString(2, maCa);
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

    public HoaDon getByMaHD(String maHD) {
        String sql = "SELECT hd.*, kh.tenKH, kh.sdt, nv.hoTen " +
                     "FROM HoaDon hd " +
                     "LEFT JOIN KhachHang kh ON hd.maKH = kh.maKH " +
                     "LEFT JOIN NhanVien nv ON hd.maNV = nv.maNV " +
                     "WHERE hd.maHD = ?";
        
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, maHD);
            try (ResultSet rs = pst.executeQuery()) {
                if (rs.next()) {
                    HoaDon hd = docDong(rs);
                    
                    // Đã sửa: Tự động nạp danh sách Chi Tiết Hóa Đơn vào Entity
                    ChiTietHoaDon_DAO ctDao = new ChiTietHoaDon_DAO();
                    hd.setDsChiTiet(ctDao.getByMaHD(maHD));
                    
                    return hd;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public String phatSinhMaMoi() {
        String maMoi = "HD0000000001";
        String sql = "SELECT TOP 1 maHD FROM HoaDon ORDER BY maHD DESC";
        
        try (Connection conn = ConnectDB.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                String maCu = rs.getString(1); 
                if (maCu != null && maCu.startsWith("HD") && maCu.length() == 12) {
                    long so = Long.parseLong(maCu.substring(2)) + 1;
                    maMoi = String.format("HD%010d", so);
                }
            }
        } catch (SQLException | NumberFormatException e) {
            e.printStackTrace();
        }
        return maMoi;
    }

    public boolean themHoaDon(HoaDon hd) {
        String sql = "INSERT INTO HoaDon (maHD, ngayLap, tongTienHang, tienGiamGia, tongThanhToan, " +
                     "phuongThucThanhToan, yeuCauGiaoHang, ghiChuGiaoHang, trangThai, maNV, maKH, maKM) " +
                     "VALUES (?, GETDATE(), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, hd.getMaHD());
            pst.setBigDecimal(2, hd.getTongTienHang() != null ? hd.getTongTienHang() : BigDecimal.ZERO);
            pst.setBigDecimal(3, hd.getTienGiamGia() != null ? hd.getTienGiamGia() : BigDecimal.ZERO);
            pst.setBigDecimal(4, hd.getTongThanhToan() != null ? hd.getTongThanhToan() : BigDecimal.ZERO);
            pst.setString(5, hd.getPhuongThucThanhToan());
            pst.setBoolean(6, hd.isYeuCauGiaoLapDat());
            pst.setString(7, hd.getGhiChuGiaoLapDat());
            pst.setString(8, hd.getTrangThai() != null ? hd.getTrangThai() : "Đã thanh toán");
            
            if (hd.getNhanVien() != null && hd.getNhanVien().getMaNV() != null) {
                pst.setString(9, hd.getNhanVien().getMaNV());
            } else {
                pst.setNull(9, Types.VARCHAR);
            }

            if (hd.getKhachHang() != null && hd.getKhachHang().getMaKH() != null) {
                pst.setString(10, hd.getKhachHang().getMaKH());
            } else {
                pst.setNull(10, Types.VARCHAR);
            }

            if (hd.getKhuyenMai() != null && hd.getKhuyenMai().getMaKM() != null) {
                pst.setString(11, hd.getKhuyenMai().getMaKM());
            } else {
                pst.setNull(11, Types.VARCHAR);
            }

            return pst.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean capNhatTrangThai(String maHD, String trangThaiMoi) {
        String sql = "UPDATE HoaDon SET trangThai = ? WHERE maHD = ?";
        
        try (Connection conn = ConnectDB.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, trangThaiMoi);
            pst.setString(2, maHD);
            return pst.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}