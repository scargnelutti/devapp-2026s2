package com.dappunq.adapter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class JavaMailInvitationSender implements InvitationMailSender {
    private final JavaMailSender javaMailSender;
    private final String from;

    public JavaMailInvitationSender(JavaMailSender javaMailSender,
                                    @Value("${spring.mail.username:noreply@dappunq.local}") String from) {
        this.javaMailSender = javaMailSender;
        this.from = from == null || from.isBlank() ? "noreply@dappunq.local" : from;
    }

    @Override
    public void sendPlainText(String recipientEmail, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipientEmail);
        message.setSubject(subject);
        message.setText(body);
        javaMailSender.send(message);
    }
}
