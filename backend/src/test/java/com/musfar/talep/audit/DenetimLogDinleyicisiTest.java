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

    @Test
    void ikinciOnayVeTedarikciFormuOlaylariSozlesmeyeUygunYazilir() {
        Logger denetim = (Logger) LoggerFactory.getLogger("MUSFAR_AUDIT");
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        denetim.addAppender(appender);
        try {
            DenetimLogDinleyicisi dinleyici = new DenetimLogDinleyicisi();

            dinleyici.talepOlayi(new TalepOlayi(
                    TalepOlayTuru.TALEP_IKINCI_ONAYLANDI, 42L, "Toplantı odası ekranı", "İdari İşler",
                    "ONAYLANDI", 8L, "Selin Koç", "ADMIN", "Selin Koç - Bütçe onayı"));
            dinleyici.talepOlayi(new TalepOlayi(
                    TalepOlayTuru.TEDARIKCI_FORMU_GONDERILDI, 42L, "Toplantı odası ekranı", "İdari İşler",
                    "ONAYLANDI", 6L, "Zeynep Kaya", "SATIN_ALMA", "OK:10"));
            dinleyici.talepOlayi(new TalepOlayi(
                    TalepOlayTuru.TEDARIKCI_FORMU_YUKLENDI, 42L, "Toplantı odası ekranı", "İdari İşler",
                    "ONAYLANDI", 6L, "Zeynep Kaya", "SATIN_ALMA", "10:form.pdf"));
            dinleyici.talepOlayi(new TalepOlayi(
                    TalepOlayTuru.TEDARIKCI_FORMU_AMIR_KARARI, 42L, "Toplantı odası ekranı", "İdari İşler",
                    "ONAYLANDI", 5L, "Murat Demir", "BIRIM_AMIRI", "ONAY:200:Uygun"));

            assertThat(appender.list).hasSize(4);

            assertThat(appender.list.get(0).getFormattedMessage())
                    .contains("event=TALEP_IKINCI_ONAYLANDI")
                    .contains("talepId=42")
                    .contains("aktorId=8")
                    .contains("aktorAd=\"Selin Koç\"")
                    .contains("rol=ADMIN")
                    .contains("ayrinti=\"Selin Koç - Bütçe onayı\"");

            assertThat(appender.list.get(1).getFormattedMessage())
                    .contains("event=TEDARIKCI_FORMU_GONDERILDI")
                    .contains("rol=SATIN_ALMA")
                    .contains("ayrinti=OK:10");

            assertThat(appender.list.get(2).getFormattedMessage())
                    .contains("event=TEDARIKCI_FORMU_YUKLENDI")
                    .contains("ayrinti=10:form.pdf");

            assertThat(appender.list.get(3).getFormattedMessage())
                    .contains("event=TEDARIKCI_FORMU_AMIR_KARARI")
                    .contains("rol=BIRIM_AMIRI")
                    .contains("ayrinti=ONAY:200:Uygun");
        } finally {
            denetim.detachAppender(appender);
        }
    }
}
