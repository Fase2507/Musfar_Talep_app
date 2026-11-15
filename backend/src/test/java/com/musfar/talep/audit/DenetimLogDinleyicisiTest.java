package com.musfar.talep.audit;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;

class DenetimLogDinleyicisiTest {

    @Test
    void geriYuklemeVeKaliciSilmeOlaylariMevcutBicimdeYazilir() {
        Logger denetim = (Logger) LoggerFactory.getLogger("MUSFAR_AUDIT");
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        denetim.addAppender(appender);
        try {
            DenetimLogDinleyicisi dinleyici = new DenetimLogDinleyicisi();

            dinleyici.talepOlayi(new TalepOlayi(
                    TalepOlayTuru.TALEP_GERI_YUKLENDI, 11L, "Kalem talebi", "İdari İşler",
                    "ONAY_BEKLIYOR", 8L, "Selin Koç", "ADMIN", null));
            dinleyici.talepOlayi(new TalepOlayi(
                    TalepOlayTuru.TALEP_KALICI_SILINDI, 12L, "Defter talebi", "Satın Alma",
                    "YENI", 8L, "Selin Koç", "ADMIN", null));

            assertThat(appender.list).hasSize(2);

            String geriYukleme = appender.list.get(0).getFormattedMessage();
            assertThat(geriYukleme)
                    .contains("event=TALEP_GERI_YUKLENDI")
                    .contains("talepId=11")
                    .contains("aktorId=8")
                    .contains("aktorAd=\"Selin Koç\"")
                    .contains("rol=ADMIN")
                    .contains("durum=ONAY_BEKLIYOR")
                    .contains("birim=\"İdari İşler\"")
                    .contains("ozet=\"Kalem talebi\"");

            String kaliciSilme = appender.list.get(1).getFormattedMessage();
            assertThat(kaliciSilme)
                    .contains("event=TALEP_KALICI_SILINDI")
                    .contains("talepId=12")
                    .contains("birim=\"Satın Alma\"");

            assertThat(geriYukleme).doesNotContain("ayrinti=");
        } finally {
            denetim.detachAppender(appender);
        }
    }
}
