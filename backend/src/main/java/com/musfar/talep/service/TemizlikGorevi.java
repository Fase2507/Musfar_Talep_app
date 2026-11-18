package com.musfar.talep.service;

import com.musfar.talep.repo.DogrulamaKoduRepository;
import com.musfar.talep.repo.KullaniciRepository;
import com.musfar.talep.repo.OturumRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class TemizlikGorevi {

    private static final Logger log = LoggerFactory.getLogger(TemizlikGorevi.class);

    private final DogrulamaKoduRepository kodlar;
    private final KullaniciRepository kullanicilar;
    private final KimlikService kimlikServisi;
    private final OturumRepository oturumlar;

    public TemizlikGorevi(DogrulamaKoduRepository kodlar, KullaniciRepository kullanicilar, KimlikService kimlikServisi, OturumRepository oturumlar) {
        this.kodlar = kodlar;
        this.kullanicilar = kullanicilar;
        this.kimlikServisi = kimlikServisi;
        this.oturumlar = oturumlar;
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void temizle() {
        Instant now = Instant.now();
        kodlar.deleteBySonKullanmaBefore(now);
        kodlar.deleteByKullanildiTrueAndSonKullanmaBefore(now);
        kimlikServisi.temizleKodlarVeKullanicilar();
        Instant expiredCutoff = now.minus(30, ChronoUnit.DAYS);
        int silinenExpired = oturumlar.deleteBySonKullanmaBefore(expiredCutoff);
        int silinenIptal = oturumlar.deleteByIptalTrueAndSonKullanmaBefore(now);
        log.info("temizlik.oturum.silindi count={}", silinenExpired + silinenIptal);
        log.info("temizlik.tamamlandi");
    }
}
