package vn.edu.hust.g8.wms.pd.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import vn.edu.hust.g8.wms.dm.dam.KhoDAM;
import vn.edu.hust.g8.wms.dm.dam.NhanVienDAM;
import vn.edu.hust.g8.wms.pa.mail.EmailNotificationService;
import vn.edu.hust.g8.wms.pd.danhmuc.Kho;
import vn.edu.hust.g8.wms.pd.quantri.NhanVien;

/**
 * GoF Observer Pattern: Gửi cảnh báo tồn kho thấp khi tồn giảm xuống <= ngưỡng tối thiểu.
 * Tra cứu động email của Quản lý kho từ bảng kho -> nhan_vien.
 */
@Component
public class LowStockAlertObserver implements TonKhoObserver {

    private static final Logger log = LoggerFactory.getLogger(LowStockAlertObserver.class);
    private static final String DEFAULT_ALERT_EMAIL = "hieupd.qlk@organization.vn";

    private final EmailNotificationService emailNotificationService;
    private final KhoDAM khoDAM;
    private final NhanVienDAM nhanVienDAM;

    public LowStockAlertObserver(
            EmailNotificationService emailNotificationService,
            KhoDAM khoDAM,
            NhanVienDAM nhanVienDAM
    ) {
        this.emailNotificationService = emailNotificationService;
        this.khoDAM = khoDAM;
        this.nhanVienDAM = nhanVienDAM;
    }

    @Override
    public void onTonKhoChanged(TonKhoEvent event) {
        if (event == null || !event.isLowStock()) {
            return;
        }
        String loaiGd = event.getLoaiGiaoDich();
        // Chỉ phát cảnh báo email khi giao dịch làm GIẢM tồn kho (tránh bắn cảnh báo thừa khi nhập kho)
        if (!"XUAT_KHO".equals(loaiGd) && !"KIEM_KE_THIEU".equals(loaiGd)) {
            return;
        }
        log.warn("[LOW-STOCK-ALERT] Kho={} | Vật tư={} | Thực tế={} <= Ngưỡng tối thiểu={}",
                event.getMaKho(), event.getMaVt(), event.getSoLuongThucTe(), event.getNguongToiThieu());
        String recipient = resolveManagerEmail(event.getMaKho());
        String subject = String.format("[G8 WMS] Cảnh báo tồn kho thấp: %s tại %s", event.getMaVt(), event.getMaKho());
        String body = String.format(
                "Vật tư %s tại kho %s hiện còn %d (khả dụng %d), dưới hoặc bằng ngưỡng tối thiểu %d. Chứng từ phát sinh: %s.",
                event.getMaVt(),
                event.getMaKho(),
                event.getSoLuongThucTe(),
                event.getSoLuongKhaDung(),
                event.getNguongToiThieu(),
                event.getMaChungTu()
        );
        emailNotificationService.sendNotification(recipient, subject, body);
    }

    private String resolveManagerEmail(String maKho) {
        return khoDAM.getById(maKho)
                .map(Kho::getMaQuanLy)
                .filter(id -> id != null && !id.isBlank())
                .flatMap(nhanVienDAM::getById)
                .map(NhanVien::getEmail)
                .filter(email -> email != null && !email.isBlank())
                .orElse(DEFAULT_ALERT_EMAIL);
    }
}
