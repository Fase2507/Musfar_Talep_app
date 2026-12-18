package com.musfar.talep.dto;

import java.math.BigDecimal;
import java.util.List;

public record SatinAlmaDashboardYaniti(
        String donem,
        BigDecimal toplamHarcama,
        BigDecimal bekleyenTutar,
        long tamamlananAdet,
        long bekleyenAdet,
        long reddedilenAdet,
        BigDecimal ortalamaTalepTutari,
        List<BirimMaliyetSatiri> birimMaliyetleri,
        List<KategoriDagilimSatiri> kategoriDagilimi,
        List<AylikTrendSatiri> aylikTrend
) {
    public record BirimMaliyetSatiri(
            String birim,
            BigDecimal toplamTutar,
            long talepAdedi,
            double yuzdePayi
    ) {
    }

    public record KategoriDagilimSatiri(
            String kategori,
            BigDecimal toplamTutar,
            long talepAdedi
    ) {
    }

    public record AylikTrendSatiri(
            String ay,
            BigDecimal toplamTutar,
            long talepAdedi
    ) {
    }
}
