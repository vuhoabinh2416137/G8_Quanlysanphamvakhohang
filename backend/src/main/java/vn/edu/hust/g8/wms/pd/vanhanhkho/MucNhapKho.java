package vn.edu.hust.g8.wms.pd.vanhanhkho;

public class MucNhapKho {

    private Long id;
    private String maPhieuNhap;
    private String maVt;
    private String tenVt;
    private String donViTinh;
    private String maViTri;
    private int soLuongGiao;
    private int soLuongThucNhan;
    private String ghiChu;

    public MucNhapKho() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMaPhieuNhap() {
        return maPhieuNhap;
    }

    public void setMaPhieuNhap(String maPhieuNhap) {
        this.maPhieuNhap = maPhieuNhap;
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

    public int getSoLuongGiao() {
        return soLuongGiao;
    }

    public void setSoLuongGiao(int soLuongGiao) {
        this.soLuongGiao = soLuongGiao;
    }

    public int getSoLuongThucNhan() {
        return soLuongThucNhan;
    }

    public void setSoLuongThucNhan(int soLuongThucNhan) {
        this.soLuongThucNhan = soLuongThucNhan;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }
}
