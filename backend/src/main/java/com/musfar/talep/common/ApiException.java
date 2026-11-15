package com.musfar.talep.common;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

    private final HttpStatus durum;
    private final String hataKodu;
    private final Object[] argumanlar;

    public ApiException(HttpStatus durum, String hataKodu, Object... argumanlar) {
        super(hataKodu);
        this.durum = durum;
        this.hataKodu = hataKodu;
        this.argumanlar = argumanlar;
    }

    public HttpStatus getDurum() {
        return durum;
    }

    public String getHataKodu() {
        return hataKodu;
    }

    public Object[] getArgumanlar() {
        return argumanlar;
    }
}
