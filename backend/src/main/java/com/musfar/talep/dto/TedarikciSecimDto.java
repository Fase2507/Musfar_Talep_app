package com.musfar.talep.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TedarikciSecimDto(
        Long id,
        String ad,
        String sektor,
        String iletisimBilgisi,
        String ePosta,
        LocalDateTime teklifIstemeTarihi,
        BigDecimal teklifFiyati,
        String teslimSuresi,
        String teklifNotu,
        LocalDateTime teklifKayitTarihi
) {
}
