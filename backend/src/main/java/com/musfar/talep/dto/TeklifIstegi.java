package com.musfar.talep.dto;

import java.math.BigDecimal;

public record TeklifIstegi(
        Long tedarikciId,
        BigDecimal fiyat,
        String teslimSuresi,
        String not
) {
}
