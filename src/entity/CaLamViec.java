package entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CaLamViec {
    private String maCa;
    private String maNV;
    private LocalDateTime thoiGianMoCa;
    private LocalDateTime thoiGianDongCa;
    private BigDecimal tienQuyDauCa;
    private BigDecimal tongDoanhThu;
    private BigDecimal tienMatThucTe;
    private BigDecimal tienChenhLech;
    private String trangThai;

    public CaLamViec() {
        this.tienQuyDauCa = BigDecimal.ZERO;
        this.tongDoanhThu = BigDecimal.ZERO;
    }

    public CaLamViec(String maCa, LocalDateTime thoiGianMoCa, LocalDateTime thoiGianDongCa,
            BigDecimal tienQuyDauCa, BigDecimal tongDoanhThu, BigDecimal tienMatThucTe,
            BigDecimal tienChenhLech, String trangThai) {
        this.maCa = maCa;
        this.thoiGianMoCa = thoiGianMoCa;
        this.thoiGianDongCa = thoiGianDongCa;
        this.tienQuyDauCa = tienQuyDauCa != null ? tienQuyDauCa : BigDecimal.ZERO;
        this.tongDoanhThu = tongDoanhThu != null ? tongDoanhThu : BigDecimal.ZERO;
        this.tienMatThucTe = tienMatThucTe;
        this.tienChenhLech = tienChenhLech;
        this.trangThai = trangThai;
    }

    public CaLamViec(String maCa, String maNV, LocalDateTime thoiGianMoCa, LocalDateTime thoiGianDongCa,
            BigDecimal tienQuyDauCa, BigDecimal tongDoanhThu, BigDecimal tienMatThucTe,
            BigDecimal tienChenhLech, String trangThai) {
        this(maCa, thoiGianMoCa, thoiGianDongCa, tienQuyDauCa, tongDoanhThu, tienMatThucTe, tienChenhLech, trangThai);
        this.maNV = maNV;
    }

    public String getMaCa() { return maCa; }
    public void setMaCa(String maCa) { this.maCa = maCa; }

    public String getMaNV() { return maNV; }
    public void setMaNV(String maNV) { this.maNV = maNV; }

    public LocalDateTime getThoiGianMoCa() { return thoiGianMoCa; }
    public void setThoiGianMoCa(LocalDateTime thoiGianMoCa) { this.thoiGianMoCa = thoiGianMoCa; }

    public LocalDateTime getThoiGianDongCa() { return thoiGianDongCa; }
    public void setThoiGianDongCa(LocalDateTime thoiGianDongCa) { this.thoiGianDongCa = thoiGianDongCa; }

    public BigDecimal getTienQuyDauCa() { return tienQuyDauCa; }
    public void setTienQuyDauCa(BigDecimal tienQuyDauCa) { this.tienQuyDauCa = tienQuyDauCa != null ? tienQuyDauCa : BigDecimal.ZERO; }

    public BigDecimal getTongDoanhThu() { return tongDoanhThu; }
    public void setTongDoanhThu(BigDecimal tongDoanhThu) { this.tongDoanhThu = tongDoanhThu != null ? tongDoanhThu : BigDecimal.ZERO; }

    public BigDecimal getTienMatThucTe() { return tienMatThucTe; }
    public void setTienMatThucTe(BigDecimal tienMatThucTe) { this.tienMatThucTe = tienMatThucTe; }

    public BigDecimal getTienChenhLech() { return tienChenhLech; }
    public void setTienChenhLech(BigDecimal tienChenhLech) { this.tienChenhLech = tienChenhLech; }

    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }
}
