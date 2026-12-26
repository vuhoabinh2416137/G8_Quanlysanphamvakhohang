package vn.edu.hust.g8.wms.pd.capphat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public final class CapPhatDtos {

    private CapPhatDtos() {
    }

    public static class CreateRequestBody {
        private String maPhongBan;
        @NotNull(message = "Ngày mong muốn nhận không được để trống")
        private LocalDate ngayMongMuonNhan;
        @NotBlank(message = "Mục đích sử dụng không được để trống")
        private String mucDichSuDung;
        private String giaiTrinhVuotHanMuc;
        private Boolean guiNgay;
        @NotEmpty(message = "Yêu cầu cấp phát phải có ít nhất 1 vật tư (INV-01)")
        @Valid
        private List<RequestItemLine> items;

        public String getMaPhongBan() {
            return maPhongBan;
        }

        public void setMaPhongBan(String maPhongBan) {
            this.maPhongBan = maPhongBan;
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

        public String getGiaiTrinhVuotHanMuc() {
            return giaiTrinhVuotHanMuc;
        }

        public void setGiaiTrinhVuotHanMuc(String giaiTrinhVuotHanMuc) {
            this.giaiTrinhVuotHanMuc = giaiTrinhVuotHanMuc;
        }

        public Boolean getGuiNgay() {
            return guiNgay;
        }

        public void setGuiNgay(Boolean guiNgay) {
            this.guiNgay = guiNgay;
        }

        public List<RequestItemLine> getItems() {
            return items;
        }

        public void setItems(List<RequestItemLine> items) {
            this.items = items;
        }
    }

    public static class RequestItemLine {
        @NotBlank(message = "Mã vật tư không được để trống")
        private String maVt;
        @NotNull(message = "Số lượng yêu cầu không được để trống")
        @Min(value = 1, message = "Số lượng yêu cầu phải lớn hơn 0 (BR34)")
        private Integer soLuongYeuCau;
        private String ghiChu;

        public String getMaVt() {
            return maVt;
        }

        public void setMaVt(String maVt) {
            this.maVt = maVt;
        }

        public Integer getSoLuongYeuCau() {
            return soLuongYeuCau;
        }

        public void setSoLuongYeuCau(Integer soLuongYeuCau) {
            this.soLuongYeuCau = soLuongYeuCau;
        }

        public String getGhiChu() {
            return ghiChu;
        }

        public void setGhiChu(String ghiChu) {
            this.ghiChu = ghiChu;
        }
    }

    public static class DecisionBody {
        private String maKho;
        @NotBlank(message = "Quyết định phê duyệt không được để trống")
        private String quyetDinh;
        private String lyDoTuChoi;
        private String ghiChu;
        private List<DecisionItemLine> items;

        public String getMaKho() {
            return maKho;
        }

        public void setMaKho(String maKho) {
            this.maKho = maKho;
        }

        public String getQuyetDinh() {
            return quyetDinh;
        }

        public void setQuyetDinh(String quyetDinh) {
            this.quyetDinh = quyetDinh;
        }

        public String getLyDoTuChoi() {
            return lyDoTuChoi;
        }

        public void setLyDoTuChoi(String lyDoTuChoi) {
            this.lyDoTuChoi = lyDoTuChoi;
        }

        public String getGhiChu() {
            return ghiChu;
        }

        public void setGhiChu(String ghiChu) {
            this.ghiChu = ghiChu;
        }

        public List<DecisionItemLine> getItems() {
            return items;
        }

        public void setItems(List<DecisionItemLine> items) {
            this.items = items;
        }
    }

    public static class DecisionItemLine {
        private String maVt;
        private Integer soLuongDuyet;

        public String getMaVt() {
            return maVt;
        }

        public void setMaVt(String maVt) {
            this.maVt = maVt;
        }

        public Integer getSoLuongDuyet() {
            return soLuongDuyet;
        }

        public void setSoLuongDuyet(Integer soLuongDuyet) {
            this.soLuongDuyet = soLuongDuyet;
        }
    }
}
