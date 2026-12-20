package vn.edu.hust.g8.wms.pd.quantri;

import java.time.LocalDateTime;

public class NhatKyKiemToan {
    private Long maLog;
    private String maThamChieu;
    private String tenDangNhap;
    private String hanhDong;
    private String doiTuong;
    private String diaChiIp;
    private LocalDateTime thoiDiem;

    public NhatKyKiemToan() {
    }

    public NhatKyKiemToan(Long maLog, String maThamChieu, String tenDangNhap, String hanhDong, String doiTuong, String diaChiIp, LocalDateTime thoiDiem) {
        this.maLog = maLog;
        this.maThamChieu = maThamChieu;
        this.tenDangNhap = tenDangNhap;
        this.hanhDong = hanhDong;
        this.doiTuong = doiTuong;
        this.diaChiIp = diaChiIp;
        this.thoiDiem = thoiDiem;
    }

    public Long getMaLog() {
        return maLog;
    }

    public void setMaLog(Long maLog) {
        this.maLog = maLog;
    }

    public String getMaThamChieu() {
        return maThamChieu;
    }

    public void setMaThamChieu(String maThamChieu) {
        this.maThamChieu = maThamChieu;
    }

    public String getTenDangNhap() {
        return tenDangNhap;
    }

    public void setTenDangNhap(String tenDangNhap) {
        this.tenDangNhap = tenDangNhap;
    }

    public String getHanhDong() {
        return hanhDong;
    }

    public void setHanhDong(String hanhDong) {
        this.hanhDong = hanhDong;
    }

    public String getDoiTuong() {
        return doiTuong;
    }

    public void setDoiTuong(String doiTuong) {
        this.doiTuong = doiTuong;
    }

    public String getDiaChiIp() {
        return diaChiIp;
    }

    public void setDiaChiIp(String diaChiIp) {
        this.diaChiIp = diaChiIp;
    }

    public LocalDateTime getThoiDiem() {
        return thoiDiem;
    }

    public void setThoiDiem(LocalDateTime thoiDiem) {
        this.thoiDiem = thoiDiem;
    }
}
