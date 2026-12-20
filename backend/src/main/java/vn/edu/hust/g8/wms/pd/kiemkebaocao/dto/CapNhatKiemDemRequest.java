package vn.edu.hust.g8.wms.pd.kiemkebaocao.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class CapNhatKiemDemRequest {

    @NotEmpty(message = "Danh sách kiểm đếm không được rỗng")
    @Valid
    private List<MucKiemDemInput> items;

    public List<MucKiemDemInput> getItems() {
        return items;
    }

    public void setItems(List<MucKiemDemInput> items) {
        this.items = items;
    }

    public static class MucKiemDemInput {

        @NotBlank(message = "Mã vật tư không được để trống")
        private String maVt;

        private Integer soLuongThucTe;
        private String lyDoChenhLech;

        public String getMaVt() {
            return maVt;
        }

        public void setMaVt(String maVt) {
            this.maVt = maVt;
        }

        public Integer getSoLuongThucTe() {
            return soLuongThucTe;
        }

        public void setSoLuongThucTe(Integer soLuongThucTe) {
            this.soLuongThucTe = soLuongThucTe;
        }

        public String getLyDoChenhLech() {
            return lyDoChenhLech;
        }

        public void setLyDoChenhLech(String lyDoChenhLech) {
            this.lyDoChenhLech = lyDoChenhLech;
        }
    }
}
