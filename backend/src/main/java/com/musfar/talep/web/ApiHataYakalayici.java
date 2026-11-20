package com.musfar.talep.web;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.dto.HataYaniti;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Locale;

@RestControllerAdvice
public class ApiHataYakalayici {

    private static final Logger log = LoggerFactory.getLogger(ApiHataYakalayici.class);
    private static final String ISTEK_GECERSIZ = "istek.gecersiz";
    private static final String GENEL_BEKLENMEYEN = "genel.beklenmeyen";

    private final MessageSource mesajlar;

    public ApiHataYakalayici(MessageSource mesajlar) {
        this.mesajlar = mesajlar;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<HataYaniti> apiHatasi(ApiException e) {
        return yanit(e.getDurum(), e.getHataKodu(), e.getArgumanlar());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<HataYaniti> gecersizParametre(MethodArgumentTypeMismatchException e) {
        return yanit(HttpStatus.BAD_REQUEST, "parametre.gecersiz");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<HataYaniti> gecersizGovde(MethodArgumentNotValidException e) {
        String kod = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(hata -> anahtar(hata.getDefaultMessage()))
                .orElse(ISTEK_GECERSIZ);
        return yanit(HttpStatus.BAD_REQUEST, kod);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestPartException.class,
            MissingServletRequestParameterException.class
    })
    public ResponseEntity<HataYaniti> gecersizIstek(Exception e) {
        return yanit(HttpStatus.BAD_REQUEST, ISTEK_GECERSIZ);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<HataYaniti> bulunamayanKaynak(NoResourceFoundException e) {
        return yanit(HttpStatus.NOT_FOUND, "hata.bulunamadi");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<HataYaniti> dosyaCokBuyuk(MaxUploadSizeExceededException e) {
        return yanit(HttpStatus.PAYLOAD_TOO_LARGE, "dosya.boyut");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<HataYaniti> desteklenmeyenMedyaTuru(HttpMediaTypeNotSupportedException e) {
        return yanit(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "istek.medyaTuru");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<HataYaniti> beklenmeyen(Exception e) {
        log.error("Beklenmeyen hata", e);
        return yanit(HttpStatus.INTERNAL_SERVER_ERROR, GENEL_BEKLENMEYEN);
    }

    private ResponseEntity<HataYaniti> yanit(HttpStatus durum, String kod) {
        return yanit(durum, kod, new Object[0]);
    }

    private ResponseEntity<HataYaniti> yanit(HttpStatus durum, String kod, Object[] argumanlar) {
        Locale locale = LocaleContextHolder.getLocale();
        Object[] cozulenArgumanlar = argumanlar == null || argumanlar.length == 0 ? null : argumanlar;
        String metin = mesajlar.getMessage(kod, cozulenArgumanlar, kod, locale);
        return ResponseEntity.status(durum).body(new HataYaniti(metin, kod));
    }

    private String anahtar(String mesaj) {
        if (mesaj == null || mesaj.isBlank()) {
            return ISTEK_GECERSIZ;
        }
        if (mesaj.startsWith("{") && mesaj.endsWith("}")) {
            return mesaj.substring(1, mesaj.length() - 1);
        }
        return ISTEK_GECERSIZ;
    }
}
