package com.musfar.talep.dto;

import java.time.LocalDateTime;

public record TalepTedarikciFormuDto(
        Long id,
        Long tedarikciId,
        String tedarikciAdi,
        String yukleyenAd,
        LocalDateTime yuklenmeTarihi,
        String dosyaAdi,
        String dosyaUrl,
        String satinAlmaNotu,
        String amirDurumu,
        String amirNotu,
        LocalDateTime amirKararTarihi,
        String amirKararVerenAd
) {
}
