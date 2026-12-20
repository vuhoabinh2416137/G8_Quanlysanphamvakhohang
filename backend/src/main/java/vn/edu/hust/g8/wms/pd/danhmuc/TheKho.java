package vn.edu.hust.g8.wms.pd.danhmuc;

import java.time.LocalDateTime;

public class TheKho {
    private Long maTheKho;
    private String maKho;
    private String maVt;
    private String loaiGiaoDich;
    private int soLuongPhatSinh;
    private int tonSauGiaoDich;
    private String maChungTu;
    private LocalDateTime thoiDiem;

    public TheKho() {
    }

    public TheKho(Long maTheKho, String maKho, String maVt, String loaiGiaoDich, int soLuongPhatSinh, int tonSauGiaoDich, String maChungTu, LocalDateTime thoiDiem) {
        this.maTheKho = maTheKho;
        this.maKho = maKho;
        this.maVt = maVt;
        this.loaiGiaoDich = loaiGiaoDich;
        this.soLuongPhatSinh = soLuongPhatSinh;
        this.tonSauGiaoDich = tonSauGiaoDich;
        this.maChungTu = maChungTu;
        this.thoiDiem = thoiDiem;
    }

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

    public String getMaVt() {
        return maVt;
    }

    public void setMaVt(String maVt) {
        this.maVt = maVt;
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
