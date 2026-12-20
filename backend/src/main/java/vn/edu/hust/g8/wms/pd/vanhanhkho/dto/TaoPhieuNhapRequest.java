package vn.edu.hust.g8.wms.pd.vanhanhkho.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class TaoPhieuNhapRequest {

    @NotBlank(message = "Mã kho nhập không được để trống")
    private String maKho;

    private String maKhoNguon;

    @NotBlank(message = "Lý do nhập kho không được để trống")
    private String lyDoNhap;

    private String ghiChu;

    @NotEmpty(message = "Phiếu nhập phải có ít nhất 1 dòng vật tư")
    @Valid
    private List<MucNhapRequest> items;

    public String getMaKho() {
        return maKho;
    }

    public void setMaKho(String maKho) {
        this.maKho = maKho;
    }

    public String getMaKhoNguon() {
        return maKhoNguon;
    }

    public void setMaKhoNguon(String maKhoNguon) {
        this.maKhoNguon = maKhoNguon;
    }

    public String getLyDoNhap() {
        return lyDoNhap;
    }

    public void setLyDoNhap(String lyDoNhap) {
        this.lyDoNhap = lyDoNhap;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    public List<MucNhapRequest> getItems() {
        return items;
    }

    public void setItems(List<MucNhapRequest> items) {
        this.items = items;
    }

    public static class MucNhapRequest {

        @NotBlank(message = "Mã vật tư không được để trống")
        private String maVt;

        private String maViTri;
        private int soLuongGiao;
        private int soLuongThucNhan;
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

        public int getSoLuongGiao() {
            return soLuongGiao;
        }

        public void setSoLuongGiao(int soLuongGiao) {
            this.soLuongGiao = soLuongGiao;
        }

        public int getSoLuongThucNhan() {
            return soLuongThucNhan;
        }

        public void setSoLuongThucNhan(int soLuongThucNhan) {
            this.soLuongThucNhan = soLuongThucNhan;
        }

        public String getGhiChu() {
            return ghiChu;
        }

        public void setGhiChu(String ghiChu) {
            this.ghiChu = ghiChu;
        }
    }
}
