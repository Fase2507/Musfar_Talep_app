package com.musfar.talep.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@Component
public class DenetimLogDinleyicisi {

    private static final Logger DENETIM = LoggerFactory.getLogger("MUSFAR_AUDIT");
    private static final Logger UYARI = LoggerFactory.getLogger(DenetimLogDinleyicisi.class);
    private static final DateTimeFormatter ZAMAN_BICIMI =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);
    private static final int OZET_SINIRI = 80;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void talepOlayi(TalepOlayi olay) {
        try {
            DENETIM.info(satir(olay));
        } catch (RuntimeException e) {
            UYARI.warn("Denetim logu yazılamadı", e);
        }
    }

    private String satir(TalepOlayi olay) {
        StringBuilder satir = new StringBuilder();
        satir.append("ts=").append(ZAMAN_BICIMI.format(Instant.now()));
        satir.append(" event=").append(olay.tur().name());
        satir.append(" talepId=").append(olay.talepId());
        satir.append(" aktorId=").append(olay.aktorId());
        satir.append(" aktorAd=").append(deger(olay.aktorAd()));
        satir.append(" rol=").append(olay.rol());
        satir.append(" durum=").append(olay.durum());
        satir.append(" birim=").append(deger(olay.birim()));
        satir.append(" ozet=").append(deger(ozet(olay.baslik())));
        if (olay.ayrinti() != null && !olay.ayrinti().isBlank()) {
            satir.append(" ayrinti=").append(deger(olay.ayrinti()));
        }
        return satir.toString();
    }

    private String ozet(String baslik) {
        if (baslik == null) {
            return "";
        }
        return baslik.length() > OZET_SINIRI ? baslik.substring(0, OZET_SINIRI) : baslik;
    }

    private String deger(String ham) {
        String metin = ham == null ? "" : ham;
        boolean tirnak = metin.chars()
                .anyMatch(karakter -> Character.isWhitespace(karakter)
                        || karakter == '"'
                        || karakter == '='
                        || karakter == '\\');
        String kacisli = metin
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t");
        return tirnak ? "\"" + kacisli + "\"" : kacisli;
    }
}
