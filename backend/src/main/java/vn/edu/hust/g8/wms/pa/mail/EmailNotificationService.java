package vn.edu.hust.g8.wms.pa.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import vn.edu.hust.g8.wms.pa.config.WmsProperties;

/**
 * Dịch vụ gửi thông báo Email (SMTP TLS :587).
 * Tuân thủ UC04 Exception Flow E3: nếu SMTP tắt hoặc gặp sự cố, ghi log cảnh báo và trả về bình thường
 * để không làm gián đoạn giao dịch phê duyệt/vận hành kho.
 */
@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;
    private final WmsProperties wmsProperties;

    public EmailNotificationService(ObjectProvider<JavaMailSender> mailSenderProvider, WmsProperties wmsProperties) {
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.wmsProperties = wmsProperties;
    }

    public void sendNotification(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            log.debug("Bỏ qua gửi email vì địa chỉ người nhận trống (subject={})", subject);
            return;
        }
        if (!wmsProperties.getMail().isEnabled() || mailSender == null) {
            log.info("[MAIL-DISABLED] Mô phỏng gửi email tới={} | tiêu đề={}", to, subject);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(wmsProperties.getMail().getFrom());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body != null ? body : "");
            mailSender.send(message);
            log.info("Đã gửi email thành công tới={} | tiêu đề={}", to, subject);
        } catch (Exception ex) {
            // UC04 E3: Không ném ngoại lệ làm rollback giao dịch nghiệp vụ
            log.warn("Không thể gửi email tới={} (tiêu đề={}): {}", to, subject, ex.getMessage());
        }
    }

    public void sendAllocationDecisionEmail(String to, String maYeuCau, String quyetDinh, String ghiChu) {
        String subject = "[G8 WMS] Kết quả thẩm định yêu cầu cấp phát " + maYeuCau;
        String body = String.format(
                "Yêu cầu cấp phát %s đã được xử lý với quyết định: %s.%nGhi chú: %s",
                maYeuCau,
                quyetDinh,
                ghiChu != null ? ghiChu : "(Không có)"
        );
        sendNotification(to, subject, body);
    }

    public void sendNewAllocationRequestEmail(String to, String maYeuCau, String maPhongBan, String mucDich) {
        String subject = "[G8 WMS] Yêu cầu cấp phát mới chờ duyệt: " + maYeuCau;
        String body = String.format(
                "Phòng ban %s vừa gửi yêu cầu cấp phát %s chờ thẩm định.%nMục đích: %s",
                maPhongBan,
                maYeuCau,
                mucDich != null ? mucDich : "(Không có)"
        );
        sendNotification(to, subject, body);
    }
}
