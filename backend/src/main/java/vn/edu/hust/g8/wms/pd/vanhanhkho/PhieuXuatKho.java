package vn.edu.hust.g8.wms.pd.vanhanhkho;

import vn.edu.hust.g8.wms.pd.common.PhieuKho;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Thực thể Phiếu xuất kho nội bộ (UC06 & phiếu cân bằng kiểm kê thiếu UC07).
 */
public class PhieuXuatKho extends PhieuKho {

    private String tenKho;
    private String maYeuCau;
    private String maKhoNhan;
    private String tenKhoNhan;
    private String maPhongBanNhan;
    private String tenPhongBanNhan;
    private String tenNvXuat;
    private String lyDoXuat;
    private String maBbbg;
    private LocalDateTime thoiGianKyNhan;
    private boolean xacNhanHaiBen;
    private List<MucXuatKho> items = new ArrayList<>();

    public PhieuXuatKho() {
    }

    @Override
    public String getLoaiPhieu() {
        return "XUAT_KHO";
    }

    public String getMaPhieuXuat() {
        return maPhieu;
    }

    public void setMaPhieuXuat(String maPhieuXuat) {
        this.maPhieu = maPhieuXuat;
    }

    public String getMaNvXuat() {
        return maNvThucHien;
    }

    public void setMaNvXuat(String maNvXuat) {
        this.maNvThucHien = maNvXuat;
    }

    public LocalDateTime getNgayXuat() {
        return ngayLap;
    }

    public void setNgayXuat(LocalDateTime ngayXuat) {
        this.ngayLap = ngayXuat;
    }

    public String getTenKho() {
        return tenKho;
    }

    public void setTenKho(String tenKho) {
        this.tenKho = tenKho;
    }

    public String getMaYeuCau() {
        return maYeuCau;
    }

    public void setMaYeuCau(String maYeuCau) {
        this.maYeuCau = maYeuCau;
    }

    public String getMaKhoNhan() {
        return maKhoNhan;
    }

    public void setMaKhoNhan(String maKhoNhan) {
        this.maKhoNhan = maKhoNhan;
    }

    public String getTenKhoNhan() {
        return tenKhoNhan;
    }

    public void setTenKhoNhan(String tenKhoNhan) {
        this.tenKhoNhan = tenKhoNhan;
    }

    public String getMaPhongBanNhan() {
        return maPhongBanNhan;
    }

    public void setMaPhongBanNhan(String maPhongBanNhan) {
        this.maPhongBanNhan = maPhongBanNhan;
    }

    public String getTenPhongBanNhan() {
        return tenPhongBanNhan;
    }

    public void setTenPhongBanNhan(String tenPhongBanNhan) {
        this.tenPhongBanNhan = tenPhongBanNhan;
    }

    public String getTenNvXuat() {
        return tenNvXuat;
    }

    public void setTenNvXuat(String tenNvXuat) {
        this.tenNvXuat = tenNvXuat;
    }

    public String getLyDoXuat() {
        return lyDoXuat;
    }

    public void setLyDoXuat(String lyDoXuat) {
        this.lyDoXuat = lyDoXuat;
    }

    public String getMaBbbg() {
        return maBbbg;
    }

    public void setMaBbbg(String maBbbg) {
        this.maBbbg = maBbbg;
    }

    public LocalDateTime getThoiGianKyNhan() {
        return thoiGianKyNhan;
    }

    public void setThoiGianKyNhan(LocalDateTime thoiGianKyNhan) {
        this.thoiGianKyNhan = thoiGianKyNhan;
    }

    public boolean isXacNhanHaiBen() {
        return xacNhanHaiBen;
    }

    public void setXacNhanHaiBen(boolean xacNhanHaiBen) {
        this.xacNhanHaiBen = xacNhanHaiBen;
    }

    public List<MucXuatKho> getItems() {
        return items;
    }

    public void setItems(List<MucXuatKho> items) {
        this.items = items != null ? items : new ArrayList<>();
    }
}
