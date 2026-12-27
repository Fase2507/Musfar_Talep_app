package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.repo.TalepRepository;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class TalepYetkiYardimcisi {

    private final TalepRepository talepler;
    private final MessageSource mesajlar;

    public TalepYetkiYardimcisi(TalepRepository talepler, MessageSource mesajlar) {
        this.talepler = talepler;
        this.mesajlar = mesajlar;
    }

    public Talep bul(Long id) {
        return talepler.findByIdAndSilindiFalse(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));
    }

    public void goruntulemeYetkisi(Kullanici kullanici, Talep talep) {
        if (kullanici.getRol() == Rol.ADMIN || kullanici.getRol() == Rol.SATIN_ALMA) {
            return;
        }
        if (kullanici.getRol() == Rol.CALISAN && kullanici.getId().equals(talep.getTalepEdenId())) {
            return;
        }
        if (kullanici.getRol() == Rol.BIRIM_AMIRI && birimEsitMi(kullanici.getBirim(), talep.getBirim())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
    }

    public void kararYetkisi(Kullanici kullanici, Talep talep) {
        if (kullanici.getRol() == Rol.ADMIN) {
            return;
        }
        if (kullanici.getRol() == Rol.BIRIM_AMIRI && birimEsitMi(kullanici.getBirim(), talep.getBirim())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
    }

    public void pazarArastirmaYetkisi(Kullanici kullanici) {
        if (kullanici.getRol() != Rol.SATIN_ALMA && kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
        }
    }

    public void yalnizSatinAlmaYetkisi(Kullanici kullanici) {
        if (kullanici.getRol() != Rol.SATIN_ALMA) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
        }
    }

    public void satinAlmaYetkisi(Kullanici kullanici) {
        if (kullanici.getRol() != Rol.SATIN_ALMA && kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
        }
    }

    public void amirOnayYetkisi(Kullanici kullanici, Talep talep) {
        if (kullanici.getRol() == Rol.ADMIN) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
    }

    public void yazismaYetkisi(Kullanici kullanici, Talep talep) {
        if (kullanici.getRol() == Rol.ADMIN || kullanici.getRol() == Rol.SATIN_ALMA) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "talep.yazismaYetkisiz");
    }

    public boolean birimEsitMi(String kullaniciBirimi, String talepBirimi) {
        if (kullaniciBirimi == null || talepBirimi == null) {
            return false;
        }
        String temizKullaniciBirimi = kullaniciBirimi.trim();
        String temizTalepBirimi = talepBirimi.trim();
        return !temizKullaniciBirimi.isEmpty() && temizKullaniciBirimi.equalsIgnoreCase(temizTalepBirimi);
    }

    public String temizMetin(String deger, int max) {
        if (deger == null) {
            return null;
        }
        String temiz = deger.trim();
        if (temiz.isEmpty()) {
            return null;
        }
        if (temiz.length() > max) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.notUzun");
        }
        return temiz;
    }

    public String kisalt(String metin, int max) {
        if (metin == null) {
            return null;
        }
        if (metin.length() <= max) {
            return metin;
        }
        return metin.substring(0, Math.max(0, max - 1)) + "…";
    }

    public String mesaj(String kod, Object... argumanlar) {
        if (mesajlar == null) {
            return kod;
        }
        String sonuc = mesajlar.getMessage(kod, argumanlar, kod, LocaleContextHolder.getLocale());
        return sonuc != null ? sonuc : kod;
    }
}
