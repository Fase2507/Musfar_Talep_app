package com.musfar.talep.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record HataYaniti(String hata, String hataKodu) {

    public HataYaniti(String hata) {
        this(hata, null);
    }
}
