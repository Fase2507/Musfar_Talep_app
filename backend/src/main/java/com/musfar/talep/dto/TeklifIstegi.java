package com.musfar.talep.dto;

import java.math.BigDecimal;

public record TeklifIstegi(
        BigDecimal fiyat,
        String teslimSuresi,
        String not
) {
}
