package com.hofaabasics.notification.order.adapter.out.mail;

import com.hofaabasics.notification.order.domain.port.out.Mailer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
class SmtpMailer implements Mailer {

    private final JavaMailSender mail;
    private final String from;

    SmtpMailer(JavaMailSender mail, @Value("${hofaa.notification.from:Hofaabasics <orders@hofaa.local>}") String from) {
        this.mail = mail;
        this.from = from;
    }

    @Override
    public void send(String to, String subject, String body) {
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mail.send(message);
    }
}