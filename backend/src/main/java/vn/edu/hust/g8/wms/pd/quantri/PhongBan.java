package vn.edu.hust.g8.wms.pd.quantri;

import java.math.BigDecimal;

public class PhongBan {
    private String maPhongBan;
    private String tenPhongBan;
    private String dienThoai;
    private String diaDiem;
    private BigDecimal hanMucKy;
    private String trangThai;

    public PhongBan() {
    }

    public PhongBan(String maPhongBan, String tenPhongBan, String dienThoai, String diaDiem, BigDecimal hanMucKy, String trangThai) {
        this.maPhongBan = maPhongBan;
        this.tenPhongBan = tenPhongBan;
        this.dienThoai = dienThoai;
        this.diaDiem = diaDiem;
        this.hanMucKy = hanMucKy;
        this.trangThai = trangThai;
    }

    public String getMaPhongBan() {
        return maPhongBan;
    }

    public void setMaPhongBan(String maPhongBan) {
        this.maPhongBan = maPhongBan;
    }

    public String getTenPhongBan() {
        return tenPhongBan;
    }

    public void setTenPhongBan(String tenPhongBan) {
        this.tenPhongBan = tenPhongBan;
    }

    public String getDienThoai() {
        return dienThoai;
    }

    public void setDienThoai(String dienThoai) {
        this.dienThoai = dienThoai;
    }

    public String getDiaDiem() {
        return diaDiem;
    }

    public void setDiaDiem(String diaDiem) {
        this.diaDiem = diaDiem;
    }

    public BigDecimal getHanMucKy() {
        return hanMucKy;
    }

    public void setHanMucKy(BigDecimal hanMucKy) {
        this.hanMucKy = hanMucKy;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }
}
