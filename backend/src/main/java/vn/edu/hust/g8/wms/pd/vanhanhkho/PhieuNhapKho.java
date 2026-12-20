package vn.edu.hust.g8.wms.pd.vanhanhkho;

import vn.edu.hust.g8.wms.pd.common.PhieuKho;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Thực thể Phiếu nhập kho nội bộ (UC05 & phiếu cân bằng kiểm kê thừa UC07).
 */
public class PhieuNhapKho extends PhieuKho {

    private String tenKho;
    private String maKhoNguon;
    private String tenKhoNguon;
    private String tenNvNhap;
    private String lyDoNhap;
    private List<MucNhapKho> items = new ArrayList<>();

    public PhieuNhapKho() {
    }

    @Override
    public String getLoaiPhieu() {
        return "NHAP_KHO";
    }

    public String getMaPhieuNhap() {
        return maPhieu;
    }

    public void setMaPhieuNhap(String maPhieuNhap) {
        this.maPhieu = maPhieuNhap;
    }

    public String getMaNvNhap() {
        return maNvThucHien;
    }

    public void setMaNvNhap(String maNvNhap) {
        this.maNvThucHien = maNvNhap;
    }

    public LocalDateTime getNgayNhap() {
        return ngayLap;
    }

    public void setNgayNhap(LocalDateTime ngayNhap) {
        this.ngayLap = ngayNhap;
    }

    public String getTenKho() {
        return tenKho;
    }

    public void setTenKho(String tenKho) {
        this.tenKho = tenKho;
    }

    public String getMaKhoNguon() {
        return maKhoNguon;
    }

    public void setMaKhoNguon(String maKhoNguon) {
        this.maKhoNguon = maKhoNguon;
    }

    public String getTenKhoNguon() {
        return tenKhoNguon;
    }

    public void setTenKhoNguon(String tenKhoNguon) {
        this.tenKhoNguon = tenKhoNguon;
    }

    public String getTenNvNhap() {
        return tenNvNhap;
    }

    public void setTenNvNhap(String tenNvNhap) {
        this.tenNvNhap = tenNvNhap;
    }

    public String getLyDoNhap() {
        return lyDoNhap;
    }

    public void setLyDoNhap(String lyDoNhap) {
        this.lyDoNhap = lyDoNhap;
    }

    public List<MucNhapKho> getItems() {
        return items;
    }

    public void setItems(List<MucNhapKho> items) {
        this.items = items != null ? items : new ArrayList<>();
    }
}
