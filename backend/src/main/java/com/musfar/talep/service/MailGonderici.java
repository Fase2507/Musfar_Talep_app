package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class MailGonderici {

    private final JavaMailSender mailSender;
    private final MessageSource mesajlar;
    private final String from;
    private final boolean enabled;

    public MailGonderici(JavaMailSender mailSender, MessageSource mesajlar,
                         @Value("${app.mail.from:}") String from,
                         @Value("${app.mail.enabled:false}") boolean enabled) {
        this.mailSender = mailSender;
        this.mesajlar = mesajlar;
        this.from = from;
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void gonder(String to, String kod, int gecerlilikDakika) {
        if (!enabled) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
        Locale locale = LocaleContextHolder.getLocale();
        String konu = mesajlar.getMessage("mail.konu", null, "Doğrulama kodu", locale);
        String govde = "<html><body>"
                + "<p>" + mesajlar.getMessage("mail.kod", new Object[]{kod}, "Kodunuz: " + kod, locale) + "</p>"
                + "<p>" + mesajlar.getMessage("mail.gecerlilik", new Object[]{gecerlilikDakika}, "Geçerlilik: " + gecerlilikDakika + " dk", locale) + "</p>"
                + "<p>" + mesajlar.getMessage("mail.uyari", null, "Kodu kimseyle paylaşmayın.", locale) + "</p>"
                + "</body></html>";
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(konu);
            helper.setText(govde, true);
            mailSender.send(message);
        } catch (MailException | jakarta.mail.MessagingException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
    }

    public void ekliGonder(String to, String konu, String govde, String ekAdi, byte[] ekIcerik) {
        if (!enabled) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(konu);
            helper.setText(govde, true);
            helper.addAttachment(ekAdi, new ByteArrayResource(ekIcerik));
            mailSender.send(message);
        } catch (MailException | jakarta.mail.MessagingException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
    }
}
