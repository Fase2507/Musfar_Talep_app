package com.musfar.talep.dto;

import java.math.BigDecimal;

public record TalepGuncellemeIstegi(
        String baslik,
        String aciklama,
        String kategori,
        BigDecimal tutarTahmini,
        Integer miktar,
        String aciliyet,
        String tedarikciButce,
        String yorumEksikBilgi
) {
}
