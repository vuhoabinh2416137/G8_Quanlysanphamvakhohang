package vn.edu.hust.g8.wms.pd.capphat;

import vn.edu.hust.g8.wms.pd.common.TrangThaiYeuCau;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class YeuCauCapPhat {
    private String maYeuCau;
    private String maPhongBan;
    private String tenPhongBan;
    private String maNvYeuCau;
    private String tenNvYeuCau;
    private String maKhoDuyet;
    private String canhBaoHanMuc;
    private LocalDateTime ngayYeuCau;
    private LocalDate ngayMongMuonNhan;
    private String mucDichSuDung;
    private String lyDoTuChoi;
    private TrangThaiYeuCau trangThai;
    private List<ChiTietYeuCau> chiTiet;
    private List<LichSuPheDuyet> lichSuPheDuyet;

    public YeuCauCapPhat() {
    }

    public String getMaYeuCau() {
        return maYeuCau;
    }

    public void setMaYeuCau(String maYeuCau) {
        this.maYeuCau = maYeuCau;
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

    public String getMaNvYeuCau() {
        return maNvYeuCau;
    }

    public void setMaNvYeuCau(String maNvYeuCau) {
        this.maNvYeuCau = maNvYeuCau;
    }

    public String getTenNvYeuCau() {
        return tenNvYeuCau;
    }

    public void setTenNvYeuCau(String tenNvYeuCau) {
        this.tenNvYeuCau = tenNvYeuCau;
    }

    public String getMaKhoDuyet() {
        return maKhoDuyet;
    }

    public void setMaKhoDuyet(String maKhoDuyet) {
        this.maKhoDuyet = maKhoDuyet;
    }

    public String getCanhBaoHanMuc() {
        return canhBaoHanMuc;
    }

    public void setCanhBaoHanMuc(String canhBaoHanMuc) {
        this.canhBaoHanMuc = canhBaoHanMuc;
    }

    public LocalDateTime getNgayYeuCau() {
        return ngayYeuCau;
    }

    public void setNgayYeuCau(LocalDateTime ngayYeuCau) {
        this.ngayYeuCau = ngayYeuCau;
    }

    public LocalDate getNgayMongMuonNhan() {
        return ngayMongMuonNhan;
    }

    public void setNgayMongMuonNhan(LocalDate ngayMongMuonNhan) {
        this.ngayMongMuonNhan = ngayMongMuonNhan;
    }

    public String getMucDichSuDung() {
        return mucDichSuDung;
    }

    public void setMucDichSuDung(String mucDichSuDung) {
        this.mucDichSuDung = mucDichSuDung;
    }

    public String getLyDoTuChoi() {
        return lyDoTuChoi;
    }

    public void setLyDoTuChoi(String lyDoTuChoi) {
        this.lyDoTuChoi = lyDoTuChoi;
    }

    public TrangThaiYeuCau getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiYeuCau trangThai) {
        this.trangThai = trangThai;
    }

    public List<ChiTietYeuCau> getChiTiet() {
        return chiTiet;
    }

    public void setChiTiet(List<ChiTietYeuCau> chiTiet) {
        this.chiTiet = chiTiet;
    }

    public List<LichSuPheDuyet> getLichSuPheDuyet() {
        return lichSuPheDuyet;
    }

    public void setLichSuPheDuyet(List<LichSuPheDuyet> lichSuPheDuyet) {
        this.lichSuPheDuyet = lichSuPheDuyet;
    }
}
