package com.musfar.talep.audit;

import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Talep;

public record TalepOlayi(
        TalepOlayTuru tur,
        Long talepId,
        String baslik,
        String birim,
        String durum,
        Long aktorId,
        String aktorAd,
        String rol,
        String ayrinti
) {

    public static TalepOlayi olustur(TalepOlayTuru tur, Talep talep, Kullanici aktor, String ayrinti) {
        return new TalepOlayi(
                tur,
                talep.getId(),
                talep.getBaslik(),
                talep.getBirim(),
                talep.getDurum().name(),
                aktor.getId(),
                aktor.getAdSoyad(),
                aktor.getRol().name(),
                ayrinti
        );
    }
}
