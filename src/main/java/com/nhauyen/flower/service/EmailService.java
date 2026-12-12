package com.nhauyen.flower.service;

import com.nhauyen.flower.entity.Order;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${app.mail.from:noreply@nhauyenflower.local}")
    private String fromAddress;

    @Value("${app.mail.admin-recipient:}")
    private String adminRecipient;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    public record OrderLineSnapshot(String productName, int quantity, BigDecimal unitPrice) {}

    public record OrderEmailSnapshot(
            Long orderId,
            String customerName,
            String customerPhone,
            String customerEmail,
            String customerAddress,
            String note,
            BigDecimal totalAmount,
            List<OrderLineSnapshot> items
    ) {
        public static OrderEmailSnapshot from(Order order) {
            List<OrderLineSnapshot> lines = order.getOrderDetails().stream()
                    .map(d -> new OrderLineSnapshot(
                            d.getProduct() != null ? d.getProduct().getName() : "Sản phẩm hoa",
                            d.getQuantity(),
                            d.getPrice() != null ? d.getPrice() : BigDecimal.ZERO))
                    .toList();
            return new OrderEmailSnapshot(
                    order.getId(),
                    order.getCustomerName(),
                    order.getCustomerPhone(),
                    order.getCustomerEmail(),
                    order.getCustomerAddress(),
                    order.getNote(),
                    order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO,
                    lines
            );
        }
    }

    private JavaMailSender getConfiguredMailSender() {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || !StringUtils.hasText(mailUsername) || !StringUtils.hasText(mailPassword)) {
            return null;
        }
        return sender;
    }

    @Async
    public void sendOtpEmail(String toEmail, String otp) {
        JavaMailSender mailSender = getConfiguredMailSender();
        if (mailSender == null) {
            log.warn("Chua cau hinh SMTP (spring.mail.host/username/password); bo qua gui OTP toi {}.", toEmail);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromAddress);
            helper.setTo(toEmail);
            helper.setSubject("Mã Xác Thực Quên Mật Khẩu - Nhã Uyên Flower");

            String safeOtp = HtmlUtils.htmlEscape(otp);
            String content = "<div style='font-family: Arial; padding: 20px; text-align: center; border: 1px solid #fbcfe8; border-radius: 10px;'>"
                    + "<h2 style='color: #db2777;'>Mã OTP Của Bạn</h2>"
                    + "<p>Sử dụng mã bên dưới để đặt lại mật khẩu. Mã này có hiệu lực trong 5 phút.</p>"
                    + "<h1 style='background: #fdf2f8; display: inline-block; padding: 10px 30px; letter-spacing: 5px; color: #db2777; border-radius: 5px;'>" + safeOtp + "</h1>"
                    + "<p style='color: #888; font-size: 12px; margin-top: 20px;'>Không chia sẻ mã này cho bất kỳ ai.</p>"
                    + "</div>";

            helper.setText(content, true);
            mailSender.send(message);
        } catch (MessagingException e) {
            log.error("Loi khi gui email OTP toi {}: {}", toEmail, e.getMessage());
        }
    }

    @Async
    public void sendOrderConfirmation(OrderEmailSnapshot snapshot) {
        JavaMailSender mailSender = getConfiguredMailSender();
        if (mailSender == null) {
            log.warn("Chua cau hinh SMTP; bo qua gui email xac nhan don #{}.", snapshot.orderId());
            return;
        }

        String htmlBody = buildOrderHtml(snapshot);
        if (StringUtils.hasText(adminRecipient)) {
            sendHtmlEmail(mailSender, adminRecipient, "🌸 Đơn Hàng Mới #" + snapshot.orderId(), htmlBody);
        }
        if (StringUtils.hasText(snapshot.customerEmail())) {
            sendHtmlEmail(mailSender, snapshot.customerEmail(), "🌸 Xác Nhận Đơn Hàng #" + snapshot.orderId() + " - Nhã Uyên Flower", htmlBody);
        }
    }

    public void sendOrderConfirmation(Order order) {
        sendOrderConfirmation(OrderEmailSnapshot.from(order));
    }

    private void sendHtmlEmail(JavaMailSender mailSender, String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Loi khi gui email toi {}: {}", to, e.getMessage());
        }
    }

    public String buildOrderHtml(OrderEmailSnapshot snapshot) {
        StringBuilder rows = new StringBuilder();
        for (OrderLineSnapshot line : snapshot.items()) {
            BigDecimal lineTotal = line.unitPrice().multiply(BigDecimal.valueOf(line.quantity()));
            rows.append("<tr>")
                    .append("<td style='padding:8px;border-bottom:1px solid #f3f4f6;'>").append(HtmlUtils.htmlEscape(line.productName())).append("</td>")
                    .append("<td style='padding:8px;border-bottom:1px solid #f3f4f6;text-align:center;'>").append(line.quantity()).append("</td>")
                    .append("<td style='padding:8px;border-bottom:1px solid #f3f4f6;text-align:right;'>").append(formatVnd(line.unitPrice())).append("</td>")
                    .append("<td style='padding:8px;border-bottom:1px solid #f3f4f6;text-align:right;font-weight:bold;'>").append(formatVnd(lineTotal)).append("</td>")
                    .append("</tr>");
        }

        String noteHtml = StringUtils.hasText(snapshot.note())
                ? "<p><strong>Ghi chú:</strong> " + HtmlUtils.htmlEscape(snapshot.note()) + "</p>"
                : "";

        return "<div style='font-family:Arial,sans-serif;max-width:600px;margin:0 auto;border:1px solid #fbcfe8;border-radius:12px;padding:24px;'>"
                + "<h2 style='color:#db2777;margin-top:0;'>Nhã Uyên Flower - Đơn Hàng #" + snapshot.orderId() + "</h2>"
                + "<p><strong>Khách hàng:</strong> " + HtmlUtils.htmlEscape(nullToEmpty(snapshot.customerName())) + "</p>"
                + "<p><strong>Số điện thoại:</strong> " + HtmlUtils.htmlEscape(nullToEmpty(snapshot.customerPhone())) + "</p>"
                + "<p><strong>Địa chỉ:</strong> " + HtmlUtils.htmlEscape(nullToEmpty(snapshot.customerAddress())) + "</p>"
                + noteHtml
                + "<table style='width:100%;border-collapse:collapse;margin-top:16px;'>"
                + "<thead><tr style='background:#fdf2f8;color:#9d174d;'>"
                + "<th style='padding:8px;text-align:left;'>Sản phẩm</th>"
                + "<th style='padding:8px;text-align:center;'>SL</th>"
                + "<th style='padding:8px;text-align:right;'>Đơn giá</th>"
                + "<th style='padding:8px;text-align:right;'>Thành tiền</th>"
                + "</tr></thead><tbody>" + rows + "</tbody>"
                + "</table>"
                + "<h3 style='text-align:right;color:#db2777;margin-top:16px;'>Tổng cộng: " + formatVnd(snapshot.totalAmount()) + "</h3>"
                + "</div>";
    }

    private String formatVnd(BigDecimal amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        symbols.setGroupingSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        BigDecimal safe = amount != null ? amount.setScale(0, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        return df.format(safe) + " đ";
    }

    private String nullToEmpty(String s) {
        return s != null ? s : "";
    }
}
