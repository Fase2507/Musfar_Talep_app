package com.musfar.talep.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CopKutusuTalebi(
        Long id,
        String baslik,
        String aciklama,
        String kategori,
        String durum,
        Long talepEdenId,
        String talepEdenAd,
        String birim,
        BigDecimal tutarTahmini,
        String fotoUrl,
        LocalDateTime createdAt,
        LocalDateTime silinmeTarihi,
        Long silenId,
        String silenAd
) {
}
