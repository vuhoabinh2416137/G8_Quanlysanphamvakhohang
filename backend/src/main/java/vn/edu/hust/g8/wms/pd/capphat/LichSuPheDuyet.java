package vn.edu.hust.g8.wms.pd.capphat;

import vn.edu.hust.g8.wms.pd.common.LoaiQuyetDinh;

import java.time.LocalDateTime;

public class LichSuPheDuyet {
    private Long maLichSu;
    private String maYeuCau;
    private String maNvDuyet;
    private String tenNvDuyet;
    private LoaiQuyetDinh quyetDinh;
    private String ghiChu;
    private LocalDateTime thoiDiem;

    public LichSuPheDuyet() {
    }

    public Long getMaLichSu() {
        return maLichSu;
    }

    public void setMaLichSu(Long maLichSu) {
        this.maLichSu = maLichSu;
    }

    public String getMaYeuCau() {
        return maYeuCau;
    }

    public void setMaYeuCau(String maYeuCau) {
        this.maYeuCau = maYeuCau;
    }

    public String getMaNvDuyet() {
        return maNvDuyet;
    }

    public void setMaNvDuyet(String maNvDuyet) {
        this.maNvDuyet = maNvDuyet;
    }

    public String getTenNvDuyet() {
        return tenNvDuyet;
    }

    public void setTenNvDuyet(String tenNvDuyet) {
        this.tenNvDuyet = tenNvDuyet;
    }

    public LoaiQuyetDinh getQuyetDinh() {
        return quyetDinh;
    }

    public void setQuyetDinh(LoaiQuyetDinh quyetDinh) {
        this.quyetDinh = quyetDinh;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    public LocalDateTime getThoiDiem() {
        return thoiDiem;
    }

    public void setThoiDiem(LocalDateTime thoiDiem) {
        this.thoiDiem = thoiDiem;
    }
}
