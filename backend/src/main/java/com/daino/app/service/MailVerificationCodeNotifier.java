package com.daino.app.service;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class MailVerificationCodeNotifier implements VerificationCodeNotifier {
    private static final Logger LOGGER = LoggerFactory.getLogger(MailVerificationCodeNotifier.class);

    private final JavaMailSender mailSender;
    private final boolean mailEnabled;

    public MailVerificationCodeNotifier(JavaMailSender mailSender,
            @Value("${daino.auth.mail-enabled:false}") boolean mailEnabled) {
        this.mailSender = mailSender;
        this.mailEnabled = mailEnabled;
    }

    @Override
    public void sendRegistrationCode(String email, String code, Duration validity) {
        send(email, "Verifica tu cuenta de Daino",
                "Tu código de verificación es %s. Caduca en %d minutos."
                        .formatted(code, validity.toMinutes()), code);
    }

    @Override
    public void sendPasswordRecoveryCode(String email, String code, Duration validity) {
        send(email, "Recupera tu contraseña de Daino",
                "Tu código para restablecer la contraseña es %s. Caduca en %d minutos."
                        .formatted(code, validity.toMinutes()), code);
    }

    private void send(String email, String subject, String text, String code) {
        if (!mailEnabled) {
            LOGGER.info("Development verification code for {}: {}", email, code);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}
