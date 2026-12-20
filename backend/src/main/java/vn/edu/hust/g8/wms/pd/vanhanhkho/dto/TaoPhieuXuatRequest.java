package vn.edu.hust.g8.wms.pd.vanhanhkho.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class TaoPhieuXuatRequest {

    @NotBlank(message = "Mã kho xuất không được để trống")
    private String maKho;

    private String maYeuCau;
    private String maKhoNhan;
    private String maPhongBanNhan;

    @NotBlank(message = "Lý do xuất kho không được để trống")
    private String lyDoXuat;

    private Boolean xacNhanHaiBen;
    private String ghiChu;

    @NotEmpty(message = "Phiếu xuất phải có ít nhất 1 dòng vật tư")
    @Valid
    private List<MucXuatRequest> items;

    public String getMaKho() {
        return maKho;
    }

    public void setMaKho(String maKho) {
        this.maKho = maKho;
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

    public String getMaPhongBanNhan() {
        return maPhongBanNhan;
    }

    public void setMaPhongBanNhan(String maPhongBanNhan) {
        this.maPhongBanNhan = maPhongBanNhan;
    }

    public String getLyDoXuat() {
        return lyDoXuat;
    }

    public void setLyDoXuat(String lyDoXuat) {
        this.lyDoXuat = lyDoXuat;
    }

    public Boolean getXacNhanHaiBen() {
        return xacNhanHaiBen;
    }

    public void setXacNhanHaiBen(Boolean xacNhanHaiBen) {
        this.xacNhanHaiBen = xacNhanHaiBen;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    public List<MucXuatRequest> getItems() {
        return items;
    }

    public void setItems(List<MucXuatRequest> items) {
        this.items = items;
    }

    public static class MucXuatRequest {

        @NotBlank(message = "Mã vật tư không được để trống")
        private String maVt;

        private String maViTri;
        private Integer soLuongDuyet;
        private int soLuongThucXuat;
        private String ghiChu;

        public String getMaVt() {
            return maVt;
        }

        public void setMaVt(String maVt) {
            this.maVt = maVt;
        }

        public String getMaViTri() {
            return maViTri;
        }

        public void setMaViTri(String maViTri) {
            this.maViTri = maViTri;
        }

        public Integer getSoLuongDuyet() {
            return soLuongDuyet;
        }

        public void setSoLuongDuyet(Integer soLuongDuyet) {
            this.soLuongDuyet = soLuongDuyet;
        }

        public int getSoLuongThucXuat() {
            return soLuongThucXuat;
        }

        public void setSoLuongThucXuat(int soLuongThucXuat) {
            this.soLuongThucXuat = soLuongThucXuat;
        }

        public String getGhiChu() {
            return ghiChu;
        }

        public void setGhiChu(String ghiChu) {
            this.ghiChu = ghiChu;
        }
    }
}
