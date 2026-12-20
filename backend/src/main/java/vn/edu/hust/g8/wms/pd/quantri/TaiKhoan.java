package vn.edu.hust.g8.wms.pd.quantri;

import vn.edu.hust.g8.wms.pd.common.TrangThaiTaiKhoan;

public class TaiKhoan {
    private String tenDangNhap;
    private String matKhauHash;
    private String maNv;
    private int soLanSai;
    private boolean batBuocDoiMk;
    private TrangThaiTaiKhoan trangThai;

    public TaiKhoan() {
    }

    public TaiKhoan(String tenDangNhap, String matKhauHash, String maNv, int soLanSai, boolean batBuocDoiMk, TrangThaiTaiKhoan trangThai) {
        this.tenDangNhap = tenDangNhap;
        this.matKhauHash = matKhauHash;
        this.maNv = maNv;
        this.soLanSai = soLanSai;
        this.batBuocDoiMk = batBuocDoiMk;
        this.trangThai = trangThai;
    }

    public String getTenDangNhap() {
        return tenDangNhap;
    }

    public void setTenDangNhap(String tenDangNhap) {
        this.tenDangNhap = tenDangNhap;
    }

    public String getMatKhauHash() {
        return matKhauHash;
    }

    public void setMatKhauHash(String matKhauHash) {
        this.matKhauHash = matKhauHash;
    }

    public String getMaNv() {
        return maNv;
    }

    public void setMaNv(String maNv) {
        this.maNv = maNv;
    }

    public int getSoLanSai() {
        return soLanSai;
    }

    public void setSoLanSai(int soLanSai) {
        this.soLanSai = soLanSai;
    }

    public boolean isBatBuocDoiMk() {
        return batBuocDoiMk;
    }

    public void setBatBuocDoiMk(boolean batBuocDoiMk) {
        this.batBuocDoiMk = batBuocDoiMk;
    }

    public TrangThaiTaiKhoan getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(TrangThaiTaiKhoan trangThai) {
        this.trangThai = trangThai;
    }
}
