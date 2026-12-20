package vn.edu.hust.g8.wms.pd.quantri;

public class Quyen {
    private String maQuyen;
    private String tenQuyen;
    private String phanHe;

    public Quyen() {
    }

    public Quyen(String maQuyen, String tenQuyen, String phanHe) {
        this.maQuyen = maQuyen;
        this.tenQuyen = tenQuyen;
        this.phanHe = phanHe;
    }

    public String getMaQuyen() {
        return maQuyen;
    }

    public void setMaQuyen(String maQuyen) {
        this.maQuyen = maQuyen;
    }

    public String getTenQuyen() {
        return tenQuyen;
    }

    public void setTenQuyen(String tenQuyen) {
        this.tenQuyen = tenQuyen;
    }

    public String getPhanHe() {
        return phanHe;
    }

    public void setPhanHe(String phanHe) {
        this.phanHe = phanHe;
    }
}
