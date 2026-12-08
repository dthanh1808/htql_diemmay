package entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class HoaDon {
	private String maHD;
	private LocalDateTime ngayLap;
	private BigDecimal tongTienHang;
	private BigDecimal tienGiamGia;
	private BigDecimal tongThanhToan;
	private String phuongThucThanhToan;
	private boolean yeuCauGiaoLapDat;
	private String ghiChuGiaoLapDat;
	private String trangThai;
	
	// Các Object tham chiếu
	private NhanVien nhanVien;
	private KhachHang khachHang;
	private KhuyenMai khuyenMai;
	
	// THÊM: Danh sách chi tiết hóa đơn (chứa các sản phẩm)
	private List<ChiTietHoaDon> dsChiTiet;
	
	public HoaDon() {
		super();
		this.dsChiTiet = new ArrayList<>(); // Khởi tạo sẵn tránh lỗi NullPointerException
	}

	public HoaDon(String maHD, LocalDateTime ngayLap, BigDecimal tongTienHang, BigDecimal tienGiamGia,
			BigDecimal tongThanhToan, String phuongThucThanhToan, boolean yeuCauGiaoLapDat, String ghiChuGiaoLapDat,
			String trangThai) {
		super();
		this.maHD = maHD;
		this.ngayLap = ngayLap;
		this.tongTienHang = tongTienHang;
		this.tienGiamGia = tienGiamGia;
		this.tongThanhToan = tongThanhToan;
		this.phuongThucThanhToan = phuongThucThanhToan;
		this.yeuCauGiaoLapDat = yeuCauGiaoLapDat;
		this.ghiChuGiaoLapDat = ghiChuGiaoLapDat;
		this.trangThai = trangThai;
		this.dsChiTiet = new ArrayList<>();
	}

	public String getMaHD() {
		return maHD;
	}

	public void setMaHD(String maHD) {
		this.maHD = maHD;
	}

	public LocalDateTime getNgayLap() {
		return ngayLap;
	}

	public void setNgayLap(LocalDateTime ngayLap) {
		this.ngayLap = ngayLap;
	}

	public BigDecimal getTongTienHang() {
		return tongTienHang;
	}

	public void setTongTienHang(BigDecimal tongTienHang) {
		this.tongTienHang = tongTienHang;
	}

	public BigDecimal getTienGiamGia() {
		return tienGiamGia;
	}

	public void setTienGiamGia(BigDecimal tienGiamGia) {
		this.tienGiamGia = tienGiamGia;
	}

	public BigDecimal getTongThanhToan() {
		return tongThanhToan;
	}

	public void setTongThanhToan(BigDecimal tongThanhToan) {
		this.tongThanhToan = tongThanhToan;
	}

	public String getPhuongThucThanhToan() {
		return phuongThucThanhToan;
	}

	public void setPhuongThucThanhToan(String phuongThucThanhToan) {
		this.phuongThucThanhToan = phuongThucThanhToan;
	}

	public boolean isYeuCauGiaoLapDat() {
		return yeuCauGiaoLapDat;
	}

	public void setYeuCauGiaoLapDat(boolean yeuCauGiaoLapDat) {
		this.yeuCauGiaoLapDat = yeuCauGiaoLapDat;
	}

	public String getGhiChuGiaoLapDat() {
		return ghiChuGiaoLapDat;
	}

	public void setGhiChuGiaoLapDat(String ghiChuGiaoLapDat) {
		this.ghiChuGiaoLapDat = ghiChuGiaoLapDat;
	}

	public String getTrangThai() {
		return trangThai;
	}

	public void setTrangThai(String trangThai) {
		this.trangThai = trangThai;
	}

	public NhanVien getNhanVien() {
		return nhanVien;
	}

	public void setNhanVien(NhanVien nhanVien) {
		this.nhanVien = nhanVien;
	}

	public KhachHang getKhachHang() {
		return khachHang;
	}

	// Đã sửa lỗi chính tả tham số khahHang -> khachHang
	public void setKhachHang(KhachHang khachHang) {
		this.khachHang = khachHang;
	}

	public KhuyenMai getKhuyenMai() {
		return khuyenMai;
	}

	public void setKhuyenMai(KhuyenMai khuyenMai) {
		this.khuyenMai = khuyenMai;
	}

	// THÊM: Getter và Setter cho danh sách chi tiết
	public List<ChiTietHoaDon> getDsChiTiet() {
		return dsChiTiet;
	}

	public void setDsChiTiet(List<ChiTietHoaDon> dsChiTiet) {
		this.dsChiTiet = dsChiTiet;
	}
}