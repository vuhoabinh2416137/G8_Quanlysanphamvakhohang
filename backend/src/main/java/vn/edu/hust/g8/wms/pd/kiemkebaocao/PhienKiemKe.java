package vn.edu.hust.g8.wms.pd.kiemkebaocao;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Thực thể Phiên kiểm kê kho (UC07).
 */
public class PhienKiemKe {

    private String maPhien;
    private String maKho;
    private String tenKho;
    private String truongBanKk;
    private String tenTruongBanKk;
    private String thanhVienBanKk;
    private LocalDateTime ngayBatDau;
    private LocalDateTime ngayHoanTat;
    private String phamVi;
    private String trangThai;
    private List<MucKiemKe> items = new ArrayList<>();
    private List<String> phieuCanBangCodes = new ArrayList<>();

    public PhienKiemKe() {
    }

    public String getMaPhien() {
        return maPhien;
    }

    public void setMaPhien(String maPhien) {
        this.maPhien = maPhien;
    }

    public String getMaKho() {
        return maKho;
    }

    public void setMaKho(String maKho) {
        this.maKho = maKho;
    }

    public String getTenKho() {
        return tenKho;
    }

    public void setTenKho(String tenKho) {
        this.tenKho = tenKho;
    }

    public String getTruongBanKk() {
        return truongBanKk;
    }

    public void setTruongBanKk(String truongBanKk) {
        this.truongBanKk = truongBanKk;
    }

    public String getTenTruongBanKk() {
        return tenTruongBanKk;
    }

    public void setTenTruongBanKk(String tenTruongBanKk) {
        this.tenTruongBanKk = tenTruongBanKk;
    }

    public String getThanhVienBanKk() {
        return thanhVienBanKk;
    }

    public void setThanhVienBanKk(String thanhVienBanKk) {
        this.thanhVienBanKk = thanhVienBanKk;
    }

    public LocalDateTime getNgayBatDau() {
        return ngayBatDau;
    }

    public void setNgayBatDau(LocalDateTime ngayBatDau) {
        this.ngayBatDau = ngayBatDau;
    }

    public LocalDateTime getNgayHoanTat() {
        return ngayHoanTat;
    }

    public void setNgayHoanTat(LocalDateTime ngayHoanTat) {
        this.ngayHoanTat = ngayHoanTat;
    }

    public String getPhamVi() {
        return phamVi;
    }

    public void setPhamVi(String phamVi) {
        this.phamVi = phamVi;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public List<MucKiemKe> getItems() {
        return items;
    }

    public void setItems(List<MucKiemKe> items) {
        this.items = items != null ? items : new ArrayList<>();
    }

    public List<String> getPhieuCanBangCodes() {
        return phieuCanBangCodes;
    }

    public void setPhieuCanBangCodes(List<String> phieuCanBangCodes) {
        this.phieuCanBangCodes = phieuCanBangCodes != null ? phieuCanBangCodes : new ArrayList<>();
    }
}
