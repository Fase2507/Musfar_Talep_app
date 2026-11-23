package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class DosyaDeposu {

    private static final Logger log = LoggerFactory.getLogger(DosyaDeposu.class);
    private static final Set<String> IZINLI_TURLER = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Map<String, String> UZANTILAR = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );
    private static final Set<String> FORM_TURLERI = Set.of("image/jpeg", "image/png", "image/webp", "application/pdf");
    private static final Map<String, String> FORM_UZANTILARI = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "application/pdf", "pdf"
    );

    private final Path kokDizin;

    public DosyaDeposu(@Value("${app.uploads-dir:uploads}") String dizin) {
        try {
            this.kokDizin = Paths.get(dizin).toAbsolutePath().normalize();
            Files.createDirectories(this.kokDizin);
        } catch (IOException e) {
            throw new IllegalStateException("Upload directory could not be created: " + dizin, e);
        }
    }

    public KayitliDosya kaydet(MultipartFile dosya) {
        if (dosya == null || dosya.isEmpty()) {
            return null;
        }
        String tur = dosya.getContentType();
        if (tur == null || !IZINLI_TURLER.contains(tur)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "dosya.tur");
        }
        String yeniAd = UUID.randomUUID().toString().replace("-", "") + "." + UZANTILAR.get(tur);
        try (InputStream girdi = dosya.getInputStream()) {
            Files.copy(girdi, kokDizin.resolve(yeniAd), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
        return new KayitliDosya(yeniAd, dosya.getOriginalFilename());
    }

    public Resource yukle(String ad) {
        if (ad == null || !ad.matches("[a-f0-9]{32}\\.(jpg|png|webp)")) {
            throw new ApiException(HttpStatus.NOT_FOUND, "dosya.bulunamadi");
        }
        Path dosya = kokDizin.resolve(ad).normalize();
        if (!dosya.startsWith(kokDizin) || !Files.exists(dosya)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "dosya.bulunamadi");
        }
        return new PathResource(dosya);
    }

    public void sil(String ad) {
        if (ad == null || ad.isBlank()) {
            return;
        }
        if (!ad.matches("[a-f0-9]{32}\\.(jpg|png|webp|pdf)")) {
            log.warn("Geçersiz fotoğraf adı silinemedi: {}", ad);
            return;
        }
        Path dosya = kokDizin.resolve(ad).normalize();
        if (!dosya.startsWith(kokDizin)) {
            log.warn("Fotoğraf yolu kök dizin dışında: {}", ad);
            return;
        }
        try {
            if (!Files.deleteIfExists(dosya)) {
                log.warn("Silinecek fotoğraf bulunamadı: {}", ad);
            }
        } catch (IOException e) {
            log.warn("Fotoğraf silinemedi: {}", ad, e);
        }
    }

    public String icerikTuru(String ad) {
        if (ad.endsWith(".png")) {
            return "image/png";
        }
        if (ad.endsWith(".webp")) {
            return "image/webp";
        }
        if (ad.endsWith(".pdf")) {
            return "application/pdf";
        }
        return "image/jpeg";
    }

    public void kaydetHam(String yeniAd, byte[] icerik) {
        if (yeniAd == null || !yeniAd.matches("[a-f0-9]{32}\\.(pdf)")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "dosya.adGecersiz");
        }
        try {
            Files.copy(new java.io.ByteArrayInputStream(icerik), kokDizin.resolve(yeniAd), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
    }

    public Resource yukleHam(String ad) {
        if (ad == null || !ad.matches("[a-f0-9]{32}\\.(pdf)")) {
            throw new ApiException(HttpStatus.NOT_FOUND, "dosya.bulunamadi");
        }
        Path dosya = kokDizin.resolve(ad).normalize();
        if (!dosya.startsWith(kokDizin) || !Files.exists(dosya)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "dosya.bulunamadi");
        }
        return new PathResource(dosya);
    }

    public KayitliDosya formKaydet(MultipartFile dosya) {
        if (dosya == null || dosya.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.formDosyaBos");
        }
        if (dosya.getSize() > 5L * 1024 * 1024) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "dosya.boyut");
        }
        String tur = dosya.getContentType();
        if (tur == null || !FORM_TURLERI.contains(tur)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.formDosyaTuru");
        }
        String yeniAd = UUID.randomUUID().toString().replace("-", "") + "." + FORM_UZANTILARI.get(tur);
        try (InputStream girdi = dosya.getInputStream()) {
            Files.copy(girdi, kokDizin.resolve(yeniAd), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
        return new KayitliDosya(yeniAd, dosya.getOriginalFilename());
    }

    public Resource formYukle(String ad) {
        if (ad == null || !ad.matches("[a-f0-9]{32}\\.(jpg|png|webp|pdf)")) {
            throw new ApiException(HttpStatus.NOT_FOUND, "dosya.bulunamadi");
        }
        Path dosya = kokDizin.resolve(ad).normalize();
        if (!dosya.startsWith(kokDizin) || !Files.exists(dosya)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "dosya.bulunamadi");
        }
        return new PathResource(dosya);
    }

    public record KayitliDosya(String yeniAd, String orijinalAd) {
    }
}
