package com.nhantech.store.order.internal;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.text.NumberFormat;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
class OrderEmailService {

    private static final Logger log = LoggerFactory.getLogger(OrderEmailService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final boolean mailEnabled;

    OrderEmailService(
        JavaMailSender mailSender,
        @Value("${app.mail.from:no-reply@nhantech.vn}") String fromAddress,
        @Value("${app.mail.enabled:true}") boolean mailEnabled
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.mailEnabled = mailEnabled;
    }

    void sendOrderConfirmation(String toEmail, OrderEntity order) {
        if (!mailEnabled || toEmail == null || toEmail.isBlank()) {
            return;
        }
        String formattedTotal = NumberFormat.getNumberInstance(Locale.of("vi", "VN"))
            .format(order.getTotalAmount()) + " ₫";

        String html = """
            <div style="font-family:Arial,sans-serif;max-width:560px;margin:0 auto;padding:24px;border:1px solid #e2e8f0;border-radius:12px;">
              <h2 style="color:#1d4ed8;margin-top:0;">nhanTech — Xác nhận đơn hàng #%s</h2>
              <p>Xin chào <strong>%s</strong>,</p>
              <p>Chúng tôi đã tiếp nhận đơn hàng của bạn:</p>
              <ul>
                <li>Mã đơn hàng: <strong>%s</strong></li>
                <li>Phương thức thanh toán: <strong>%s</strong></li>
                <li>Tổng tiền: <strong>%s</strong></li>
                <li>Địa chỉ nhận hàng: %s, %s, %s, %s</li>
              </ul>
              <p style="color:#475569;font-size:13px;">Cảm ơn bạn đã mua sắm tại nhanTech.</p>
            </div>
            """.formatted(
            order.getOrderCode(),
            escapeHtml(order.getShippingRecipientName()),
            order.getOrderCode(),
            order.getPaymentMethod(),
            formattedTotal,
            escapeHtml(order.getShippingStreetLine()),
            escapeHtml(order.getShippingWard()),
            escapeHtml(order.getShippingDistrict()),
            escapeHtml(order.getShippingProvince())
        );

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject("[nhanTech] Xác nhận đơn hàng #" + order.getOrderCode());
            helper.setText(html, true);
            mailSender.send(message);
        } catch (MessagingException | RuntimeException ex) {
            log.warn("Could not send order confirmation email for {}: {}", order.getOrderCode(), ex.getMessage());
        }
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
