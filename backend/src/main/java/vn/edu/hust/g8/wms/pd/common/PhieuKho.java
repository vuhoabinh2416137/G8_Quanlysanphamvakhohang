package vn.edu.hust.g8.wms.pd.common;

import java.time.LocalDateTime;

/**
 * Lớp cơ sở trừu tượng cho chứng từ vận hành kho (PhieuNhapKho, PhieuXuatKho).
 */
public abstract class PhieuKho {

    protected String maPhieu;
    protected String maKho;
    protected String maNvThucHien;
    protected String maPhienKiemKe;
    protected LocalDateTime ngayLap;
    protected String ghiChu;
    protected String trangThai;

    protected PhieuKho() {
    }

    protected PhieuKho(
            String maPhieu,
            String maKho,
            String maNvThucHien,
            String maPhienKiemKe,
            LocalDateTime ngayLap,
            String ghiChu,
            String trangThai
    ) {
        this.maPhieu = maPhieu;
        this.maKho = maKho;
        this.maNvThucHien = maNvThucHien;
        this.maPhienKiemKe = maPhienKiemKe;
        this.ngayLap = ngayLap;
        this.ghiChu = ghiChu;
        this.trangThai = trangThai;
    }

    public abstract String getLoaiPhieu();

    public String getMaPhieu() {
        return maPhieu;
    }

    public void setMaPhieu(String maPhieu) {
        this.maPhieu = maPhieu;
    }

    public String getMaKho() {
        return maKho;
    }

    public void setMaKho(String maKho) {
        this.maKho = maKho;
    }

    public String getMaNvThucHien() {
        return maNvThucHien;
    }

    public void setMaNvThucHien(String maNvThucHien) {
        this.maNvThucHien = maNvThucHien;
    }

    public String getMaPhienKiemKe() {
        return maPhienKiemKe;
    }

    public void setMaPhienKiemKe(String maPhienKiemKe) {
        this.maPhienKiemKe = maPhienKiemKe;
    }

    public LocalDateTime getNgayLap() {
        return ngayLap;
    }

    public void setNgayLap(LocalDateTime ngayLap) {
        this.ngayLap = ngayLap;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }
}
