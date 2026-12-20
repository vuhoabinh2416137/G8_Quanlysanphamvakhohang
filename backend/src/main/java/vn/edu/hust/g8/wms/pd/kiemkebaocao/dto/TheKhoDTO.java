package vn.edu.hust.g8.wms.pd.kiemkebaocao.dto;

import java.time.LocalDateTime;

public class TheKhoDTO {

    private Long maTheKho;
    private String maKho;
    private String tenKho;
    private String maVt;
    private String tenVt;
    private String donViTinh;
    private String loaiGiaoDich;
    private int soLuongPhatSinh;
    private int tonSauGiaoDich;
    private String maChungTu;
    private LocalDateTime thoiDiem;

    public Long getMaTheKho() {
        return maTheKho;
    }

    public void setMaTheKho(Long maTheKho) {
        this.maTheKho = maTheKho;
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

    public String getMaVt() {
        return maVt;
    }

    public void setMaVt(String maVt) {
        this.maVt = maVt;
    }

    public String getTenVt() {
        return tenVt;
    }

    public void setTenVt(String tenVt) {
        this.tenVt = tenVt;
    }

    public String getDonViTinh() {
        return donViTinh;
    }

    public void setDonViTinh(String donViTinh) {
        this.donViTinh = donViTinh;
    }

    public String getLoaiGiaoDich() {
        return loaiGiaoDich;
    }

    public void setLoaiGiaoDich(String loaiGiaoDich) {
        this.loaiGiaoDich = loaiGiaoDich;
    }

    public int getSoLuongPhatSinh() {
        return soLuongPhatSinh;
    }

    public void setSoLuongPhatSinh(int soLuongPhatSinh) {
        this.soLuongPhatSinh = soLuongPhatSinh;
    }

    public int getTonSauGiaoDich() {
        return tonSauGiaoDich;
    }

    public void setTonSauGiaoDich(int tonSauGiaoDich) {
        this.tonSauGiaoDich = tonSauGiaoDich;
    }

    public String getMaChungTu() {
        return maChungTu;
    }

    public void setMaChungTu(String maChungTu) {
        this.maChungTu = maChungTu;
    }

    public LocalDateTime getThoiDiem() {
        return thoiDiem;
    }

    public void setThoiDiem(LocalDateTime thoiDiem) {
        this.thoiDiem = thoiDiem;
    }
}
