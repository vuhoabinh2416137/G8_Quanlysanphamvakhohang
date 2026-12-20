package vn.edu.hust.g8.wms.pd.common;

import org.springframework.stereotype.Component;
import vn.edu.hust.g8.wms.pa.security.SecurityUtils;
import vn.edu.hust.g8.wms.pd.quantri.AuditLogRecorder;

/**
 * GoF Observer Pattern: Tự động ghi nhận nhật ký kiểm toán khi tồn kho biến động.
 */
@Component
public class AuditLogObserver implements TonKhoObserver {

    private final AuditLogRecorder auditLogRecorder;

    public AuditLogObserver(AuditLogRecorder auditLogRecorder) {
        this.auditLogRecorder = auditLogRecorder;
    }

    @Override
    public void onTonKhoChanged(TonKhoEvent event) {
        if (event == null) {
            return;
        }
        String actor = event.getNguoiThucHien() != null && !event.getNguoiThucHien().isBlank()
                ? event.getNguoiThucHien()
                : SecurityUtils.getCurrentUsername();
        String doiTuong = String.format("ton_kho:%s/%s (%s) -> thucTe=%d, giuCho=%d",
                event.getMaKho(),
                event.getMaVt(),
                event.getMaChungTu(),
                event.getSoLuongThucTe(),
                event.getSoLuongDaGiuCho());
        auditLogRecorder.record(actor, "STOCK_" + event.getLoaiGiaoDich(), doiTuong, SecurityUtils.getClientIp());
    }
}
