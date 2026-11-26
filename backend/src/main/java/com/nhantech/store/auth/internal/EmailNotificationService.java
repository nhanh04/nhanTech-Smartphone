package com.nhantech.store.auth.internal;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final boolean mailEnabled;
    private final int otpExpirationMinutes;

    EmailNotificationService(
        JavaMailSender mailSender,
        @Value("${app.mail.from:no-reply@nhantech.vn}") String fromAddress,
        @Value("${app.mail.enabled:true}") boolean mailEnabled,
        @Value("${app.otp.expiration-minutes:10}") int otpExpirationMinutes
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.mailEnabled = mailEnabled;
        this.otpExpirationMinutes = otpExpirationMinutes;
    }

    void sendOtpEmail(String toEmail, String fullName, String otpCode, OtpPurpose purpose) {
        String subject = purpose == OtpPurpose.EMAIL_VERIFICATION
            ? "[nhanTech] Mã xác minh tài khoản của bạn"
            : "[nhanTech] Mã đặt lại mật khẩu";

        String actionText = purpose == OtpPurpose.EMAIL_VERIFICATION
            ? "xác minh địa chỉ email đăng ký tài khoản"
            : "đặt lại mật khẩu đăng nhập";

        String html = """
            <div style="font-family:Arial,sans-serif;max-width:520px;margin:0 auto;padding:24px;border:1px solid #e2e8f0;border-radius:12px;">
              <h2 style="color:#1d4ed8;margin-top:0;">nhanTech — SmartTech AI Store</h2>
              <p>Xin chào <strong>%s</strong>,</p>
              <p>Đây là mã OTP gồm 6 chữ số để %s:</p>
              <div style="font-size:28px;font-weight:bold;letter-spacing:6px;text-align:center;padding:16px;background:#f1f5f9;border-radius:8px;color:#0f172a;">
                %s
              </div>
              <p style="color:#475569;font-size:14px;margin-top:16px;">
                Mã có hiệu lực trong <strong>%d phút</strong> và chỉ sử dụng được một lần.
                Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua email.
              </p>
            </div>
            """.formatted(escapeHtml(fullName), actionText, otpCode, otpExpirationMinutes);

        if (!mailEnabled) {
            log.debug("Mail sending disabled; prepared {} email for {}", purpose, toEmail);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
        } catch (MessagingException | RuntimeException ex) {
            log.error("Failed to send {} email to {}", purpose, toEmail, ex);
        }
    }

    private String escapeHtml(String text) {
        if (text == null) {
            return "bạn";
        }
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;");
    }
}
