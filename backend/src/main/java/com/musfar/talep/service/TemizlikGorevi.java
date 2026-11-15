package com.musfar.talep.service;

import com.musfar.talep.repo.DogrulamaKoduRepository;
import com.musfar.talep.repo.KullaniciRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class TemizlikGorevi {

    private static final Logger log = LoggerFactory.getLogger(TemizlikGorevi.class);

    private final DogrulamaKoduRepository kodlar;
    private final KullaniciRepository kullanicilar;
    private final KimlikService kimlikServisi;

    public TemizlikGorevi(DogrulamaKoduRepository kodlar, KullaniciRepository kullanicilar, KimlikService kimlikServisi) {
        this.kodlar = kodlar;
        this.kullanicilar = kullanicilar;
        this.kimlikServisi = kimlikServisi;
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void temizle() {
        Instant now = Instant.now();
        kodlar.deleteBySonKullanmaBefore(now);
        kodlar.deleteByKullanildiTrueAndSonKullanmaBefore(now);
        kimlikServisi.temizleKodlarVeKullanicilar();
        log.info("temizlik.tamamlandi");
    }
}