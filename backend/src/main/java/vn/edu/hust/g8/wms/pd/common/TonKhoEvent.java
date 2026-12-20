package vn.edu.hust.g8.wms.pd.common;

import java.time.LocalDateTime;

/**
 * Sự kiện biến động tồn kho phát ra cho các Observer (GoF Observer Pattern).
 */
public class TonKhoEvent {

    private final String maKho;
    private final String maVt;
    private final String loaiGiaoDich;
    private final int soLuongThucTe;
    private final int soLuongDaGiuCho;
    private final int nguongToiThieu;
    private final int nguongToiDa;
    private final String maChungTu;
    private final String nguoiThucHien;
    private final LocalDateTime thoiDiem;

    public TonKhoEvent(
            String maKho,
            String maVt,
            String loaiGiaoDich,
            int soLuongThucTe,
            int soLuongDaGiuCho,
            int nguongToiThieu,
            int nguongToiDa,
            String maChungTu,
            String nguoiThucHien
    ) {
        this.maKho = maKho;
        this.maVt = maVt;
        this.loaiGiaoDich = loaiGiaoDich;
        this.soLuongThucTe = soLuongThucTe;
        this.soLuongDaGiuCho = soLuongDaGiuCho;
        this.nguongToiThieu = nguongToiThieu;
        this.nguongToiDa = nguongToiDa;
        this.maChungTu = maChungTu;
        this.nguoiThucHien = nguoiThucHien;
        this.thoiDiem = LocalDateTime.now();
    }

    public String getMaKho() {
        return maKho;
    }

    public String getMaVt() {
        return maVt;
    }

    public String getLoaiGiaoDich() {
        return loaiGiaoDich;
    }

    public int getSoLuongThucTe() {
        return soLuongThucTe;
    }

    public int getSoLuongDaGiuCho() {
        return soLuongDaGiuCho;
    }

    public int getSoLuongKhaDung() {
        return soLuongThucTe - soLuongDaGiuCho;
    }

    public int getNguongToiThieu() {
        return nguongToiThieu;
    }

    public int getNguongToiDa() {
        return nguongToiDa;
    }

    public boolean isLowStock() {
        return soLuongThucTe <= nguongToiThieu;
    }

    public String getMaChungTu() {
        return maChungTu;
    }

    public String getNguoiThucHien() {
        return nguoiThucHien;
    }

    public LocalDateTime getThoiDiem() {
        return thoiDiem;
    }
}
