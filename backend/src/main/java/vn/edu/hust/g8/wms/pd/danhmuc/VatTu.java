package vn.edu.hust.g8.wms.pd.danhmuc;

import vn.edu.hust.g8.wms.pd.common.TrangThaiVT;

public class VatTu {
    private String maVt;
    private String tenVt;
    private String donViTinh;
    private String quyCach;
    private String hinhAnhUrl;
    private String maDanhMuc;
    private String tenDanhMuc;
    private TrangThaiVT trangThai;

    public VatTu() {
    }

    public VatTu(String maVt, String tenVt, String donViTinh, String quyCach, String hinhAnhUrl, String maDanhMuc, TrangThaiVT trangThai) {
        this.maVt = maVt;
        this.tenVt = tenVt;
        this.donViTinh = donViTinh;
        this.quyCach = quyCach;
        this.hinhAnhUrl = hinhAnhUrl;
        this.maDanhMuc = maDanhMuc;
        this.trangThai = trangThai;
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

    public String getQuyCach() {
        return quyCach;
    }

    public void setQuyCach(String quyCach) {
        this.quyCach = quyCach;
    }

    public String getHinhAnhUrl() {
        return hinhAnhUrl;
    }

    public void setHinhAnhUrl(String hinhAnhUrl) {
        this.hinhAnhUrl = hinhAnhUrl;
    }

    public String getMaDanhMuc() {
        return maDanhMuc;
    }

    public void setMaDanhMuc(String maDanhMuc) {
        this.maDanhMuc = maDanhMuc;
    }

    public String getTenDanhMuc() {
        return tenDanhMuc;
    }

    public void setTenDanhMuc(String tenDanhMuc) {
        this.tenDanhMuc = tenDanhMuc;
    }

    public TrangThaiVT getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiVT trangThai) {
        this.trangThai = trangThai;
    }
}
