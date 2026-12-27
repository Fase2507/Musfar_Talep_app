package com.musfar.talep.service;

import com.musfar.talep.audit.TalepDosyaSilmeOlayi;
import com.musfar.talep.audit.TalepOlayTuru;
import com.musfar.talep.audit.TalepOlayi;
import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.AmirFormDurumu;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.SatinAlmaFormuDurumu;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.domain.TalepFkfSofBelgesi;
import com.musfar.talep.domain.TalepTedarikci;
import com.musfar.talep.domain.TalepTedarikciFormu;
import com.musfar.talep.domain.Tedarikci;
import com.musfar.talep.dto.AmirFormKararIstegi;
import com.musfar.talep.dto.FkfSofBelgeDurumuDto;
import com.musfar.talep.dto.PazarArastirmaIstegi;
import com.musfar.talep.dto.TalepTedarikciFormuDto;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.dto.TedarikciFormGonderimDto;
import com.musfar.talep.dto.TedarikciFormYazismaDto;
import com.musfar.talep.dto.TeklifIstegi;
import com.musfar.talep.repo.TalepFkfSofBelgesiRepository;
import com.musfar.talep.repo.TalepRepository;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TedarikciSurecServisi {

    private static final Logger log = LoggerFactory.getLogger(TedarikciSurecServisi.class);

    private final TalepRepository talepler;
    private final KimlikService kimlikServisi;
    private final DosyaDeposu dosyaDeposu;
    private final ApplicationEventPublisher olayYayinlayici;
    private final MessageSource mesajlar;
    private final TedarikciRepository tedarikciler;
    private final TalepTedarikciRepository talepTedarikciler;
    private final TalepTedarikciFormuRepository tedarikciFormlari;
    private final TalepFkfSofBelgesiRepository fkfSofBelgeleri;
    private final MailGonderici mailGonderici;
    private final FkfSofServisi fkfSofServisi;
    private final TalepYetkiYardimcisi yardimci;
    private final TalepMapper mapper;

    public TedarikciSurecServisi(TalepRepository talepler,
                                 KimlikService kimlikServisi,
                                 DosyaDeposu dosyaDeposu,
                                 ApplicationEventPublisher olayYayinlayici,
                                 MessageSource mesajlar,
                                 TedarikciRepository tedarikciler,
                                 TalepTedarikciRepository talepTedarikciler,
                                 TalepTedarikciFormuRepository tedarikciFormlari,
                                 TalepFkfSofBelgesiRepository fkfSofBelgeleri,
                                 MailGonderici mailGonderici,
                                 FkfSofServisi fkfSofServisi,
                                 TalepYetkiYardimcisi yardimci,
                                 TalepMapper mapper) {
        this.talepler = talepler;
        this.kimlikServisi = kimlikServisi;
        this.dosyaDeposu = dosyaDeposu;
        this.olayYayinlayici = olayYayinlayici;
        this.mesajlar = mesajlar;
        this.tedarikciler = tedarikciler;
        this.talepTedarikciler = talepTedarikciler;
        this.tedarikciFormlari = tedarikciFormlari;
        this.fkfSofBelgeleri = fkfSofBelgeleri;
        this.mailGonderici = mailGonderici;
        this.fkfSofServisi = fkfSofServisi;
        this.yardimci = yardimci;
        this.mapper = mapper;
    }

    @Transactional
    public TalepYaniti pazarArastirmaBaslat(Long id, Long kullaniciId, PazarArastirmaIstegi istek) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.pazarArastirmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        if (talep.getDurum() != Durum.ONAYLANDI) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.pazarArastirmaDurum");
        }
        if (talep.getSatinAlmaFormuDurumu() != null
                && talep.getSatinAlmaFormuDurumu() != SatinAlmaFormuDurumu.BEKLIYOR) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.zatenPazarArastirildi");
        }
        List<Long> idler = (istek == null || istek.tedarikciIdList() == null)
                ? List.of()
                : istek.tedarikciIdList().stream().filter(Objects::nonNull).toList();
        if (idler.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.tedarikciZorunlu");
        }
        LocalDateTime simdi = LocalDateTime.now();
        List<TalepTedarikci> kayitlar = new ArrayList<>();
        for (Long tid : idler) {
            if (!tedarikciler.existsById(tid)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.bulunamadi");
            }
            TalepTedarikci tt = new TalepTedarikci();
            tt.setTalepId(talep.getId());
            tt.setTedarikciId(tid);
            tt.setTeklifIstemeTarihi(simdi);
            kayitlar.add(tt);
        }
        talepTedarikciler.saveAll(kayitlar);
        talep.setSatinAlmaFormuDurumu(SatinAlmaFormuDurumu.TEKLIF_GONDERILDI);
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.SATIN_ALMA_FORMU_OLUSTURULDU, kaydedilen, kullanici, idler.toString()));
        return mapper.yanit(kaydedilen, false);
    }

    @Transactional
    public TalepYaniti teklifKaydet(Long id, Long kullaniciId, TeklifIstegi istek) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.pazarArastirmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        SatinAlmaFormuDurumu mevcutDurum = talep.getSatinAlmaFormuDurumu();
        if (mevcutDurum == null || mevcutDurum == SatinAlmaFormuDurumu.BEKLIYOR) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.teklifDurum");
        }
        Long tedarikciId = istek == null ? null : istek.tedarikciId();
        if (tedarikciId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.tedarikciZorunlu");
        }
        BigDecimal fiyat = istek.fiyat();
        if (fiyat == null || fiyat.signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.teklifFiyatGecersiz");
        }
        String teslimSuresi = yardimci.temizMetin(istek.teslimSuresi(), 100);
        String teklifNotu = yardimci.temizMetin(istek.not(), 1000);
        TalepTedarikci iliski = iliskiBul(talep.getId(), tedarikciId);
        iliski.setTeklifFiyati(fiyat);
        iliski.setTeslimSuresi(teslimSuresi);
        iliski.setTeklifNotu(teklifNotu);
        iliski.setTeklifKayitTarihi(LocalDateTime.now());
        talepTedarikciler.saveAndFlush(iliski);
        enUygunTeklifiTalebeYansit(talep);
        if (mevcutDurum == SatinAlmaFormuDurumu.TEKLIF_GONDERILDI
                || mevcutDurum == SatinAlmaFormuDurumu.TEKLIF_ALINDI) {
            talep.setSatinAlmaFormuDurumu(SatinAlmaFormuDurumu.TEKLIF_ALINDI);
        }
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TEKLIF_ALINDI, kaydedilen, kullanici,
                tedarikciId + ":" + fiyat));
        return mapper.yanit(kaydedilen, false);
    }

    @Transactional
    public TalepYaniti satinalmaFormuOlustur(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.pazarArastirmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        if (talep.getSatinAlmaFormuDurumu() != SatinAlmaFormuDurumu.TEKLIF_ALINDI) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.formOlusturDurum");
        }
        talep.setSatinAlmaFormuDurumu(SatinAlmaFormuDurumu.AMIR_ONAYI_BEKLIYOR);
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.SATIN_ALMA_FORMU_OLUSTURULDU, kaydedilen, kullanici, "frontend"));
        return mapper.yanit(kaydedilen, false);
    }

    @Transactional(readOnly = true)
    public Resource fkfSofIndir(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.yalnizSatinAlmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        return new ByteArrayResource(fkfSofServisi.olustur(talep));
    }

    @Transactional(readOnly = true)
    public FkfSofBelgeDurumuDto fkfSofDurumu(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.pazarArastirmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        return fkfSofBelgeleri.findByTalepId(talep.getId())
                .map(this::fkfSofDto)
                .orElseGet(() -> new FkfSofBelgeDurumuDto("YOK", null, null, null, null, null, null));
    }

    @Transactional
    public FkfSofBelgeDurumuDto fkfSofGonder(Long id, Long kullaniciId, MultipartFile dosya) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.yalnizSatinAlmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        DosyaDeposu.KayitliDosya kayitli = dosyaDeposu.belgeKaydet(dosya);
        String temizDosyaAdi = guvenliBelgeAdi(kayitli.orijinalAd(), kayitli.yeniAd());
        LocalDateTime simdi = LocalDateTime.now();
        TalepFkfSofBelgesi belge = fkfSofBelgeleri.findByTalepId(talep.getId()).orElseGet(() -> {
            TalepFkfSofBelgesi yeni = new TalepFkfSofBelgesi();
            yeni.setTalepId(talep.getId());
            return yeni;
        });
        if (belge.getGonderilenDosyaYolu() != null && !belge.getGonderilenDosyaYolu().isBlank()) {
            olayYayinlayici.publishEvent(new TalepDosyaSilmeOlayi(belge.getGonderilenDosyaYolu()));
        }
        if (belge.getOnayliDosyaYolu() != null && !belge.getOnayliDosyaYolu().isBlank()) {
            olayYayinlayici.publishEvent(new TalepDosyaSilmeOlayi(belge.getOnayliDosyaYolu()));
        }
        belge.setGonderilenDosyaAdi(temizDosyaAdi);
        belge.setGonderilenDosyaYolu(kayitli.yeniAd());
        belge.setGonderenId(kullanici.getId());
        belge.setGonderenAd(kullanici.getAdSoyad());
        belge.setGonderimTarihi(simdi);
        belge.setOnayliDosyaAdi(null);
        belge.setOnayliDosyaYolu(null);
        belge.setOnaylayanId(null);
        belge.setOnaylayanAd(null);
        belge.setOnayTarihi(null);
        belge.setUpdatedAt(simdi);
        TalepFkfSofBelgesi kaydedilen = fkfSofBelgeleri.saveAndFlush(belge);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.FKF_SOF_GONDERILDI, talep, kullanici,
                yardimci.kisalt(temizDosyaAdi, 500)));
        return fkfSofDto(kaydedilen);
    }

    @Transactional(readOnly = true)
    public FormDosyaCevabi fkfSofSatinAlmaDosya(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.pazarArastirmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        TalepFkfSofBelgesi belge = fkfSofBelgeleri.findByTalepId(talep.getId())
                .filter(kayit -> kayit.getGonderilenDosyaYolu() != null && !kayit.getGonderilenDosyaYolu().isBlank())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.fkfSofBulunamadi"));
        Resource kaynak = dosyaDeposu.formYukle(belge.getGonderilenDosyaYolu());
        String dosyaAdi = belge.getGonderilenDosyaAdi() != null && !belge.getGonderilenDosyaAdi().isBlank()
                ? belge.getGonderilenDosyaAdi()
                : "musfar-" + id + "-fkf-sof";
        return new FormDosyaCevabi(kaynak, dosyaDeposu.icerikTuru(belge.getGonderilenDosyaYolu()), dosyaAdi);
    }

    @Transactional
    public FkfSofBelgeDurumuDto fkfSofYoneticiYukle(Long id, Long kullaniciId, MultipartFile dosya) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = yardimci.bul(id);
        yardimci.amirOnayYetkisi(kullanici, talep);
        TalepFkfSofBelgesi belge = fkfSofBelgeleri.findByTalepId(talep.getId())
                .filter(kayit -> kayit.getGonderilenDosyaYolu() != null && !kayit.getGonderilenDosyaYolu().isBlank())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "talep.fkfSofGonderilmemis"));
        DosyaDeposu.KayitliDosya kayitli = dosyaDeposu.belgeKaydet(dosya);
        String temizDosyaAdi = guvenliBelgeAdi(kayitli.orijinalAd(), kayitli.yeniAd());
        LocalDateTime simdi = LocalDateTime.now();
        if (belge.getOnayliDosyaYolu() != null && !belge.getOnayliDosyaYolu().isBlank()) {
            olayYayinlayici.publishEvent(new TalepDosyaSilmeOlayi(belge.getOnayliDosyaYolu()));
        }
        belge.setOnayliDosyaAdi(temizDosyaAdi);
        belge.setOnayliDosyaYolu(kayitli.yeniAd());
        belge.setOnaylayanId(kullanici.getId());
        belge.setOnaylayanAd(kullanici.getAdSoyad());
        belge.setOnayTarihi(simdi);
        belge.setUpdatedAt(simdi);
        TalepFkfSofBelgesi kaydedilen = fkfSofBelgeleri.saveAndFlush(belge);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.FKF_SOF_ONAYLI_YUKLENDI, talep, kullanici,
                yardimci.kisalt(temizDosyaAdi, 500)));
        return fkfSofDto(kaydedilen);
    }

    @Transactional(readOnly = true)
    public FormDosyaCevabi fkfSofYoneticiDosya(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.pazarArastirmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        TalepFkfSofBelgesi belge = fkfSofBelgeleri.findByTalepId(talep.getId())
                .filter(kayit -> kayit.getOnayliDosyaYolu() != null && !kayit.getOnayliDosyaYolu().isBlank())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.fkfSofBulunamadi"));
        Resource kaynak = dosyaDeposu.formYukle(belge.getOnayliDosyaYolu());
        String dosyaAdi = belge.getOnayliDosyaAdi() != null && !belge.getOnayliDosyaAdi().isBlank()
                ? belge.getOnayliDosyaAdi()
                : "musfar-" + id + "-fkf-sof-onayli";
        return new FormDosyaCevabi(kaynak, dosyaDeposu.icerikTuru(belge.getOnayliDosyaYolu()), dosyaAdi);
    }

    @Transactional
    public TedarikciFormGonderimDto satinalmaFormuGonder(Long id, Long kullaniciId, Long tedarikciId,
                                                          String disTanim, String denemeKimligi, MultipartFile dosya) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.pazarArastirmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        if (tedarikciId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.tedarikciZorunlu");
        }
        String temizDisTanim = disTanimDogrula(disTanim);
        String temizDeneme = denemeKimligiTemizle(denemeKimligi);
        byte[] ozelIcerik = ozelDosyaIcerigi(dosya);
        String dosyaKaynagi = ozelIcerik != null ? "ozel" : "sistem";
        String orijinalDosyaAdi = ozelIcerik != null
                ? guvenliDosyaAdi(dosya.getOriginalFilename())
                : "fiyat-talep-formu.xlsx";
        return tedarikciyeFormGonder(talep, tedarikciId, kullanici, temizDisTanim, temizDeneme,
                ozelIcerik, dosyaKaynagi, orijinalDosyaAdi);
    }

    @Transactional
    public TalepTedarikciFormuDto tedarikciFormuYukle(Long id, Long kullaniciId, Long tedarikciId,
                                                      MultipartFile dosya, String not) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.pazarArastirmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        TalepTedarikci iliski = iliskiBul(talep.getId(), tedarikciId);
        DosyaDeposu.KayitliDosya kayitli = dosyaDeposu.formKaydet(dosya);
        TalepTedarikciFormu form = new TalepTedarikciFormu();
        form.setTalepTedarikciId(iliski.getId());
        form.setYukleyenId(kullanici.getId());
        form.setYukleyenAd(kullanici.getAdSoyad());
        form.setYuklenmeTarihi(LocalDateTime.now());
        form.setDosyaYolu(kayitli.yeniAd());
        form.setDosyaAdi(kayitli.orijinalAd());
        form.setSatinAlmaNotu(not == null ? null : yardimci.kisalt(not.trim(), 500));
        form.setAmirDurumu(AmirFormDurumu.BEKLIYOR);
        TalepTedarikciFormu kaydedilen = tedarikciFormlari.saveAndFlush(form);
        talepFormDurumunuTopla(talep, kaydedilen);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TEDARIKCI_FORMU_YUKLENDI, talep, kullanici, tedarikciId + ":" + kayitli.orijinalAd()));
        Tedarikci tedarikci = tedarikciler.findById(tedarikciId).orElse(null);
        return formDto(kaydedilen, talep.getId(), tedarikci == null ? "-" : tedarikci.getAd());
    }

    @Transactional
    public TalepTedarikciFormuDto tedarikciFormuAmirKarar(Long id, Long kayitId, Long kullaniciId, AmirFormKararIstegi istek) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = yardimci.bul(id);
        yardimci.amirOnayYetkisi(kullanici, talep);
        if (istek == null || istek.onay() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "istek.gecersiz");
        }
        TalepTedarikciFormu form = tedarikciFormlari.findById(kayitId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.formKaydiBulunamadi"));
        TalepTedarikci iliski = talepTedarikciler.findById(form.getTalepTedarikciId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.formKaydiBulunamadi"));
        if (!iliski.getTalepId().equals(talep.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.formKaydiTalebeAitDegil");
        }
        if (form.getAmirKararTarihi() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.amirKararZatenVar");
        }
        String temizNot = yardimci.temizMetin(istek.not(), 500);
        if (istek.onay()) {
            form.setAmirDurumu(AmirFormDurumu.ONAYLANDI);
            form.setAmirNotu(temizNot);
        } else {
            if (temizNot == null || temizNot.length() < 5) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "talep.redGerekcesi");
            }
            form.setAmirDurumu(AmirFormDurumu.REDDEDILDI);
            form.setAmirNotu(temizNot);
        }
        form.setAmirKararTarihi(LocalDateTime.now());
        form.setAmirKararVerenId(kullanici.getId());
        form.setAmirKararVerenAd(kullanici.getAdSoyad());
        TalepTedarikciFormu kaydedilen = tedarikciFormlari.saveAndFlush(form);
        if (istek.onay()) {
            digerBekleyenFormlariKapat(talep, kayitId);
        }
        talepFormDurumunuTopla(talep, kaydedilen);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TEDARIKCI_FORMU_AMIR_KARARI, talep, kullanici,
                (istek.onay() ? "ONAY" : "RED") + ":" + kayitId + ":" + (temizNot == null ? "" : temizNot)));
        Tedarikci tedarikci = tedarikciler.findById(iliski.getTedarikciId()).orElse(null);
        return formDto(kaydedilen, talep.getId(), tedarikci == null ? "-" : tedarikci.getAd());
    }

    @Transactional(readOnly = true)
    public List<TedarikciFormYazismaDto> tedarikciFormlari(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = yardimci.bul(id);
        yardimci.yazismaYetkisi(kullanici, talep);
        List<TalepTedarikci> iliskiler = talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(talep.getId());
        Map<Long, List<TalepTedarikciFormu>> formGruplari = tedarikciFormlari.talebeGoreListele(talep.getId()).stream()
                .collect(Collectors.groupingBy(TalepTedarikciFormu::getTalepTedarikciId));
        List<TedarikciFormYazismaDto> liste = new ArrayList<>();
        for (TalepTedarikci iliski : iliskiler) {
            Tedarikci tedarikci = tedarikciler.findById(iliski.getTedarikciId()).orElse(null);
            List<TalepTedarikciFormuDto> formDtoListe = formGruplari
                    .getOrDefault(iliski.getId(), List.of())
                    .stream()
                    .map(f -> formDto(f, talep.getId(), tedarikci == null ? "-" : tedarikci.getAd()))
                    .toList();
            liste.add(new TedarikciFormYazismaDto(
                    iliski.getTedarikciId(),
                    tedarikci == null ? "-" : tedarikci.getAd(),
                    tedarikci == null ? null : tedarikci.getEPosta(),
                    iliski.isFormGonderildiMi(),
                    iliski.getFormGonderimTarihi(),
                    iliski.getFormHataMesaji(),
                    !mailGonderici.isEnabled(),
                    iliski.getTeklifIstemeTarihi(),
                    iliski.getTeklifFiyati(),
                    iliski.getTeslimSuresi(),
                    iliski.getTeklifNotu(),
                    iliski.getTeklifKayitTarihi(),
                    formDtoListe
            ));
        }
        return liste;
    }

    @Transactional(readOnly = true)
    public FormDosyaCevabi tedarikciFormuDosya(Long id, Long kayitId, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = yardimci.bul(id);
        yardimci.yazismaYetkisi(kullanici, talep);
        TalepTedarikciFormu form = tedarikciFormlari.findById(kayitId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.formKaydiBulunamadi"));
        TalepTedarikci iliski = talepTedarikciler.findById(form.getTalepTedarikciId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.formKaydiBulunamadi"));
        if (!iliski.getTalepId().equals(talep.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.formKaydiTalebeAitDegil");
        }
        Resource kaynak = dosyaDeposu.formYukle(form.getDosyaYolu());
        String uzanti = form.getDosyaYolu().substring(form.getDosyaYolu().lastIndexOf('.') + 1);
        return new FormDosyaCevabi(kaynak, dosyaDeposu.icerikTuru(form.getDosyaYolu()),
                "tedarikci-formu-" + kayitId + "." + uzanti);
    }

    private void enUygunTeklifiTalebeYansit(Talep talep) {
        TalepTedarikci enUygun = talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(talep.getId())
                .stream()
                .filter(iliski -> iliski.getTeklifFiyati() != null)
                .min(Comparator.comparing(TalepTedarikci::getTeklifFiyati))
                .orElse(null);
        talep.setTeklifFiyati(enUygun == null ? null : enUygun.getTeklifFiyati());
        talep.setTeklifTeslimSuresi(enUygun == null ? null : enUygun.getTeslimSuresi());
        talep.setTeklifNotu(enUygun == null ? null : enUygun.getTeklifNotu());
    }

    private String disTanimDogrula(String disTanim) {
        String temiz = disTanim == null ? "" : disTanim.trim();
        if (temiz.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.disTanimZorunlu");
        }
        if (disTanim.indexOf('\n') >= 0 || disTanim.indexOf('\r') >= 0 || temiz.length() > 80) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.disTanimGecersiz");
        }
        return temiz;
    }

    private String denemeKimligiTemizle(String denemeKimligi) {
        if (denemeKimligi == null || denemeKimligi.isBlank()) {
            return UUID.randomUUID().toString();
        }
        String temiz = denemeKimligi.trim().replaceAll("[\\s\\p{Cntrl}]+", "-");
        String kisaltilmis = yardimci.kisalt(temiz, 100);
        return kisaltilmis == null || kisaltilmis.isBlank() ? UUID.randomUUID().toString() : kisaltilmis;
    }

    private byte[] ozelDosyaIcerigi(MultipartFile dosya) {
        if (dosya == null || dosya.isEmpty()) {
            return null;
        }
        dosyaDeposu.xlsxDogrula(dosya);
        try {
            return dosya.getBytes();
        } catch (IOException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.formDosyaTuru");
        }
    }

    private String guvenliDosyaAdi(String ad) {
        if (ad == null || ad.isBlank()) {
            return "Musfar-Fiyat-Teklif-Formu.xlsx";
        }
        String temiz = ad.trim();
        int ayrac = Math.max(temiz.lastIndexOf('/'), temiz.lastIndexOf('\\'));
        if (ayrac >= 0) {
            temiz = temiz.substring(ayrac + 1);
        }
        temiz = temiz.replaceAll("[\\r\\n\\p{Cntrl}]+", "_").trim();
        if (temiz.isEmpty()) {
            return "Musfar-Fiyat-Teklif-Formu.xlsx";
        }
        String kisaltilmis = yardimci.kisalt(temiz, 200);
        return kisaltilmis == null || kisaltilmis.isBlank() ? "Musfar-Fiyat-Teklif-Formu.xlsx" : kisaltilmis;
    }

    private TedarikciFormGonderimDto tedarikciyeFormGonder(Talep talep, Long tedarikciId, Kullanici gonderen,
                                                             String disTanim, String denemeKimligi,
                                                             byte[] ozelIcerik, String dosyaKaynagi,
                                                             String orijinalDosyaAdi) {
        Tedarikci tedarikci = tedarikciler.findById(tedarikciId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "tedarikci.bulunamadi"));
        TalepTedarikci iliski = talepTedarikciler.findByTalepIdAndTedarikciId(talep.getId(), tedarikciId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "talep.tedarikciTalebeBagliDegil"));
        String hata = null;
        if (!mailGonderici.isEnabled()) {
            iliski.setFormGonderildiMi(true);
            iliski.setFormGonderimTarihi(LocalDateTime.now());
            iliski.setFormHataMesaji(null);
        } else if (tedarikci.getEPosta() == null || tedarikci.getEPosta().isBlank()) {
            hata = yardimci.mesaj("tedarikci.ePostaYok");
        } else {
            try {
                LocalDateTime belgeTarihi = iliski.getFormGonderimTarihi() != null
                        ? iliski.getFormGonderimTarihi() : LocalDateTime.now();
                byte[] ekIcerik = ozelIcerik;
                if (ekIcerik == null) {
                    try (InputStream girdi = TedarikciSurecServisi.class.getResourceAsStream("/forms/fiyat-talep-formu.xlsx")) {
                        if (girdi == null) {
                            throw new IllegalStateException("Statik fiyat talep formu bulunamadi");
                        }
                        ekIcerik = girdi.readAllBytes();
                    }
                }
                Locale trLocale = Locale.forLanguageTag("tr-TR");
                String konu = mesajlar.getMessage("mail.formKonu", null, "Musfar Satın Alma Teklif Formu", trLocale)
                        + " – " + disTanim;
                String govde = mesajlar.getMessage("mail.formGovde",
                        new Object[]{htmlKacir(disTanim), talep.getMiktar() == null ? "-" : talep.getMiktar()},
                        "mail.formGovde", trLocale);
                String ekAdi = "Musfar-Fiyat-Teklif-Formu.xlsx";
                String idempotencyAnahtari = "tedarikci-form/" + talep.getId() + "/" + tedarikciId + "/" + denemeKimligi;
                mailGonderici.ekliGonder(tedarikci.getEPosta(), konu, govde, ekAdi, ekIcerik, idempotencyAnahtari);
                iliski.setFormGonderildiMi(true);
                iliski.setFormGonderimTarihi(belgeTarihi);
                iliski.setFormHataMesaji(null);
            } catch (Exception e) {
                log.error("Tedarikçi formu gönderilemedi | alıcı={} | hata={}",
                        maskele(tedarikci.getEPosta()), e.getClass().getSimpleName());
                hata = yardimci.mesaj("mail.gonderilemedi");
            }
        }
        if (hata != null) {
            iliski.setFormGonderildiMi(false);
            iliski.setFormGonderimTarihi(null);
            iliski.setFormHataMesaji(yardimci.kisalt(hata, 500));
        }
        TalepTedarikci kaydedilen = talepTedarikciler.saveAndFlush(iliski);
        String olayAyrintisi = (hata == null ? "OK" : "HATA") + ":" + tedarikciId + ":" + dosyaKaynagi + ":" + orijinalDosyaAdi;
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TEDARIKCI_FORMU_GONDERILDI, talep, gonderen,
                yardimci.kisalt(olayAyrintisi, 500)));
        return new TedarikciFormGonderimDto(
                tedarikci.getId(),
                tedarikci.getAd(),
                tedarikci.getEPosta(),
                kaydedilen.isFormGonderildiMi(),
                kaydedilen.getFormGonderimTarihi(),
                kaydedilen.getFormHataMesaji(),
                !mailGonderici.isEnabled()
        );
    }

    private TalepTedarikciFormuDto formDto(TalepTedarikciFormu form, Long talepId, String tedarikciAdi) {
        Long tedarikciId = talepTedarikciler.findById(form.getTalepTedarikciId())
                .map(TalepTedarikci::getTedarikciId).orElse(null);
        return new TalepTedarikciFormuDto(
                form.getId(),
                tedarikciId,
                tedarikciAdi,
                form.getYukleyenAd(),
                form.getYuklenmeTarihi(),
                form.getDosyaAdi(),
                "/api/talepler/" + talepId + "/tedarikci-formu/" + form.getId() + "/dosya",
                form.getSatinAlmaNotu(),
                form.getAmirDurumu() == null ? null : form.getAmirDurumu().name(),
                form.getAmirNotu(),
                form.getAmirKararTarihi(),
                form.getAmirKararVerenAd()
        );
    }

    private FkfSofBelgeDurumuDto fkfSofDto(TalepFkfSofBelgesi belge) {
        String durum;
        if (belge.getOnayliDosyaYolu() != null && !belge.getOnayliDosyaYolu().isBlank()) {
            durum = "ONAYLANDI";
        } else if (belge.getGonderilenDosyaYolu() != null && !belge.getGonderilenDosyaYolu().isBlank()) {
            durum = "YONETICIDE";
        } else {
            durum = "YOK";
        }
        return new FkfSofBelgeDurumuDto(
                durum,
                belge.getGonderilenDosyaAdi(),
                belge.getGonderenAd(),
                belge.getGonderimTarihi(),
                belge.getOnayliDosyaAdi(),
                belge.getOnaylayanAd(),
                belge.getOnayTarihi()
        );
    }

    private String guvenliBelgeAdi(String ad, String yeniAd) {
        String uzanti = yeniAd != null && yeniAd.contains(".")
                ? yeniAd.substring(yeniAd.lastIndexOf('.'))
                : "";
        String varsayilan = "fkf-sof" + uzanti;
        if (ad == null || ad.isBlank()) {
            return varsayilan;
        }
        String temiz = ad.trim();
        int ayrac = Math.max(temiz.lastIndexOf('/'), temiz.lastIndexOf('\\'));
        if (ayrac >= 0) {
            temiz = temiz.substring(ayrac + 1);
        }
        temiz = temiz.replaceAll("[\\r\\n\\p{Cntrl}]+", "_").trim();
        if (temiz.isEmpty()) {
            return varsayilan;
        }
        String kisaltilmis = yardimci.kisalt(temiz, 200);
        return kisaltilmis == null || kisaltilmis.isBlank() ? varsayilan : kisaltilmis;
    }

    private TalepTedarikci iliskiBul(Long talepId, Long tedarikciId) {
        return talepTedarikciler.findByTalepIdAndTedarikciId(talepId, tedarikciId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "talep.tedarikciTalebeBagliDegil"));
    }

    private void digerBekleyenFormlariKapat(Talep talep, Long kayitId) {
        List<TalepTedarikciFormu> digerleri = tedarikciFormlari.talebeGoreListele(talep.getId()).stream()
                .filter(diger -> !kayitId.equals(diger.getId()) && diger.getAmirDurumu() == AmirFormDurumu.BEKLIYOR)
                .toList();
        if (digerleri.isEmpty()) {
            return;
        }
        LocalDateTime kararTarihi = LocalDateTime.now();
        String sistemNotu = yardimci.mesaj("talep.digerFormOtomatikReddedildi");
        for (TalepTedarikciFormu diger : digerleri) {
            diger.setAmirDurumu(AmirFormDurumu.REDDEDILDI);
            diger.setAmirKararTarihi(kararTarihi);
            diger.setAmirNotu(sistemNotu);
        }
        tedarikciFormlari.saveAllAndFlush(digerleri);
    }

    private void talepFormDurumunuTopla(Talep talep, TalepTedarikciFormu guncelForm) {
        if (talep.isTeslimEdildiMi() || talep.isSatinAlindiMi()
                || talep.getDurum() == Durum.SATIN_ALINDI || talep.getDurum() == Durum.TESLIM_EDILDI
                || talep.getSatinAlmaFormuDurumu() == SatinAlmaFormuDurumu.TESLIM_EDILDI) {
            return;
        }
        List<TalepTedarikciFormu> formlar = tedarikciFormlari.talebeGoreListele(talep.getId());
        List<TalepTedarikciFormu> tumu = formlar == null ? new ArrayList<>() : new ArrayList<>(formlar);
        boolean mevcut = tumu.stream().anyMatch(form -> form != null && guncelForm.getId() != null
                && guncelForm.getId().equals(form.getId()));
        if (!mevcut) {
            tumu.add(guncelForm);
        }
        TalepTedarikciFormu onayli = tumu.stream()
                .filter(form -> form != null && form.getAmirDurumu() == AmirFormDurumu.ONAYLANDI)
                .max(Comparator.comparing(TalepTedarikciFormu::getAmirKararTarihi,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);
        TalepTedarikciFormu reddedilen = tumu.stream()
                .filter(form -> form != null && form.getAmirDurumu() == AmirFormDurumu.REDDEDILDI)
                .max(Comparator.comparing(TalepTedarikciFormu::getAmirKararTarihi,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);
        boolean bekleyenVar = tumu.stream()
                .anyMatch(form -> form != null && form.getAmirDurumu() == AmirFormDurumu.BEKLIYOR);
        SatinAlmaFormuDurumu yeniDurum;
        if (bekleyenVar) {
            yeniDurum = SatinAlmaFormuDurumu.AMIR_ONAYI_BEKLIYOR;
        } else if (onayli != null) {
            yeniDurum = SatinAlmaFormuDurumu.ONAYLANDI;
        } else if (reddedilen != null) {
            yeniDurum = SatinAlmaFormuDurumu.REDDEDILDI;
        } else {
            yeniDurum = talep.getSatinAlmaFormuDurumu();
        }
        if (yeniDurum == SatinAlmaFormuDurumu.AMIR_ONAYI_BEKLIYOR) {
            talep.setSatinAlmaFormuDurumu(yeniDurum);
        } else if (yeniDurum == SatinAlmaFormuDurumu.ONAYLANDI && onayli != null) {
            talep.setSatinAlmaFormuDurumu(yeniDurum);
            talep.setAmirOnayTarihi(onayli.getAmirKararTarihi());
            talep.setAmirOnayNotu(onayli.getAmirNotu());
            talep.setRedGerekcesi(null);
        } else if (yeniDurum == SatinAlmaFormuDurumu.REDDEDILDI && reddedilen != null) {
            String gerekce = reddedilen.getAmirNotu();
            talep.setSatinAlmaFormuDurumu(yeniDurum);
            talep.setAmirOnayTarihi(reddedilen.getAmirKararTarihi());
            talep.setAmirOnayNotu(gerekce);
            talep.setRedGerekcesi(gerekce);
        }
        talepler.saveAndFlush(talep);
    }

    private static String htmlKacir(String deger) {
        if (deger == null) {
            return "-";
        }
        return deger.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")
                .replace("\r\n", "<br>")
                .replace("\n", "<br>")
                .replace("\r", "<br>");
    }

    private static String maskele(String adres) {
        if (adres == null) {
            return "***";
        }
        String duzeltilen = adres.trim();
        int at = duzeltilen.lastIndexOf('@');
        if (at <= 0 || at == duzeltilen.length() - 1) {
            return "***";
        }
        return duzeltilen.substring(0, 1) + "***@" + duzeltilen.substring(at + 1);
    }

    public record FormDosyaCevabi(Resource kaynak, String icerikTuru, String dosyaAdi) {
    }
}
