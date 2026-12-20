package vn.edu.hust.g8.wms.pd.danhmuc;

/**
 * Hợp đồng nghiệp vụ quản lý tồn kho, giữ chỗ và khóa kiểm kê dùng chung giữa các phân hệ.
 */
public interface TonKhoService {

    int layTonKhaDung(String maKho, String maVt);

    void giuCho(String maKho, String maVt, int soLuong, String maChungTu, String nguoiThucHien);

    void giaiPhongGiuCho(String maKho, String maVt, int soLuong, String maChungTu, String nguoiThucHien);

    int congTonKho(
            String maKho,
            String maVt,
            int soLuong,
            String loaiGiaoDich,
            String maChungTu,
            String nguoiThucHien,
            boolean bypassLock
    );

    int truTonKho(
            String maKho,
            String maVt,
            int soLuong,
            boolean giaiPhongGiuCho,
            String loaiGiaoDich,
            String maChungTu,
            String nguoiThucHien,
            boolean bypassLock
    );

    void khoaKhoKiemKe(String maKho, boolean locked, String nguoiThucHien);

    boolean isKhoLocked(String maKho);
}
