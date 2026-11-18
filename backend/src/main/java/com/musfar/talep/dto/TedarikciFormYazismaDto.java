package com.musfar.talep.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record TedarikciFormYazismaDto(
        Long tedarikciId,
        String tedarikciAdi,
        String ePosta,
        boolean formGonderildiMi,
        LocalDateTime formGonderimTarihi,
        String formHataMesaji,
        boolean simulasyon,
        LocalDateTime teklifIstemeTarihi,
        BigDecimal teklifFiyati,
        String teslimSuresi,
        String teklifNotu,
        LocalDateTime teklifKayitTarihi,
        List<TalepTedarikciFormuDto> formlar
) {
}
