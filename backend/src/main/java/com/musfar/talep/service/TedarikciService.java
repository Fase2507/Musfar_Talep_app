package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.domain.Tedarikci;
import com.musfar.talep.dto.TedarikciDto;
import com.musfar.talep.dto.TedarikciIstegi;
import com.musfar.talep.dto.TedarikciSecimDto;
import com.musfar.talep.domain.TalepTedarikci;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TedarikciService {

    private static final Logger DENETIM = LoggerFactory.getLogger("MUSFAR_AUDIT");

    private final TedarikciRepository tedarikciler;
    private final TalepTedarikciRepository talepTedarikciler;

    public TedarikciService(TedarikciRepository tedarikciler, TalepTedarikciRepository talepTedarikciler) {
        this.tedarikciler = tedarikciler;
        this.talepTedarikciler = talepTedarikciler;
    }

    @Cacheable(value = "tedarikciler", key = "{#sektor, #arama, #aktif, #rol}")
    public List<TedarikciDto> listele(String sektor, String arama, Boolean aktif, Rol rol) {
        boolean admin = rol == Rol.ADMIN;
        if (Boolean.FALSE.equals(aktif) && !admin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.yetkisiz");
        }
        Boolean gorunurAktif = admin ? aktif : Boolean.TRUE;
        String temizSektor = sektor == null || sektor.isBlank() ? null : sektor.trim();
        String sorgu = arama == null || arama.isBlank() ? null : arama.trim().toLowerCase(Locale.ROOT);

        List<Tedarikci> kaynak = Boolean.TRUE.equals(gorunurAktif)
                ? tedarikciler.findByAktifTrueOrderByAdAsc()
                : Boolean.FALSE.equals(gorunurAktif)
                        ? tedarikciler.findByAktifFalseOrderByAdAsc()
                        : tedarikciler.findAll();

        return kaynak.stream()
                .filter(t -> temizSektor == null || t.getSektor().equalsIgnoreCase(temizSektor))
                .filter(t -> sorgu == null
                        || t.getAd().toLowerCase(Locale.ROOT).contains(sorgu)
                        || t.getSektor().toLowerCase(Locale.ROOT).contains(sorgu)
                        || (t.getYetkiliKisi() != null && t.getYetkiliKisi().toLowerCase(Locale.ROOT).contains(sorgu)))
                .sorted(Comparator.comparing((Tedarikci t) -> t.getAd(), String.CASE_INSENSITIVE_ORDER))
                .map(this::dto)
                .toList();
    }

    public TedarikciDto getir(Long id) {
        return dto(bul(id));
    }

    @Transactional
    @CacheEvict(value = "tedarikciler", allEntries = true)
    public TedarikciDto olustur(TedarikciIstegi istek) {
        if (istek == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "istek.gecersiz");
        }
        String ad = temiz(istek.ad());
        String sektor = temiz(istek.sektor());
        String iletisim = temiz(istek.iletisimBilgisi());
        if (ad.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.adZorunlu");
        }
        if (sektor.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.sektorZorunlu");
        }
        if (iletisim.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.iletisimZorunlu");
        }
        if (tedarikciler.findByAdIgnoreCase(ad).isPresent()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.zatenVar");
        }

        Tedarikci tedarikci = new Tedarikci();
        tedarikci.setAd(ad);
        tedarikci.setSektor(sektor);
        tedarikci.setYetkiliKisi(temiz(istek.yetkiliKisi()));
        tedarikci.setIletisimBilgisi(iletisim);
        tedarikci.setEPosta(ePostaDogrula(temiz(istek.ePosta()), null));
        tedarikci.setAktif(true);
        tedarikci.setOlusturulmaTarihi(LocalDateTime.now());
        Tedarikci kaydedilen = tedarikciler.saveAndFlush(tedarikci);
        return dto(kaydedilen);
    }

    @Transactional
    @CacheEvict(value = "tedarikciler", allEntries = true)
    public TedarikciDto guncelle(Long id, TedarikciIstegi istek, Kullanici aktor) {
        Tedarikci mevcut = bul(id);
        boolean aktifti = mevcut.isAktif();
        Rol rol = aktor == null ? null : aktor.getRol();
        boolean satinAlma = rol == Rol.SATIN_ALMA;
        if (satinAlma && (!aktifti
                || (istek != null && Boolean.FALSE.equals(istek.aktif())))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.yetkisiz");
        }
        if (rol != null && rol != Rol.ADMIN && !satinAlma) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.yetkisiz");
        }

        String ad = temiz(istek == null ? null : istek.ad());
        String sektor = temiz(istek == null ? null : istek.sektor());
        String iletisim = temiz(istek == null ? null : istek.iletisimBilgisi());
        if (ad.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.adZorunlu");
        }
        if (sektor.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.sektorZorunlu");
        }
        if (iletisim.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.iletisimZorunlu");
        }
        tedarikciler.findByAdIgnoreCaseAndIdNot(ad, id).ifPresent(t -> {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.zatenVar");
        });

        mevcut.setAd(ad);
        mevcut.setSektor(sektor);
        mevcut.setYetkiliKisi(temiz(istek == null ? null : istek.yetkiliKisi()));
        mevcut.setIletisimBilgisi(iletisim);
        mevcut.setEPosta(ePostaDogrula(temiz(istek == null ? null : istek.ePosta()), id));
        if (istek != null && istek.aktif() != null) {
            mevcut.setAktif(istek.aktif());
        }
        if (satinAlma) {
            mevcut.setAktif(true);
        }
        Tedarikci kaydedilen = tedarikciler.saveAndFlush(mevcut);
        if (!aktifti && kaydedilen.isAktif()) {
            denetimOlayi("TEDARIKCI_AKTIFLESTIRILDI", id, aktor);
        } else if (aktifti && !kaydedilen.isAktif()) {
            denetimOlayi("TEDARIKCI_PASIFLESTIRILDI", id, aktor);
        }
        return dto(kaydedilen);
    }

    @Transactional
    @CacheEvict(value = "tedarikciler", allEntries = true)
    public void pasiflestir(Long id, Kullanici aktor) {
        Rol rol = aktor == null ? null : aktor.getRol();
        if (rol != null && rol != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.yetkisiz");
        }
        Tedarikci mevcut = bul(id);
        mevcut.setAktif(false);
        tedarikciler.saveAndFlush(mevcut);
        denetimOlayi("TEDARIKCI_PASIFLESTIRILDI", id, aktor);
    }

    public List<TedarikciSecimDto> tedarikcileriTalepleGetir(Long talepId) {
        List<TalepTedarikci> satirlar = talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(talepId);
        List<Long> idler = satirlar.stream()
                .map(TalepTedarikci::getTedarikciId)
                .distinct()
                .toList();
        Map<Long, Tedarikci> harita = tedarikciler.findAllById(idler).stream()
                .collect(Collectors.toMap(Tedarikci::getId, t -> t, (a, b) -> a));

        return satirlar.stream()
                .map(s -> {
                    Tedarikci tedarikci = harita.get(s.getTedarikciId());
                    return new TedarikciSecimDto(
                            s.getTedarikciId(),
                            tedarikci == null ? "-" : tedarikci.getAd(),
                            tedarikci == null ? "-" : tedarikci.getSektor(),
                            tedarikci == null ? "-" : tedarikci.getIletisimBilgisi(),
                            tedarikci == null ? null : tedarikci.getEPosta(),
                            s.getTeklifIstemeTarihi(),
                            s.getTeklifFiyati(),
                            s.getTeslimSuresi(),
                            s.getTeklifNotu(),
                            s.getTeklifKayitTarihi()
                    );
                })
                .toList();
    }

    private TedarikciDto dto(Tedarikci t) {
        return new TedarikciDto(
                t.getId(),
                t.getAd(),
                t.getSektor(),
                t.getYetkiliKisi(),
                t.getIletisimBilgisi(),
                t.getEPosta(),
                t.isAktif(),
                t.getOlusturulmaTarihi()
        );
    }

    private String ePostaDogrula(String ePosta, Long haricId) {
        if (ePosta == null || ePosta.isBlank()) {
            return null;
        }
        String duzenli = ePosta.trim();
        if (!duzenli.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.ePostaGecersiz");
        }
        boolean mukerrer = haricId == null
                ? tedarikciler.findByEPostaIgnoreCase(duzenli).isPresent()
                : tedarikciler.findByEPostaIgnoreCaseAndIdNot(duzenli, haricId).isPresent();
        if (mukerrer) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.ePostaZatenVar");
        }
        return duzenli;
    }

    private void denetimOlayi(String olay, Long tedarikciId, Kullanici aktor) {
        Long aktorId = aktor == null ? null : aktor.getId();
        String rol = aktor == null || aktor.getRol() == null ? "BILINMIYOR" : aktor.getRol().name();
        DENETIM.info("ts={} event={} tedarikciId={} aktorId={} rol={}",
                Instant.now(), olay, tedarikciId, aktorId, rol);
    }

    private Tedarikci bul(Long id) {
        return tedarikciler.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "tedarikci.bulunamadi"));
    }

    private static String temiz(String deger) {
        return deger == null ? "" : deger.trim();
    }
}
