package com.musfar.talep.dto;

import java.time.LocalDateTime;

public record TedarikciDto(
        Long id,
        String ad,
        String sektor,
        String yetkiliKisi,
        String iletisimBilgisi,
        boolean aktif,
        LocalDateTime olusturulmaTarihi
) {
}
