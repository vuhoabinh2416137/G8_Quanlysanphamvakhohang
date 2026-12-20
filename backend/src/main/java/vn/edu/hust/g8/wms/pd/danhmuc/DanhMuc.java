package vn.edu.hust.g8.wms.pd.danhmuc;

public class DanhMuc {
    private String maDanhMuc;
    private String tenDanhMuc;
    private String moTa;
    private String maDanhMucCha;
    private boolean hasChildren;

    public DanhMuc() {
    }

    public DanhMuc(String maDanhMuc, String tenDanhMuc, String moTa, String maDanhMucCha) {
        this.maDanhMuc = maDanhMuc;
        this.tenDanhMuc = tenDanhMuc;
        this.moTa = moTa;
        this.maDanhMucCha = maDanhMucCha;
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

    public boolean isHasChildren() {
        return hasChildren;
    }

    public void setHasChildren(boolean hasChildren) {
        this.hasChildren = hasChildren;
    }
}
