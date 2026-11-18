package com.musfar.talep.dto;

import java.time.LocalDateTime;

public record TedarikciFormGonderimDto(
        Long tedarikciId,
        String tedarikciAdi,
        String ePosta,
        boolean gonderildiMi,
        LocalDateTime gonderimTarihi,
        String hataMesaji,
        boolean simulasyon
) {
}
