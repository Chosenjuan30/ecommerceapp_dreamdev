package com.ecommerce.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Async
    public void sendVerificationEmail(String to, String name, String token) {
        String subject = "Verify your email - ECommerce Platform";
        String verifyUrl = frontendUrl + "/verify-email?token=" + token;
        String body = buildEmailTemplate(
                "Verify Your Email Address",
                "Hi " + name + ",",
                "Thanks for signing up! Please verify your email address to activate your account.",
                "Verify Email",
                verifyUrl,
                "This link expires in 24 hours."
        );
        sendHtmlEmail(to, subject, body);
    }

    @Async
    public void sendWelcomeEmail(String to, String name) {
        String subject = "Welcome to ECommerce Platform! 🎉";
        String body = buildEmailTemplate(
                "Welcome Aboard!",
                "Hi " + name + ", welcome to ECommerce!",
                "Your account has been verified successfully. Start exploring thousands of products and enjoy exclusive deals.",
                "Start Shopping",
                frontendUrl,
                "Enjoy free shipping on your first order with code: WELCOME10"
        );
        sendHtmlEmail(to, subject, body);
    }

    @Async
    public void sendPasswordResetEmail(String to, String name, String token) {
        String subject = "Reset Your Password";
        String resetUrl = frontendUrl + "/reset-password?token=" + token;
        String body = buildEmailTemplate(
                "Password Reset Request",
                "Hi " + name + ",",
                "We received a request to reset your password. Click the button below to create a new password.",
                "Reset Password",
                resetUrl,
                "This link expires in 2 hours. If you didn't request this, please ignore this email."
        );
        sendHtmlEmail(to, subject, body);
    }

    @Async
    public void sendOrderConfirmationEmail(String to, String name, String orderNumber, String totalAmount) {
        String subject = "Order Confirmed - #" + orderNumber;
        String body = buildEmailTemplate(
                "Order Confirmed! ✅",
                "Hi " + name + ",",
                "Your order <strong>#" + orderNumber + "</strong> has been confirmed. Total: <strong>₦" + totalAmount + "</strong>",
                "Track Order",
                frontendUrl + "/orders/" + orderNumber,
                "You will receive updates as your order is processed."
        );
        sendHtmlEmail(to, subject, body);
    }

    @Async
    public void sendOrderStatusEmail(String to, String name, String orderNumber, String status, String message) {
        String subject = "Order Update - #" + orderNumber + " is now " + status;
        String body = buildEmailTemplate(
                "Order Status Update",
                "Hi " + name + ",",
                message,
                "View Order",
                frontendUrl + "/orders/" + orderNumber,
                "Thank you for shopping with us!"
        );
        sendHtmlEmail(to, subject, body);
    }

    @Async
    public void sendVendorApprovalEmail(String to, String name, boolean approved, String reason) {
        String subject = approved ? "Your vendor account is approved! 🎉" : "Vendor application update";
        String message = approved
                ? "Congratulations! Your vendor account has been approved. You can now start listing your products."
                : "Unfortunately, your vendor application was not approved. Reason: " + reason;
        String body = buildEmailTemplate(
                approved ? "Vendor Account Approved!" : "Application Status Update",
                "Hi " + name + ",",
                message,
                approved ? "Start Selling" : "Contact Support",
                approved ? frontendUrl + "/vendor/dashboard" : frontendUrl + "/support",
                ""
        );
        sendHtmlEmail(to, subject, body);
    }

    @Async
    public void sendSpinWinEmail(String to, String name, String prizeName, String couponCode) {
        String subject = "🎰 You won: " + prizeName + "!";
        String body = buildEmailTemplate(
                "You're a Winner! 🎉",
                "Hi " + name + ",",
                "Congratulations! You spun the wheel and won: <strong>" + prizeName + "</strong>." +
                (couponCode != null ? "<br><br>Your coupon code: <strong>" + couponCode + "</strong>" : ""),
                "Shop Now",
                frontendUrl,
                "Your prize has been added to your account."
        );
        sendHtmlEmail(to, subject, body);
    }

    private void sendHtmlEmail(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail, "ECommerce Platform");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Email sent to: {} | Subject: {}", to, subject);
        } catch (MessagingException e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        } catch (Exception e) {
            log.error("Error setting sender name: {}", e.getMessage());
        }
    }

    private String buildEmailTemplate(String heading, String greeting, String body,
                                       String ctaText, String ctaUrl, String footer) {
        return """
                <!DOCTYPE html>
                <html>
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <style>
                    body { font-family: 'Segoe UI', Arial, sans-serif; margin: 0; padding: 0; background: #f4f6f8; }
                    .container { max-width: 600px; margin: 40px auto; background: #fff; border-radius: 12px; overflow: hidden; box-shadow: 0 4px 20px rgba(0,0,0,0.08); }
                    .header { background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%); padding: 40px 30px; text-align: center; }
                    .header h1 { color: #e94560; margin: 0; font-size: 28px; font-weight: 800; letter-spacing: -0.5px; }
                    .header p { color: #a0aec0; margin: 8px 0 0; font-size: 14px; }
                    .content { padding: 40px 30px; }
                    .content h2 { color: #1a1a2e; font-size: 24px; margin: 0 0 16px; }
                    .content p { color: #4a5568; font-size: 16px; line-height: 1.7; margin: 0 0 20px; }
                    .cta { text-align: center; margin: 32px 0; }
                    .cta a { background: #e94560; color: white; padding: 14px 36px; border-radius: 8px; text-decoration: none; font-weight: 700; font-size: 16px; display: inline-block; }
                    .cta a:hover { background: #c62a47; }
                    .footer { background: #f8fafc; padding: 24px 30px; text-align: center; border-top: 1px solid #e2e8f0; }
                    .footer p { color: #718096; font-size: 13px; margin: 0; }
                  </style>
                </head>
                <body>
                  <div class="container">
                    <div class="header">
                      <h1>⚡ ECommerce</h1>
                      <p>Premium Shopping Experience</p>
                    </div>
                    <div class="content">
                      <h2>%s</h2>
                      <p>%s</p>
                      <p>%s</p>
                      <div class="cta"><a href="%s">%s</a></div>
                    </div>
                    <div class="footer">
                      <p>%s</p>
                      <p style="margin-top:8px">© 2024 ECommerce Platform. All rights reserved.</p>
                    </div>
                  </div>
                </body>
                </html>
                """.formatted(heading, greeting, body, ctaUrl, ctaText, footer);
    }
}
