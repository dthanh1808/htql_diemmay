package connect;

import entity.NhanVien;
import entity.TaiKhoan;

public final class PhienDangNhap {
    private static TaiKhoan taiKhoanHienTai;
    private static NhanVien nhanVienHienTai;

    private PhienDangNhap() {
    }

    public static void dangNhap(TaiKhoan tk) {
        taiKhoanHienTai = tk;
        nhanVienHienTai = (tk != null) ? tk.getNhanVien() : null;
    }

    public static void dangXuat() {
        taiKhoanHienTai = null;
        nhanVienHienTai = null;
    }

    public static boolean daDangNhap() {
        return taiKhoanHienTai != null;
    }

    public static TaiKhoan getTaiKhoan() {
        return taiKhoanHienTai;
    }

    public static NhanVien getNhanVien() {
        return nhanVienHienTai;
    }

    public static String getMaNV() {
        if (nhanVienHienTai != null && nhanVienHienTai.getMaNV() != null) {
            return nhanVienHienTai.getMaNV();
        }
        return taiKhoanHienTai != null ? taiKhoanHienTai.getUsername() : "NV001";
    }

    public static String getHoTen() {
        if (nhanVienHienTai != null && nhanVienHienTai.getHoTen() != null) {
            return nhanVienHienTai.getHoTen();
        }
        return "Nguyễn Văn Quản Lý";
    }

    public static String getChucVu() {
        if (taiKhoanHienTai != null && taiKhoanHienTai.getQuyen() != null) {
            return taiKhoanHienTai.getQuyen();
        }
        if (nhanVienHienTai != null && nhanVienHienTai.getChucVu() != null) {
            return nhanVienHienTai.getChucVu();
        }
        return "Quản lý";
    }

    public static String getChuVietTat() {
        String ten = getHoTen().trim();
        if (ten.isEmpty()) return "NV";
        String[] parts = ten.split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    public static boolean isQuanLy() {
        return "Quản lý".equalsIgnoreCase(getChucVu());
    }

    public static boolean isBanHang() {
        return "Bán hàng".equalsIgnoreCase(getChucVu());
    }

    public static boolean isCSKH() {
        return "Chăm sóc khách hàng".equalsIgnoreCase(getChucVu());
    }
}
