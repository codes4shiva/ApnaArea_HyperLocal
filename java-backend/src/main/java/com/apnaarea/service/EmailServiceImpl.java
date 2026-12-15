package com.apnaarea.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${mail.from}")
    private String mailFrom;

    @Value("${app.otp.log-to-console:false}")
    private boolean logOtpToConsole;

    @Override
    @Async
    public void sendSignupOtp(String email, String otp) {
        if (logOtpToConsole) {
            log.info("Signup OTP for {}: {}", email, otp);
            return;
        }
        sendOtpEmail(email, otp, "Verify your ApnaArea account", "signup");
    }

    @Override
    @Async
    public void sendResendOtp(String email, String otp) {
        if (logOtpToConsole) {
            log.info("Resend OTP for {}: {}", email, otp);
            return;
        }
        sendOtpEmail(email, otp, "Your ApnaArea verification code", "resend");
    }

    @Override
    @Async
    public void sendResetOtp(String email, String otp) {
        if (logOtpToConsole) {
            log.info("Reset OTP for {}: {}", email, otp);
            return;
        }
        sendOtpEmail(email, otp, "Reset your ApnaArea password", "reset");
    }

    private void sendOtpEmail(String email, String otp, String subject, String type) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setFrom(mailFrom);
            helper.setTo(email);
            helper.setSubject(subject);

            String htmlContent = buildHtmlContent(otp, type);
            String plainContent = buildPlainContent(otp, type);

            helper.setText(plainContent, htmlContent);

            mailSender.send(mimeMessage);
            log.debug("Email sent to {} with type: {}", email, type);
        } catch (MessagingException e) {
            log.error("Failed to send email to {}: {}", email, e.getMessage());
        }
    }

    private String buildHtmlContent(String otp, String type) {
        return "<html>" +
            "<body style=\"font-family: Arial, sans-serif; color: #333;\">" +
            "<div style=\"max-width: 600px; margin: 0 auto; padding: 20px;\">" +
            "<h2 style=\"color: #4CAF50;\">ApnaArea</h2>" +
            "<p>Your verification code is:</p>" +
            "<div style=\"background-color: #f5f5f5; padding: 15px; border-radius: 5px; text-align: center;\">" +
            "<h1 style=\"color: #4CAF50; letter-spacing: 5px;\">" + otp + "</h1>" +
            "</div>" +
            "<p>This code expires in 10 minutes.</p>" +
            "<p>If you didn't request this, please ignore this email.</p>" +
            "</div>" +
            "</body>" +
            "</html>";
    }

    private String buildPlainContent(String otp, String type) {
        return "Your ApnaArea verification code is: " + otp + "\n\n" +
            "This code expires in 10 minutes.\n" +
            "If you didn't request this, please ignore this email.";
    }
}
