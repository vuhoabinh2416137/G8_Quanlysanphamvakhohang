package vn.edu.hust.g8.wms.pd.quantri;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import vn.edu.hust.g8.wms.dm.dam.NhatKyKiemToanDAM;
import vn.edu.hust.g8.wms.dm.dam.TaiKhoanDAM;
import vn.edu.hust.g8.wms.foundation.IdGenerator;

@Service
public class AuditLogRecorderImpl implements AuditLogRecorder {

    private static final Logger log = LoggerFactory.getLogger(AuditLogRecorderImpl.class);

    private final NhatKyKiemToanDAM nhatKyKiemToanDAM;
    private final TaiKhoanDAM taiKhoanDAM;
    private final IdGenerator idGenerator;

    public AuditLogRecorderImpl(
            NhatKyKiemToanDAM nhatKyKiemToanDAM,
            TaiKhoanDAM taiKhoanDAM,
            IdGenerator idGenerator
    ) {
        this.nhatKyKiemToanDAM = nhatKyKiemToanDAM;
        this.taiKhoanDAM = taiKhoanDAM;
        this.idGenerator = idGenerator;
    }

    @Override
    public void record(String tenDangNhap, String hanhDong, String doiTuong, String diaChiIp) {
        try {
            String safeUsername = null;
            if (tenDangNhap != null && !tenDangNhap.isBlank() && taiKhoanDAM.existsByUsername(tenDangNhap)) {
                safeUsername = tenDangNhap;
            }
            String maThamChieu = idGenerator.nextCode("LOG", "nhat_ky_kiem_toan", "ma_tham_chieu");
            NhatKyKiemToan entry = new NhatKyKiemToan();
            entry.setMaThamChieu(maThamChieu);
            entry.setTenDangNhap(safeUsername);
            entry.setHanhDong(truncate(hanhDong != null ? hanhDong : "SYSTEM_EVENT", 100));
            entry.setDoiTuong(truncate(doiTuong, 150));
            entry.setDiaChiIp(truncate(diaChiIp != null ? diaChiIp : "127.0.0.1", 45));
            nhatKyKiemToanDAM.add(entry);
        } catch (Exception ex) {
            log.warn("Không thể ghi nhật ký kiểm toán ({} - {}): {}", tenDangNhap, hanhDong, ex.getMessage());
        }
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
