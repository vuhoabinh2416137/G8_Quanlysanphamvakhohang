package vn.edu.hust.g8.wms.pd.danhmuc;

public class ViTriKho {
    private String maViTri;
    private String maKho;
    private String dayKe;
    private String ke;
    private String tang;
    private String oKe;

    public ViTriKho() {
    }

    public ViTriKho(String maViTri, String maKho, String dayKe, String ke, String tang, String oKe) {
        this.maViTri = maViTri;
        this.maKho = maKho;
        this.dayKe = dayKe;
        this.ke = ke;
        this.tang = tang;
        this.oKe = oKe;
    }

    public String getMaViTri() {
        return maViTri;
    }

    public void setMaViTri(String maViTri) {
        this.maViTri = maViTri;
    }

    public String getMaKho() {
        return maKho;
    }

    public void setMaKho(String maKho) {
        this.maKho = maKho;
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
