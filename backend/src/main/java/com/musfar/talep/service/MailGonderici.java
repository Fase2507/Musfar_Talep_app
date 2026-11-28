package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MailGonderici {

    private static final Logger log = LoggerFactory.getLogger(MailGonderici.class);
    private static final Pattern EPOSTA = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern SIR = Pattern.compile("(?i)(password|parola|token|authorization|secret|api[_-]?key)(\\s*[:=]\\s*)(?:bearer\\s+)?[^\\s,;]+");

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
            log.error("Mail gönderilemedi: {} | {} | alıcı={}", e.getClass().getSimpleName(), guvenliMesaj(e.getMessage()), maskele(to));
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
            log.error("Mail gönderilemedi: {} | {} | alıcı={}", e.getClass().getSimpleName(), guvenliMesaj(e.getMessage()), maskele(to));
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
    }

    private static String maskele(String adres) {
        if (adres == null) {
            return "***";
        }
        String duzeltilen = adres.trim();
        int at = duzeltilen.lastIndexOf('@');
        if (at <= 0 || at == duzeltilen.length() - 1) {
            return "***";
        }
        return duzeltilen.substring(0, 1) + "***@" + duzeltilen.substring(at + 1);
    }

    private static String guvenliMesaj(String mesaj) {
        if (mesaj == null) {
            return "";
        }
        Matcher eslesen = EPOSTA.matcher(mesaj);
        StringBuffer sonuc = new StringBuffer();
        while (eslesen.find()) {
            eslesen.appendReplacement(sonuc, Matcher.quoteReplacement(maskele(eslesen.group())));
        }
        eslesen.appendTail(sonuc);
        return SIR.matcher(sonuc.toString()).replaceAll("$1$2***");
    }
}
