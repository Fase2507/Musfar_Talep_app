package com.musfar.talep.dto;

import java.math.BigDecimal;

public record SatinAlmaOzet(
        BigDecimal toplamTutar,
        long bekleyenSayisi,
        long satinAlinanSayisi,
        long teslimEdilenSayisi
) {
}
