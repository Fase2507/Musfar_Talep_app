package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.SistemAyarı;
import com.musfar.talep.repo.SistemAyarıRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AyarlarService {

    public static final String SATIN_ALMA_ESIGI_ANAHTARI = "satin_alma_esigi";
    private static final BigDecimal VARSAYILAN_SATIN_ALMA_ESIGI = new BigDecimal("5000");

    private final SistemAyarıRepository ayarlar;

    public AyarlarService(SistemAyarıRepository ayarlar) {
        this.ayarlar = ayarlar;
    }

    @Cacheable("satin-alma-esigi")
    @Transactional(readOnly = true)
    public BigDecimal satinAlmaEsigi() {
        return ayarlar.findById(SATIN_ALMA_ESIGI_ANAHTARI)
                .map(ayar -> new BigDecimal(ayar.getDeger().trim()))
                .filter(deger -> deger.signum() > 0)
                .orElse(VARSAYILAN_SATIN_ALMA_ESIGI);
    }

    @CacheEvict(value = "satin-alma-esigi", allEntries = true)
    @Transactional
    public BigDecimal satinAlmaEsigiGuncelle(BigDecimal yeniDeger) {
        if (yeniDeger == null || yeniDeger.signum() <= 0 || yeniDeger.scale() > 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ayar.degerGecersiz");
        }
        SistemAyarı ayar = ayarlar.findById(SATIN_ALMA_ESIGI_ANAHTARI)
                .orElseGet(() -> {
                    SistemAyarı olusan = new SistemAyarı();
                    olusan.setAnahtar(SATIN_ALMA_ESIGI_ANAHTARI);
                    olusan.setAciklama("Bu tutarin ustundeki talepler ikinci onay gerektirir.");
                    return olusan;
                });
        ayar.setDeger(yeniDeger.toPlainString());
        ayarlar.saveAndFlush(ayar);
        return ayarlar.findById(SATIN_ALMA_ESIGI_ANAHTARI)
                .map(kayitli -> new BigDecimal(kayitli.getDeger().trim()))
                .orElse(yeniDeger);
    }
}
