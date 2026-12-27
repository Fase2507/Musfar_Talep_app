package com.musfar.talep.dto;

import java.time.LocalDateTime;

public record FkfSofBelgeDurumuDto(
        String durum,
        String gonderilenDosyaAdi,
        String gonderenAd,
        LocalDateTime gonderimTarihi,
        String onayliDosyaAdi,
        String onaylayanAd,
        LocalDateTime onayTarihi
) {
}
