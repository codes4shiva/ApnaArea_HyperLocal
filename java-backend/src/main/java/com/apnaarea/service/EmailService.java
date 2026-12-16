package com.apnaarea.service;

public interface EmailService {
    void sendSignupOtp(String email, String otp);
    void sendResendOtp(String email, String otp);
    void sendResetOtp(String email, String otp);
}
