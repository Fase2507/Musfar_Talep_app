package com.musfar.talep.dto;

import java.time.Instant;

public record KullaniciYaniti(
        Long id,
        String adSoyad,
        String email,
        String rol,
        String rolEtiketi,
        String birim,
        boolean aktif,
        Instant olusturulmaTarihi
) {
}
