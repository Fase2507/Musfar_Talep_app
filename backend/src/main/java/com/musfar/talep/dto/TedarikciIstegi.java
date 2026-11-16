package com.musfar.talep.dto;

public record TedarikciIstegi(
        String ad,
        String sektor,
        String yetkiliKisi,
        String iletisimBilgisi,
        String ePosta,
        Boolean aktif
) {
}
