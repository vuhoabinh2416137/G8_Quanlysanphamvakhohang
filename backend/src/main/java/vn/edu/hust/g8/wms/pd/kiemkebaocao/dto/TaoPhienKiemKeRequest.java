package vn.edu.hust.g8.wms.pd.kiemkebaocao.dto;

import jakarta.validation.constraints.NotBlank;

public class TaoPhienKiemKeRequest {

    @NotBlank(message = "Mã kho kiểm kê không được để trống")
    private String maKho;

    private String thanhVienBanKk;
    private String phamVi;
    private Boolean batDauNgay;

    public String getMaKho() {
        return maKho;
    }

    public void setMaKho(String maKho) {
        this.maKho = maKho;
    }

    public String getThanhVienBanKk() {
        return thanhVienBanKk;
    }

    public void setThanhVienBanKk(String thanhVienBanKk) {
        this.thanhVienBanKk = thanhVienBanKk;
    }

    public String getPhamVi() {
        return phamVi;
    }

    public void setPhamVi(String phamVi) {
        this.phamVi = phamVi;
    }

    public Boolean getBatDauNgay() {
        return batDauNgay;
    }

    public void setBatDauNgay(Boolean batDauNgay) {
        this.batDauNgay = batDauNgay;
    }
}
