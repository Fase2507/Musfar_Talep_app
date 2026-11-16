package com.musfar.talep.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TedarikciFormYazismaDto(
        Long tedarikciId,
        String tedarikciAdi,
        String ePosta,
        boolean formGonderildiMi,
        LocalDateTime formGonderimTarihi,
        String formHataMesaji,
        LocalDateTime teklifIstemeTarihi,
        List<TalepTedarikciFormuDto> formlar
) {
}
