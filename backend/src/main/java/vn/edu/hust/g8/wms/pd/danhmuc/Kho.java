package vn.edu.hust.g8.wms.pd.danhmuc;

import java.util.List;

public class Kho {
    private String maKho;
    private String tenKho;
    private String diaChi;
    private String soDienThoai;
    private String maQuanLy;
    private List<ViTriKho> locations;

    public Kho() {
    }

    public Kho(String maKho, String tenKho, String diaChi, String soDienThoai, String maQuanLy) {
        this.maKho = maKho;
        this.tenKho = tenKho;
        this.diaChi = diaChi;
        this.soDienThoai = soDienThoai;
        this.maQuanLy = maQuanLy;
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

    public String getDiaChi() {
        return diaChi;
    }

    public void setDiaChi(String diaChi) {
        this.diaChi = diaChi;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    public String getMaQuanLy() {
        return maQuanLy;
    }

    public void setMaQuanLy(String maQuanLy) {
        this.maQuanLy = maQuanLy;
    }

    public List<ViTriKho> getLocations() {
        return locations;
    }

    public void setLocations(List<ViTriKho> locations) {
        this.locations = locations;
    }
}
