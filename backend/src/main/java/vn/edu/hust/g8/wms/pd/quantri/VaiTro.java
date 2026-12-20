package vn.edu.hust.g8.wms.pd.quantri;

import java.util.List;

public class VaiTro {
    private String maVaiTro;
    private String tenVaiTro;
    private String moTa;
    private List<Quyen> permissions;

    public VaiTro() {
    }

    public VaiTro(String maVaiTro, String tenVaiTro, String moTa) {
        this.maVaiTro = maVaiTro;
        this.tenVaiTro = tenVaiTro;
        this.moTa = moTa;
    }

    public String getMaVaiTro() {
        return maVaiTro;
    }

    public void setMaVaiTro(String maVaiTro) {
        this.maVaiTro = maVaiTro;
    }

    public String getTenVaiTro() {
        return tenVaiTro;
    }

    public void setTenVaiTro(String tenVaiTro) {
        this.tenVaiTro = tenVaiTro;
    }

    public String getMoTa() {
        return moTa;
    }

    public void setMoTa(String moTa) {
        this.moTa = moTa;
    }

    public List<Quyen> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<Quyen> permissions) {
        this.permissions = permissions;
    }
}
