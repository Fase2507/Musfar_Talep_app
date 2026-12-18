package com.musfar.talep.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.musfar.talep.common.ApiException;
import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.core.net.RequestOptions;
import com.resend.services.emails.model.Attachment;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.CreateEmailResponse;
import com.resend.services.emails.model.Template;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MailGonderici {

    private static final Logger log = LoggerFactory.getLogger(MailGonderici.class);
    private static final Pattern EPOSTA = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern SIR = Pattern.compile("(?i)(password|parola|token|authorization|secret|api[_-]?key)(\\s*[:=]\\s*)(?:bearer\\s+)?[^\\s,;]+");
    private static final int MAKS_DENEME = 3;
    private static final int MAKS_HATA_MESAJI = 200;
    private static final int MAKS_EK_BAYT = 40 * 1024 * 1024;

    private final JavaMailSender mailSender;
    private final MessageSource mesajlar;
    private final String from;
    private final String replyTo;
    private final boolean enabled;
    private final String provider;
    private final int timeoutMs;
    private final String resendApiKey;
    private final String templateDogrulama;
    private final String templateForm;
    private volatile Resend resend;

    public MailGonderici(JavaMailSender mailSender, MessageSource mesajlar,
                         @Value("${app.mail.from:}") String from,
                         @Value("${app.mail.enabled:false}") boolean enabled) {
        this(mailSender, mesajlar, from, "", enabled, "smtp", 5000, "", "", "");
    }

    @Autowired
    public MailGonderici(JavaMailSender mailSender, MessageSource mesajlar,
                         @Value("${app.mail.from:}") String from,
                         @Value("${app.mail.reply-to:}") String replyTo,
                         @Value("${app.mail.enabled:false}") boolean enabled,
                         @Value("${app.mail.provider:smtp}") String provider,
                         @Value("${app.mail.timeout-ms:5000}") int timeoutMs,
                         @Value("${resend.api-key:}") String resendApiKey,
                         @Value("${resend.template-dogrulama:}") String templateDogrulama,
                         @Value("${resend.template-tedarikci-formu:}") String templateForm) {
        this.mailSender = mailSender;
        this.mesajlar = mesajlar;
        this.from = from;
        this.replyTo = replyTo;
        this.enabled = enabled;
        this.provider = provider;
        this.timeoutMs = timeoutMs;
        this.resendApiKey = resendApiKey;
        this.templateDogrulama = templateDogrulama;
        this.templateForm = templateForm;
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
        if (resendSecili()) {
            Template template = null;
            if (templateDogrulama != null && !templateDogrulama.isBlank()) {
                template = Template.builder()
                        .id(templateDogrulama.trim())
                        .variables(Template.variable("kod", kod), Template.variable("gecerlilikDakika", gecerlilikDakika))
                        .build();
            }
            resendGonder(to, konu, govde, template, null, dogrulamaAnahtari(to, kod));
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(from);
            if (replyTo != null && !replyTo.isBlank()) {
                helper.setReplyTo(replyTo.trim());
            }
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
        ekliGonder(to, konu, govde, ekAdi, ekIcerik, null);
    }

    public void ekliGonder(String to, String konu, String govde, String ekAdi, byte[] ekIcerik, String idempotencyAnahtari) {
        if (!enabled) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
        if (resendSecili()) {
            if (ekIcerik == null) {
                log.error("Mail gönderilemedi (resend): ek içeriği eksik | alıcı={}", maskele(to));
                throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
            }
            if (ekIcerik.length > MAKS_EK_BAYT) {
                log.error("Mail gönderilemedi (resend): ek 40 MB sınırını aştı | alıcı={}", maskele(to));
                throw new ApiException(HttpStatus.BAD_REQUEST, "mail.gonderilemedi");
            }
            Template template = null;
            if (templateForm != null && !templateForm.isBlank()) {
                template = Template.builder()
                        .id(templateForm.trim())
                        .variables(Template.variable("govdeHtml", govde))
                        .build();
            }
            Attachment ek = Attachment.builder()
                    .fileName(ekAdi)
                    .content(Base64.getEncoder().encodeToString(ekIcerik))
                    .contentType(ekIcerikTuru(ekAdi))
                    .build();
            resendGonder(to, konu, govde, template, ek, idempotencyAnahtari);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            if (replyTo != null && !replyTo.isBlank()) {
                helper.setReplyTo(replyTo.trim());
            }
            helper.setTo(to);
            helper.setSubject(konu);
            helper.setText(govde, true);
            helper.addAttachment(ekAdi, new ByteArrayResource(ekIcerik), ekIcerikTuru(ekAdi));
            mailSender.send(message);
        } catch (MailException | jakarta.mail.MessagingException e) {
            log.error("Mail gönderilemedi: {} | {} | alıcı={}", e.getClass().getSimpleName(), guvenliMesaj(e.getMessage()), maskele(to));
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
    }

    private static String ekIcerikTuru(String ekAdi) {
        if (ekAdi != null && ekAdi.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        }
        return "application/pdf";
    }

    private boolean resendSecili() {
        return provider != null && "resend".equalsIgnoreCase(provider.trim());
    }

    private void resendGonder(String to, String konu, String govde, Template template, Attachment ek, String idempotencyAnahtari) {
        if (resendApiKey == null || resendApiKey.isBlank() || from == null || from.isBlank()) {
            log.error("Mail gönderilemedi (resend): eksik yapılandırma (from/apiKey) | alıcı={}", maskele(to));
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
        if (to == null || to.isBlank()) {
            log.error("Mail gönderilemedi (resend): alıcı eksik");
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
        Resend istemci = resendIstemcisi();
        CreateEmailOptions.Builder epostaSecenekleri = CreateEmailOptions.builder()
                .from(from)
                .to(to)
                .subject(konu);
        if (replyTo != null && !replyTo.isBlank()) {
            epostaSecenekleri.replyTo(replyTo.trim());
        }
        if (template != null) {
            epostaSecenekleri.template(template);
        } else {
            epostaSecenekleri.html(govde);
        }
        if (ek != null) {
            epostaSecenekleri.attachments(ek);
        }
        CreateEmailOptions istek = epostaSecenekleri.build();
        RequestOptions.Builder istekSecenekleri = RequestOptions.builder();
        if (idempotencyAnahtari != null && !idempotencyAnahtari.isBlank()) {
            istekSecenekleri.setIdempotencyKey(idempotencyAnahtari);
        }
        RequestOptions istekOpsiyonlari = istekSecenekleri.build();
        for (int deneme = 1; deneme <= MAKS_DENEME; deneme++) {
            try {
                CreateEmailResponse yanit = istemci.emails().send(istek, istekOpsiyonlari);
                if (yanit != null && yanit.getId() != null && !yanit.getId().isBlank()) {
                    return;
                }
                log.error("Mail gönderilemedi (resend): yanıt eksik | alıcı={}", maskele(to));
                break;
            } catch (ResendException e) {
                Integer durum = e.getStatusCode();
                if (!tekrarDenenebilir(durum) || deneme == MAKS_DENEME) {
                    String hataGovdesi = e.getResponseBody();
                    String[] cozulmus = resendHataCozumle(hataGovdesi);
                    log.error("Mail gönderilemedi (resend): HTTP {} | hata_kodu={} | hata_mesajı={} | deneme={} | alıcı={}",
                            durum, cozulmus[0], cozulmus[1], deneme, maskele(to));
                    throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
                }
                bekle(deneme, retryAfterIpucu(e.getResponseBody()));
            } catch (RuntimeException e) {
                if (!agHatasi(e) || deneme == MAKS_DENEME) {
                    log.error("Mail gönderilemedi (resend): {} | {} | deneme={} | alıcı={}",
                            e.getClass().getSimpleName(), guvenliMesaj(e.getMessage()), deneme, maskele(to));
                    throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
                }
                bekle(deneme, 0);
            }
        }
        throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
    }

    private Resend resendIstemcisi() {
        if (resend == null) {
            synchronized (this) {
                if (resend == null) {
                    Duration timeout = Duration.ofMillis(Math.max(1L, timeoutMs));
                    resend = Resend.builder()
                            .apiKey(resendApiKey)
                            .connectTimeout(timeout)
                            .readTimeout(timeout)
                            .writeTimeout(timeout)
                            .build();
                }
            }
        }
        return resend;
    }

    private static boolean tekrarDenenebilir(Integer durum) {
        return durum != null && (durum == 429 || (durum >= 500 && durum < 600));
    }

    private static boolean agHatasi(Throwable hata) {
        Throwable gezinilen = hata;
        while (gezinilen != null) {
            if (gezinilen instanceof IOException) {
                return true;
            }
            gezinilen = gezinilen.getCause();
        }
        return false;
    }

    private static void bekle(int deneme, long retryAfterSaniye) {
        long beklemeMs = 200L << Math.max(0, deneme - 1);
        if (retryAfterSaniye > 0) {
            beklemeMs = Math.min(retryAfterSaniye * 1000L, 5000L);
        }
        try {
            Thread.sleep(beklemeMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
    }

    private static long retryAfterIpucu(String govde) {
        if (govde == null || govde.isBlank()) {
            return 0;
        }
        String[] alanlar = {"\"retry_after\"", "\"retryAfter\"", "\"retry-after\""};
        for (String alan : alanlar) {
            int bas = govde.indexOf(alan);
            if (bas < 0) {
                continue;
            }
            int ikiNokta = govde.indexOf(':', bas + alan.length());
            if (ikiNokta < 0) {
                continue;
            }
            StringBuilder sayi = new StringBuilder();
            for (int i = ikiNokta + 1; i < govde.length() && sayi.length() < 5; i++) {
                char karakter = govde.charAt(i);
                if (Character.isDigit(karakter)) {
                    sayi.append(karakter);
                } else if (sayi.length() > 0) {
                    break;
                }
            }
            if (sayi.length() > 0) {
                return Long.parseLong(sayi.toString());
            }
        }
        String temiz = govde.trim();
        return temiz.matches("\\d{1,5}") ? Long.parseLong(temiz) : 0;
    }

    private static String[] resendHataCozumle(String govde) {
        if (govde == null || govde.isBlank()) {
            return new String[]{"yanit_govdesi_yok", ""};
        }
        try {
            JsonNode agac = new ObjectMapper().readTree(govde);
            String hataKodu = null;
            JsonNode hata = agac.get("error");
            if (hata != null && !hata.isNull()) {
                if (hata.isTextual()) {
                    hataKodu = hata.asText();
                } else if (hata.isObject()) {
                    JsonNode kod = hata.get("code");
                    if (kod != null && !kod.isNull() && kod.isTextual()) {
                        hataKodu = kod.asText();
                    }
                }
            }
            if (hataKodu == null) {
                JsonNode name = agac.get("name");
                if (name != null && !name.isNull()) {
                    hataKodu = name.asText();
                }
            }
            if (hataKodu == null || hataKodu.isBlank()) {
                hataKodu = "bilinmeyen_hata";
            }
            JsonNode mesajNode = agac.get("message");
            if (mesajNode == null || mesajNode.isNull()) {
                if (hata != null && !hata.isNull() && hata.isObject()) {
                    mesajNode = hata.get("message");
                }
            }
            String mesaj = mesajNode != null && !mesajNode.isNull() ? mesajNode.asText() : "";
            return new String[]{hataKodu, kisalt(guvenliMesaj(mesaj))};
        } catch (Exception e) {
            throw new IllegalArgumentException("Resend hata govdesi ayrıştırılamadı", e);
        }
    }

    private static String kisalt(String deger) {
        if (deger == null) {
            return "";
        }
        return deger.length() <= MAKS_HATA_MESAJI ? deger : deger.substring(0, MAKS_HATA_MESAJI);
    }

    private static String dogrulamaAnahtari(String to, String kod) {
        String girdi = (to == null ? "" : to.trim().toLowerCase(Locale.ROOT)) + "\u0000" + (kod == null ? "" : kod);
        try {
            byte[] ozet = MessageDigest.getInstance("SHA-256").digest(girdi.getBytes(StandardCharsets.UTF_8));
            char[] rakamlar = "0123456789abcdef".toCharArray();
            StringBuilder anahtar = new StringBuilder("dogrulama-kod/");
            for (byte b : ozet) {
                anahtar.append(rakamlar[(b >> 4) & 0x0f]);
                anahtar.append(rakamlar[b & 0x0f]);
            }
            return anahtar.toString();
        } catch (NoSuchAlgorithmException e) {
            return "dogrulama-kod/" + Integer.toHexString(girdi.hashCode());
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
