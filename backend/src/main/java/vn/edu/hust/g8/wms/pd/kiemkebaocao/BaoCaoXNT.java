package vn.edu.hust.g8.wms.pd.kiemkebaocao;

import java.time.LocalDate;

/**
 * Thực thể Báo cáo Xuất - Nhập - Tồn (đọc từ SQL View v_bao_cao_xnt).
 */
public class BaoCaoXNT {

    private String maKho;
    private String tenKho;
    private String maVt;
    private String tenVt;
    private String donViTinh;
    private LocalDate kyBaoCao;
    private int tongTonDau;
    private int tongNhap;
    private int tongXuat;
    private int tongTonCuoi;

    public BaoCaoXNT() {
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

    public LocalDate getKyBaoCao() {
        return kyBaoCao;
    }

    public void setKyBaoCao(LocalDate kyBaoCao) {
        this.kyBaoCao = kyBaoCao;
    }

    public int getTongTonDau() {
        return tongTonDau;
    }

    public void setTongTonDau(int tongTonDau) {
        this.tongTonDau = tongTonDau;
    }

    public int getTongNhap() {
        return tongNhap;
    }

    public void setTongNhap(int tongNhap) {
        this.tongNhap = tongNhap;
    }

    public int getTongXuat() {
        return tongXuat;
    }

    public void setTongXuat(int tongXuat) {
        this.tongXuat = tongXuat;
    }

    public int getTongTonCuoi() {
        return tongTonCuoi;
    }

    public void setTongTonCuoi(int tongTonCuoi) {
        this.tongTonCuoi = tongTonCuoi;
    }
}
