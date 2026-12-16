package com.musfar.talep.dto;

import java.math.BigDecimal;

public record SatinAlmaOzet(
        BigDecimal toplamTutar,
        BigDecimal bekleyenTutar,
        BigDecimal satinAlinanTutar,
        BigDecimal teslimEdilenTutar,
        long bekleyenSayisi,
        long satinAlinanSayisi,
        long teslimEdilenSayisi,
        BigDecimal filtreliTutar,
        long filtreliAdet
) {
}
