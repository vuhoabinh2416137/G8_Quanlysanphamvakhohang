package vn.edu.hust.g8.wms.pd.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import vn.edu.hust.g8.wms.pa.mail.EmailNotificationService;

/**
 * GoF Observer Pattern: Gửi cảnh báo tồn kho thấp khi số lượng thực tế <= ngưỡng tối thiểu.
 */
@Component
public class LowStockAlertObserver implements TonKhoObserver {

    private static final Logger log = LoggerFactory.getLogger(LowStockAlertObserver.class);
    private static final String DEFAULT_ALERT_EMAIL = "hieupd.qlk@organization.vn";

    private final EmailNotificationService emailNotificationService;

    public LowStockAlertObserver(EmailNotificationService emailNotificationService) {
        this.emailNotificationService = emailNotificationService;
    }

    @Override
    public void onTonKhoChanged(TonKhoEvent event) {
        if (event != null && event.isLowStock()) {
            log.warn("[LOW-STOCK-ALERT] Kho={} | Vật tư={} | Thực tế={} <= Ngưỡng tối thiểu={}",
                    event.getMaKho(), event.getMaVt(), event.getSoLuongThucTe(), event.getNguongToiThieu());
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
            emailNotificationService.sendNotification(DEFAULT_ALERT_EMAIL, subject, body);
        }
    }
}
