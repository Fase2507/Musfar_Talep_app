package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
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
import java.util.Locale;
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
    private static final String XLSX_ICERIK_TURU = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final Path kokDizin;
    private final R2Deposu r2Deposu;
    private final boolean yerelFallbackYaz;
    private final boolean yerelFallbackOku;

    public DosyaDeposu(String dizin) {
        this(dizin, "local", true, true, (R2Deposu) null);
    }

    @Autowired
    public DosyaDeposu(@Value("${app.uploads-dir:uploads}") String dizin,
                       @Value("${storage.backend:local}") String backend,
                       @Value("${storage.r2.fallback-yaz:true}") boolean yerelFallbackYaz,
                       @Value("${storage.r2.fallback-oku:true}") boolean yerelFallbackOku,
                       ObjectProvider<R2Deposu> r2Provider) {
        this(dizin, backend, yerelFallbackYaz, yerelFallbackOku,
                "r2".equalsIgnoreCase(backend == null ? "" : backend.trim()) ? r2Provider.getIfAvailable() : null);
    }

    private DosyaDeposu(String dizin, String backend, boolean yerelFallbackYaz,
                        boolean yerelFallbackOku, R2Deposu r2Deposu) {
        String mod = backend == null ? "local" : backend.trim().toLowerCase(Locale.ROOT);
        if (!mod.equals("local") && !mod.equals("r2")) {
            throw new IllegalStateException("STORAGE_BACKEND yalnızca local veya r2 olabilir");
        }
        if (mod.equals("r2") && r2Deposu == null) {
            throw new IllegalStateException("STORAGE_BACKEND=r2 için R2 yapılandırması oluşmadı");
        }
        try {
            this.kokDizin = Paths.get(dizin).toAbsolutePath().normalize();
            Files.createDirectories(this.kokDizin);
        } catch (IOException e) {
            throw new IllegalStateException("Upload directory could not be created: " + dizin, e);
        }
        this.r2Deposu = r2Deposu;
        this.yerelFallbackYaz = yerelFallbackYaz;
        this.yerelFallbackOku = yerelFallbackOku;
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
        if (r2Deposu == null) {
            yerelYaz(dosya, yeniAd);
        } else {
            byte[] icerik = okuBytes(dosya);
            r2yeYaz(yeniAd, icerik, tur);
            if (yerelFallbackYaz) {
                yerelYaz(icerik, yeniAd);
            }
        }
        return new KayitliDosya(yeniAd, dosya.getOriginalFilename());
    }

    public Resource yukle(String ad) {
        return kaynagiOku(ad, "[a-f0-9]{32}\\.(jpg|png|webp)");
    }

    public void sil(String ad) {
        if (ad == null || ad.isBlank()) {
            return;
        }
        if (!ad.matches("[a-f0-9]{32}\\.(jpg|png|webp|pdf|xlsx)")) {
            log.warn("Geçersiz fotoğraf adı silinemedi: {}", ad);
            return;
        }
        Path dosya = kokDizin.resolve(ad).normalize();
        if (!dosya.startsWith(kokDizin)) {
            log.warn("Fotoğraf yolu kök dizin dışında: {}", ad);
            return;
        }
        if (r2Deposu != null) {
            try {
                r2Deposu.sil(ad);
            } catch (RuntimeException e) {
                log.warn("R2 silme hatası: {} ({})", ad, e.getClass().getSimpleName());
            }
        }
        try {
            if (!Files.deleteIfExists(dosya) && r2Deposu == null) {
                log.warn("Silinecek fotoğraf bulunamadı: {}", ad);
            }
        } catch (IOException e) {
            log.warn("Fotoğraf silinemedi: {}", ad, e);
        }
    }

    public String icerikTuru(String ad) {
        if (ad.endsWith(".xlsx")) {
            return XLSX_ICERIK_TURU;
        }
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
        if (r2Deposu == null) {
            yerelYaz(icerik, yeniAd);
        } else {
            r2yeYaz(yeniAd, icerik, "application/pdf");
            if (yerelFallbackYaz) {
                yerelYaz(icerik, yeniAd);
            }
        }
    }

    public Resource yukleHam(String ad) {
        return kaynagiOku(ad, "[a-f0-9]{32}\\.(pdf)");
    }

    public void xlsxDogrula(MultipartFile dosya) {
        if (dosya == null || dosya.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.formDosyaBos");
        }
        if (dosya.getSize() > 5L * 1024 * 1024) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "dosya.boyut");
        }
        String orijinalAd = dosya.getOriginalFilename();
        if (orijinalAd == null || !orijinalAd.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.formDosyaTuru");
        }
        try (InputStream girdi = dosya.getInputStream()) {
            if (girdi.read() != 'P' || girdi.read() != 'K') {
                throw new ApiException(HttpStatus.BAD_REQUEST, "talep.formDosyaTuru");
            }
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.formDosyaTuru");
        }
    }

    public KayitliDosya formKaydet(MultipartFile dosya) {
        xlsxDogrula(dosya);
        String yeniAd = UUID.randomUUID().toString().replace("-", "") + ".xlsx";
        if (r2Deposu == null) {
            yerelYaz(dosya, yeniAd);
        } else {
            byte[] icerik = okuBytes(dosya);
            r2yeYaz(yeniAd, icerik, XLSX_ICERIK_TURU);
            if (yerelFallbackYaz) {
                yerelYaz(icerik, yeniAd);
            }
        }
        return new KayitliDosya(yeniAd, dosya.getOriginalFilename());
    }

    public KayitliDosya belgeKaydet(MultipartFile dosya) {
        if (dosya == null || dosya.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.formDosyaBos");
        }
        if (dosya.getSize() > 5L * 1024 * 1024) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "dosya.boyut");
        }
        String orijinalAd = dosya.getOriginalFilename();
        if (orijinalAd == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.fkfSofDosyaTuru");
        }
        String kucukAd = orijinalAd.toLowerCase(Locale.ROOT);
        String uzanti;
        String icerikTuru;
        if (kucukAd.endsWith(".xlsx")) {
            uzanti = "xlsx";
            icerikTuru = XLSX_ICERIK_TURU;
            if (!baslikUyuyorMu(dosya, new byte[]{'P', 'K'})) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "talep.fkfSofDosyaTuru");
            }
        } else if (kucukAd.endsWith(".pdf")) {
            uzanti = "pdf";
            icerikTuru = "application/pdf";
            if (!baslikUyuyorMu(dosya, new byte[]{'%', 'P', 'D', 'F'})) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "talep.fkfSofDosyaTuru");
            }
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.fkfSofDosyaTuru");
        }
        String yeniAd = UUID.randomUUID().toString().replace("-", "") + "." + uzanti;
        if (r2Deposu == null) {
            yerelYaz(dosya, yeniAd);
        } else {
            byte[] icerik = okuBytes(dosya);
            r2yeYaz(yeniAd, icerik, icerikTuru);
            if (yerelFallbackYaz) {
                yerelYaz(icerik, yeniAd);
            }
        }
        return new KayitliDosya(yeniAd, orijinalAd);
    }

    private boolean baslikUyuyorMu(MultipartFile dosya, byte[] beklenen) {
        try (InputStream girdi = dosya.getInputStream()) {
            for (byte b : beklenen) {
                if (girdi.read() != (b & 0xFF)) {
                    return false;
                }
            }
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public Resource formYukle(String ad) {
        return kaynagiOku(ad, "[a-f0-9]{32}\\.(jpg|png|webp|pdf|xlsx)");
    }

    private Resource kaynagiOku(String ad, String desen) {
        if (ad == null || !ad.matches(desen)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "dosya.bulunamadi");
        }
        if (r2Deposu != null) {
            try {
                return new ByteArrayResource(r2Deposu.oku(ad));
            } catch (RuntimeException e) {
                log.warn("R2 okuma hatası: {} ({})", ad, e.getClass().getSimpleName());
                if (!yerelFallbackOku) {
                    throw new ApiException(HttpStatus.NOT_FOUND, "dosya.bulunamadi");
                }
            }
        }
        Path dosya = kokDizin.resolve(ad).normalize();
        if (!dosya.startsWith(kokDizin) || !Files.exists(dosya)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "dosya.bulunamadi");
        }
        return new PathResource(dosya);
    }

    private void r2yeYaz(String ad, byte[] icerik, String icerikTuru) {
        try {
            r2Deposu.yaz(ad, icerik, icerikTuru);
        } catch (RuntimeException e) {
            log.warn("R2 yazma hatası: {} ({})", ad, e.getClass().getSimpleName());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
    }

    private byte[] okuBytes(MultipartFile dosya) {
        try {
            return dosya.getBytes();
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
    }

    private void yerelYaz(MultipartFile dosya, String ad) {
        try (InputStream girdi = dosya.getInputStream()) {
            Files.copy(girdi, kokDizin.resolve(ad), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
    }

    private void yerelYaz(byte[] icerik, String ad) {
        try (InputStream girdi = new ByteArrayInputStream(icerik)) {
            Files.copy(girdi, kokDizin.resolve(ad), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
    }

    public record KayitliDosya(String yeniAd, String orijinalAd) {
    }
}
