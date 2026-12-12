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
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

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

    private JavaMailSender getConfiguredMailSender() {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || !StringUtils.hasText(mailUsername) || !StringUtils.hasText(mailPassword)) {
            return null;
        }
        return sender;
    }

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

            String content = "<div style='font-family: Arial; padding: 20px; text-align: center; border: 1px solid #fbcfe8; border-radius: 10px;'>"
                    + "<h2 style='color: #db2777;'>Mã OTP Của Bạn</h2>"
                    + "<p>Sử dụng mã bên dưới để đặt lại mật khẩu. Mã này có hiệu lực trong 5 phút.</p>"
                    + "<h1 style='background: #fdf2f8; display: inline-block; padding: 10px 30px; letter-spacing: 5px; color: #db2777; border-radius: 5px;'>" + otp + "</h1>"
                    + "<p style='color: #888; font-size: 12px; margin-top: 20px;'>Không chia sẻ mã này cho bất kỳ ai.</p>"
                    + "</div>";

            helper.setText(content, true);
            mailSender.send(message);
        } catch (MessagingException e) {
            log.error("Loi khi gui email OTP toi {}: {}", toEmail, e.getMessage());
        }
    }

    public void sendOrderConfirmation(Order order) {
        JavaMailSender mailSender = getConfiguredMailSender();
        if (mailSender == null || !StringUtils.hasText(adminRecipient)) {
            log.warn("Chua cau hinh SMTP hoac app.mail.admin-recipient; bo qua gui email thong bao don #{}.", order.getId());
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(adminRecipient);
            helper.setSubject("🌸 Đơn Hàng Mới #" + order.getId());
            helper.setText("<h1>Có đơn hàng mới!</h1><p>Tổng tiền: " + order.getTotalAmount() + "</p>", true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Loi khi gui email don hang #{}: {}", order.getId(), e.getMessage());
        }
    }
}
