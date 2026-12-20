package vn.edu.hust.g8.wms.pd.vanhanhkho;

public class MucXuatKho {

    private Long id;
    private String maPhieuXuat;
    private String maVt;
    private String tenVt;
    private String donViTinh;
    private String maViTri;
    private int soLuongDuyet;
    private int soLuongThucXuat;
    private String ghiChu;

    public MucXuatKho() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMaPhieuXuat() {
        return maPhieuXuat;
    }

    public void setMaPhieuXuat(String maPhieuXuat) {
        this.maPhieuXuat = maPhieuXuat;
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

    public String getMaViTri() {
        return maViTri;
    }

    public void setMaViTri(String maViTri) {
        this.maViTri = maViTri;
    }

    public int getSoLuongDuyet() {
        return soLuongDuyet;
    }

    public void setSoLuongDuyet(int soLuongDuyet) {
        this.soLuongDuyet = soLuongDuyet;
    }

    public int getSoLuongThucXuat() {
        return soLuongThucXuat;
    }

    public void setSoLuongThucXuat(int soLuongThucXuat) {
        this.soLuongThucXuat = soLuongThucXuat;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}
