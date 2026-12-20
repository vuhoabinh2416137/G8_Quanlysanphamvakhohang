package vn.edu.hust.g8.wms.pd.quantri;

/**
 * Hợp đồng ghi nhật ký kiểm toán an toàn (nhat_ky_kiem_toan) dùng chung toàn hệ thống.
 */
public interface AuditLogRecorder {

    void record(String tenDangNhap, String hanhDong, String doiTuong, String diaChiIp);
}
