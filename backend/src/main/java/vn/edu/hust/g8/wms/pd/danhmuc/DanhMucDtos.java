package vn.edu.hust.g8.wms.pd.danhmuc;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import vn.edu.hust.g8.wms.pd.common.TrangThaiVT;

import java.util.List;

public final class DanhMucDtos {

    private DanhMucDtos() {
    }

    public static class CategoryRequest {
        private String maDanhMuc;
        @NotBlank(message = "Tên danh mục không được để trống")
        private String tenDanhMuc;
        private String moTa;
        private String maDanhMucCha;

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

        public String getMoTa() {
            return moTa;
        }

        public void setMoTa(String moTa) {
            this.moTa = moTa;
        }

        public String getMaDanhMucCha() {
            return maDanhMucCha;
        }

        public void setMaDanhMucCha(String maDanhMucCha) {
            this.maDanhMucCha = maDanhMucCha;
        }
    }

    public static class ItemRequest {
        private String maVt;
        @NotBlank(message = "Tên vật tư không được để trống")
        private String tenVt;
        @NotBlank(message = "Đơn vị tính không được để trống")
        private String donViTinh;
        private String quyCach;
        private String hinhAnhUrl;
        @NotBlank(message = "Mã danh mục không được để trống")
        private String maDanhMuc;
        private String trangThai;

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

        public String getTrangThai() {
            return trangThai;
        }

        public void setTrangThai(String trangThai) {
            this.trangThai = trangThai;
        }
    }

    public static class ItemStatusRequest {
        @NotBlank(message = "Trạng thái vật tư không được để trống")
        private String trangThai;

        public String getTrangThai() {
            return trangThai;
        }

        public void setTrangThai(String trangThai) {
            this.trangThai = trangThai;
        }
    }

    public static class ItemDetailResponse {
        private String maVt;
        private String tenVt;
        private String donViTinh;
        private String quyCach;
        private String hinhAnhUrl;
        private String maDanhMuc;
        private String tenDanhMuc;
        private TrangThaiVT trangThai;
        private List<TonKho> stocks;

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

        public List<TonKho> getStocks() {
            return stocks;
        }

        public void setStocks(List<TonKho> stocks) {
            this.stocks = stocks;
        }
    }

    public static class WarehouseRequest {
        private String maKho;
        @NotBlank(message = "Tên kho không được để trống")
        private String tenKho;
        @NotBlank(message = "Địa chỉ kho không được để trống")
        private String diaChi;
        private String soDienThoai;
        private String maQuanLy;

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

        public String getDiaChi() {
            return diaChi;
        }

        public void setDiaChi(String diaChi) {
            this.diaChi = diaChi;
        }

        public String getSoDienThoai() {
            return soDienThoai;
        }

        public void setSoDienThoai(String soDienThoai) {
            this.soDienThoai = soDienThoai;
        }

        public String getMaQuanLy() {
            return maQuanLy;
        }

        public void setMaQuanLy(String maQuanLy) {
            this.maQuanLy = maQuanLy;
        }
    }

    public static class LocationRequest {
        @NotBlank(message = "Mã vị trí không được để trống")
        private String maViTri;
        @NotBlank(message = "Dãy kệ không được để trống")
        private String dayKe;
        @NotBlank(message = "Kệ không được để trống")
        private String ke;
        @NotBlank(message = "Tầng không được để trống")
        private String tang;
        @NotBlank(message = "Ô kệ không được để trống")
        private String oKe;

        public String getMaViTri() {
            return maViTri;
        }

        public void setMaViTri(String maViTri) {
            this.maViTri = maViTri;
        }

        public String getDayKe() {
            return dayKe;
        }

        public void setDayKe(String dayKe) {
            this.dayKe = dayKe;
        }

        public String getKe() {
            return ke;
        }

        public void setKe(String ke) {
            this.ke = ke;
        }

        public String getTang() {
            return tang;
        }

        public void setTang(String tang) {
            this.tang = tang;
        }

        public String getOKe() {
            return oKe;
        }

        public void setOKe(String oKe) {
            this.oKe = oKe;
        }

        public String getoKe() {
            return oKe;
        }

        public void setoKe(String oKe) {
            this.oKe = oKe;
        }
    }

    public static class ThresholdRequest {
        @NotBlank(message = "Mã kho không được để trống")
        private String maKho;
        @NotBlank(message = "Mã vật tư không được để trống")
        private String maVt;
        @NotNull(message = "Ngưỡng tối thiểu không được để trống")
        @Min(value = 0, message = "Ngưỡng tối thiểu phải >= 0 (BR06/INV-04)")
        private Integer nguongToiThieu;
        @NotNull(message = "Ngưỡng tối đa không được để trống")
        private Integer nguongToiDa;

        public String getMaKho() {
            return maKho;
        }

        public void setMaKho(String maKho) {
            this.maKho = maKho;
        }

        public String getMaVt() {
            return maVt;
        }

        public void setMaVt(String maVt) {
            this.maVt = maVt;
        }

        public Integer getNguongToiThieu() {
            return nguongToiThieu;
        }

        public void setNguongToiThieu(Integer nguongToiThieu) {
            this.nguongToiThieu = nguongToiThieu;
        }

        public Integer getNguongToiDa() {
            return nguongToiDa;
        }

        public void setNguongToiDa(Integer nguongToiDa) {
            this.nguongToiDa = nguongToiDa;
        }
    }
}
