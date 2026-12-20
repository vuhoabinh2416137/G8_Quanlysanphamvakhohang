package vn.edu.hust.g8.wms.pd.kiemkebaocao;

public class MucKiemKe {

    private Long id;
    private String maPhien;
    private String maVt;
    private String tenVt;
    private String donViTinh;
    private Integer soLuongSoSach;
    private Integer soLuongThucTe;
    private Integer chenhLech;
    private String loaiChenhLech;
    private String lyDoChenhLech;

    public MucKiemKe() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMaPhien() {
        return maPhien;
    }

    public void setMaPhien(String maPhien) {
        this.maPhien = maPhien;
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

    public Integer getSoLuongSoSach() {
        return soLuongSoSach;
    }

    public void setSoLuongSoSach(Integer soLuongSoSach) {
        this.soLuongSoSach = soLuongSoSach;
    }

    public Integer getSoLuongThucTe() {
        return soLuongThucTe;
    }

    public void setSoLuongThucTe(Integer soLuongThucTe) {
        this.soLuongThucTe = soLuongThucTe;
    }

    public Integer getChenhLech() {
        return chenhLech;
    }

    public void setChenhLech(Integer chenhLech) {
        this.chenhLech = chenhLech;
    }

    public String getLoaiChenhLech() {
        return loaiChenhLech;
    }

    public void setLoaiChenhLech(String loaiChenhLech) {
        this.loaiChenhLech = loaiChenhLech;
    }

    public String getLyDoChenhLech() {
        return lyDoChenhLech;
    }

    public void setLyDoChenhLech(String lyDoChenhLech) {
        this.lyDoChenhLech = lyDoChenhLech;
    }
}
