package vn.edu.hust.g8.wms.pd.capphat;

public class ChiTietYeuCau {
    private Long id;
    private String maYeuCau;
    private String maVt;
    private String tenVt;
    private String donViTinh;
    private int soLuongYeuCau;
    private int soLuongDuyet;
    private int tonKhaDung;
    private String ghiChu;

    public ChiTietYeuCau() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMaYeuCau() {
        return maYeuCau;
    }

    public void setMaYeuCau(String maYeuCau) {
        this.maYeuCau = maYeuCau;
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

    public int getSoLuongYeuCau() {
        return soLuongYeuCau;
    }

    public void setSoLuongYeuCau(int soLuongYeuCau) {
        this.soLuongYeuCau = soLuongYeuCau;
    }

    public int getSoLuongDuyet() {
        return soLuongDuyet;
    }

    public void setSoLuongDuyet(int soLuongDuyet) {
        this.soLuongDuyet = soLuongDuyet;
    }

    public int getTonKhaDung() {
        return tonKhaDung;
    }

    public void setTonKhaDung(int tonKhaDung) {
        this.tonKhaDung = tonKhaDung;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}
