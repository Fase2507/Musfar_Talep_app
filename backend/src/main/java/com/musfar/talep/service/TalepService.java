package com.musfar.talep.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.musfar.talep.audit.TalepDosyaSilmeOlayi;
import com.musfar.talep.audit.TalepOlayTuru;
import com.musfar.talep.audit.TalepOlayi;
import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Aciliyet;
import com.musfar.talep.domain.AmirFormDurumu;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kategori;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.domain.SatinAlmaFormuDurumu;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.domain.TalepTedarikci;
import com.musfar.talep.domain.TalepTedarikciFormu;
import com.musfar.talep.domain.Tedarikci;
import com.musfar.talep.dto.AmirFormKararIstegi;
import com.musfar.talep.dto.AmirOnayIstegi;
import com.musfar.talep.dto.CopKutusuTalebi;
import com.musfar.talep.dto.PazarArastirmaIstegi;
import com.musfar.talep.dto.SatinAlmaOzet;
import com.musfar.talep.dto.TalepGuncellemeIstegi;
import com.musfar.talep.dto.TalepTopluCopeTasimaSonucu;
import com.musfar.talep.dto.TalepTedarikciFormuDto;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.dto.TedarikciFormGonderimDto;
import com.musfar.talep.dto.TedarikciFormYazismaDto;
import com.musfar.talep.dto.TeklifIstegi;
import com.musfar.talep.repo.TalepRepository;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TalepService {

    private final TalepRepository talepler;
    private final KimlikService kimlikServisi;
    private final DosyaDeposu dosyaDeposu;
    private final ApplicationEventPublisher olayYayinlayici;
    private final MessageSource mesajlar;
    private final TedarikciRepository tedarikciler;
    private final TalepTedarikciRepository talepTedarikciler;
    private final TalepTedarikciFormuRepository tedarikciFormlari;
    private final MailGonderici mailGonderici;
    private final TedarikciFormuPdfServisi formPdfServisi;
    private final AyarlarService ayarlarServisi;

    public TalepService(TalepRepository talepler,
                        KimlikService kimlikServisi,
                        DosyaDeposu dosyaDeposu,
                        ApplicationEventPublisher olayYayinlayici,
                        MessageSource mesajlar,
                        TedarikciRepository tedarikciler,
                        TalepTedarikciRepository talepTedarikciler,
                        TalepTedarikciFormuRepository tedarikciFormlari,
                        MailGonderici mailGonderici,
                        TedarikciFormuPdfServisi formPdfServisi,
                        AyarlarService ayarlarServisi) {
        this.talepler = talepler;
        this.kimlikServisi = kimlikServisi;
        this.dosyaDeposu = dosyaDeposu;
        this.olayYayinlayici = olayYayinlayici;
        this.mesajlar = mesajlar;
        this.tedarikciler = tedarikciler;
        this.talepTedarikciler = talepTedarikciler;
        this.tedarikciFormlari = tedarikciFormlari;
        this.mailGonderici = mailGonderici;
        this.formPdfServisi = formPdfServisi;
        this.ayarlarServisi = ayarlarServisi;
    }

    @Transactional(readOnly = true)
    public List<TalepYaniti> listele(Durum durum, Kategori kategori, String arama, String birim, Long talepEdenId) {
        String aramaDegeri = (arama == null || arama.isBlank()) ? null : arama.trim();
        String birimDegeri = (birim == null || birim.isBlank()) ? null : birim.trim();
        return yanitlar(talepler.ara(durum, kategori, aramaDegeri, birimDegeri, talepEdenId), false);
    }

    @Transactional(readOnly = true)
    public TalepYaniti detay(Long id) {
        return yanit(bul(id), false);
    }

    @Transactional(readOnly = true)
    public List<CopKutusuTalebi> copKutusu(Long kullaniciId, String arama) {
        Kullanici k = kimlikServisi.bul(kullaniciId);
        String aramaDegeri = (arama == null || arama.isBlank()) ? null : arama.trim();
        List<Talep> liste = (k.getRol() == Rol.ADMIN)
                ? talepler.copKutusuAra(aramaDegeri)
                : talepler.copKutusuAraGorunur(k.getId(), aramaDegeri);
        return liste.stream()
                .map(this::copYaniti)
                .toList();
    }

    @Transactional
    public TalepYaniti onayla(Long id, Long kararVerenId, String not) {
        Kullanici kullanici = kimlikServisi.bul(kararVerenId);
        Talep talep = bul(id);
        kararYetkisi(kullanici, talep);
        if (talep.getDurum() == Durum.ONAYLANDI) {
            ikinciOnayKaydet(talep, kullanici);
        } else {
            kararDurumuKontrol(talep);
            String temizNot = (not == null) ? null : not.trim();
            if (temizNot != null && temizNot.length() > 500) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "talep.notUzun");
            }
            if (temizNot != null && temizNot.isEmpty()) {
                temizNot = null;
            }
            talep.setDurum(Durum.ONAYLANDI);
            talep.setKararVerenId(kullanici.getId());
            talep.setKararVerenAd(kullanici.getAdSoyad());
            talep.setKararTarihi(LocalDateTime.now());
            talep.setKararNotu(temizNot);
            talep.setRedGerekcesi(null);
        }
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_ONAYLANDI, kaydedilen, kullanici, null));
        return yanit(kaydedilen, false);
    }

    private void ikinciOnayKaydet(Talep talep, Kullanici kullanici) {
        if (talep.isSatinAlindiMi()) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.durumUygunDegil");
        }
        Long kararVerenId = talep.getKararVerenId();
        if (kararVerenId == null || kararVerenId.equals(kullanici.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.durumUygunDegil");
        }
        talep.setOnay2Id(kullanici.getId());
        talep.setOnay2Ad(kullanici.getAdSoyad());
        talep.setOnay2Tarihi(LocalDateTime.now());
    }

    @Transactional
    public TalepYaniti ikinciOnayVer(Long id, Long kullaniciId, String not) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        if (kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
        }
        Talep talep = bul(id);
        if (talep.getDurum() != Durum.ONAYLANDI || talep.isSatinAlindiMi()) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.ikinciOnayDurum");
        }
        BigDecimal tutar = talep.getTutarTahmini() == null ? BigDecimal.ZERO : talep.getTutarTahmini();
        if (tutar.compareTo(ayarlarServisi.satinAlmaEsigi()) < 0) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.ikinciOnayGerekliDegil");
        }
        if (talep.getOnay2Id() != null) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.ikinciOnayZatenVar");
        }
        String temizNot = (not == null) ? null : not.trim();
        if (temizNot != null && temizNot.length() > 500) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.notUzun");
        }
        if (temizNot != null && temizNot.isEmpty()) {
            temizNot = null;
        }
        talep.setOnay2Id(kullanici.getId());
        talep.setOnay2Ad(kullanici.getAdSoyad());
        talep.setOnay2Tarihi(LocalDateTime.now());
        talep.setOnay2Notu(temizNot);
        Talep kaydedilen = talepler.saveAndFlush(talep);
        String ayrinti = kullanici.getAdSoyad();
        if (temizNot != null) {
            ayrinti = ayrinti + " - " + temizNot;
        }
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_IKINCI_ONAYLANDI, kaydedilen, kullanici, ayrinti));
        return yanit(kaydedilen, false);
    }

    @Transactional
    public TalepYaniti reddet(Long id, Long kararVerenId, String gerekce) {
        Kullanici kullanici = kimlikServisi.bul(kararVerenId);
        Talep talep = bul(id);
        kararYetkisi(kullanici, talep);
        kararDurumuKontrol(talep);
        String temiz = (gerekce == null) ? "" : gerekce.trim();
        if (temiz.length() < 5 || temiz.length() > 500) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.redGerekcesi");
        }
        talep.setDurum(Durum.REDDEDILDI);
        talep.setKararVerenId(kullanici.getId());
        talep.setKararVerenAd(kullanici.getAdSoyad());
        talep.setKararTarihi(LocalDateTime.now());
        talep.setKararNotu(null);
        talep.setRedGerekcesi(temiz);
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_REDDEDILDI, kaydedilen, kullanici, temiz));
        return yanit(kaydedilen, false);
    }

    @Transactional
    public TalepYaniti satinAl(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        satinAlmaYetkisi(kullanici);
        Talep talep = bul(id);
        if (talep.getDurum() != Durum.ONAYLANDI) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.satinAlmaDurum");
        }
        if (talep.isSatinAlindiMi()) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.zatenSatinAlindi");
        }
        BigDecimal tutar = talep.getTutarTahmini() == null ? BigDecimal.ZERO : talep.getTutarTahmini();
        if (tutar.compareTo(ayarlarServisi.satinAlmaEsigi()) >= 0 && talep.getOnay2Id() == null) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.ikinciOnayGerekli");
        }
        talep.setDurum(Durum.SATIN_ALINDI);
        talep.setSatinAlindiMi(true);
        talep.setSatinAlmaTarihi(LocalDateTime.now());
        talep.setSatinAlanId(kullanici.getId());
        talep.setSatinAlanAd(kullanici.getAdSoyad());
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_SATIN_ALINDI, kaydedilen, kullanici, null));
        return yanit(kaydedilen, false);
    }

    @Transactional
    public TalepYaniti teslimEt(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        satinAlmaYetkisi(kullanici);
        Talep talep = bul(id);
        if (talep.getDurum() != Durum.SATIN_ALINDI) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.teslimDurum");
        }
        if (talep.isTeslimEdildiMi()) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.zatenTeslimEdildi");
        }
        talep.setDurum(Durum.TESLIM_EDILDI);
        talep.setTeslimEdildiMi(true);
        talep.setTeslimTarihi(LocalDateTime.now());
        talep.setTeslimEdenId(kullanici.getId());
        talep.setTeslimEdenAd(kullanici.getAdSoyad());
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_TESLIM_EDILDI, kaydedilen, kullanici, null));
        return yanit(kaydedilen, false);
    }


    @Transactional
    public TalepYaniti pazarArastirmaBaslat(Long id, Long kullaniciId, PazarArastirmaIstegi istek) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        pazarArastirmaYetkisi(kullanici);
        Talep talep = bul(id);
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
        return yanit(kaydedilen, false);
    }

    @Transactional
    public TalepYaniti teklifKaydet(Long id, Long kullaniciId, TeklifIstegi istek) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        pazarArastirmaYetkisi(kullanici);
        Talep talep = bul(id);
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
        String teslimSuresi = temizMetin(istek.teslimSuresi(), 100);
        String teklifNotu = temizMetin(istek.not(), 1000);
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
        return yanit(kaydedilen, false);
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

    private String temizMetin(String deger, int max) {
        if (deger == null) {
            return null;
        }
        String temiz = deger.trim();
        if (temiz.isEmpty()) {
            return null;
        }
        if (temiz.length() > max) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.notUzun");
        }
        return temiz;
    }

    @Transactional
    public TalepYaniti satinalmaFormuOlustur(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        pazarArastirmaYetkisi(kullanici);
        Talep talep = bul(id);
        if (talep.getSatinAlmaFormuDurumu() != SatinAlmaFormuDurumu.TEKLIF_ALINDI) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.formOlusturDurum");
        }
        talep.setSatinAlmaFormuDokumu("frontend");
        talep.setSatinAlmaFormuDurumu(SatinAlmaFormuDurumu.AMIR_ONAYI_BEKLIYOR);
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.SATIN_ALMA_FORMU_OLUSTURULDU, kaydedilen, kullanici, "frontend"));
        return yanit(kaydedilen, false);
    }

    @Transactional
    public TalepYaniti amirOnay(Long id, Long kullaniciId, AmirOnayIstegi istek) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = bul(id);
        if (talep.getSatinAlmaFormuDurumu() != SatinAlmaFormuDurumu.AMIR_ONAYI_BEKLIYOR) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.amirOnayDurum");
        }
        amirOnayYetkisi(kullanici, talep);
        if (istek == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "istek.gecersiz");
        }
        String gerekce = (istek.gerekce() == null) ? null : istek.gerekce().trim();
        if (gerekce != null && gerekce.isEmpty()) {
            gerekce = null;
        }
        if (istek.onay()) {
            talep.setSatinAlmaFormuDurumu(SatinAlmaFormuDurumu.ONAYLANDI);
            talep.setAmirOnayTarihi(LocalDateTime.now());
            talep.setAmirOnayNotu(null);
            talep.setRedGerekcesi(null);
        } else {
            if (gerekce == null || gerekce.length() < 5) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "talep.redGerekcesi");
            }
            talep.setSatinAlmaFormuDurumu(SatinAlmaFormuDurumu.REDDEDILDI);
            talep.setAmirOnayTarihi(LocalDateTime.now());
            talep.setAmirOnayNotu(gerekce);
            talep.setRedGerekcesi(gerekce);
        }
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.AMIR_ONAY_VERILDI, kaydedilen, kullanici, gerekce));
        return yanit(kaydedilen, false);
    }

    @Transactional(readOnly = true)
    public Resource satinalmaFormuIndir(Long id) {
        Talep talep = bul(id);
        byte[] pdf = satinAlmaFormuPdfOlustur(talep);
        return new ByteArrayResource(pdf);
    }

    @Transactional
    public List<TedarikciFormGonderimDto> satinalmaFormuGonder(Long id, Long kullaniciId, List<Long> tedarikciIdList) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        pazarArastirmaYetkisi(kullanici);
        Talep talep = bul(id);
        if (tedarikciIdList == null || tedarikciIdList.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.tedarikciZorunlu");
        }
        List<TedarikciFormGonderimDto> sonuclar = new ArrayList<>();
        for (Long tedarikciId : tedarikciIdList.stream().filter(Objects::nonNull).distinct().toList()) {
            sonuclar.add(tedarikciyeFormGonder(talep, tedarikciId, kullanici));
        }
        return sonuclar;
    }

    private TedarikciFormGonderimDto tedarikciyeFormGonder(Talep talep, Long tedarikciId, Kullanici gonderen) {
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
            hata = mesaj("tedarikci.ePostaYok");
        } else {
            try {
                byte[] pdf = formPdfServisi.olustur(talep, tedarikci);
                String konu = "Musfar Satın Alma Teklif Formu - Talep No " + talep.getId();
                String govde = mesaj("mail.formGovde", talep.getBaslik() == null ? "-" : talep.getBaslik(), talep.getId());
                String ekAdi = "musfar-satinalma-formu-" + talep.getId() + ".pdf";
                mailGonderici.ekliGonder(tedarikci.getEPosta(), konu, govde, ekAdi, pdf);
                iliski.setFormGonderildiMi(true);
                iliski.setFormGonderimTarihi(LocalDateTime.now());
                iliski.setFormHataMesaji(null);
            } catch (Exception e) {
                hata = mesaj("mail.gonderilemedi");
            }
        }
        if (hata != null) {
            iliski.setFormGonderildiMi(false);
            iliski.setFormGonderimTarihi(null);
            iliski.setFormHataMesaji(kisalt(hata, 500));
        }
        TalepTedarikci kaydedilen = talepTedarikciler.saveAndFlush(iliski);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TEDARIKCI_FORMU_GONDERILDI, talep, gonderen,
                (hata == null ? "OK" : "HATA") + ":" + tedarikciId));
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

    @Transactional
    public TalepTedarikciFormuDto tedarikciFormuYukle(Long id, Long kullaniciId, Long tedarikciId,
                                                      MultipartFile dosya, String not) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        pazarArastirmaYetkisi(kullanici);
        Talep talep = bul(id);
        TalepTedarikci iliski = iliskiBul(talep.getId(), tedarikciId);
        DosyaDeposu.KayitliDosya kayitli = dosyaDeposu.formKaydet(dosya);
        TalepTedarikciFormu form = new TalepTedarikciFormu();
        form.setTalepTedarikciId(iliski.getId());
        form.setYukleyenId(kullanici.getId());
        form.setYukleyenAd(kullanici.getAdSoyad());
        form.setYuklenmeTarihi(LocalDateTime.now());
        form.setDosyaYolu(kayitli.yeniAd());
        form.setDosyaAdi(kayitli.orijinalAd());
        form.setSatinAlmaNotu(not == null ? null : kisalt(not.trim(), 500));
        form.setAmirDurumu(AmirFormDurumu.BEKLIYOR);
        TalepTedarikciFormu kaydedilen = tedarikciFormlari.saveAndFlush(form);
        if (talep.getSatinAlmaFormuDurumu() == SatinAlmaFormuDurumu.REDDEDILDI) {
            talep.setSatinAlmaFormuDurumu(SatinAlmaFormuDurumu.AMIR_ONAYI_BEKLIYOR);
            talepler.saveAndFlush(talep);
        }
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TEDARIKCI_FORMU_YUKLENDI, talep, kullanici, tedarikciId + ":" + kayitli.orijinalAd()));
        Tedarikci tedarikci = tedarikciler.findById(tedarikciId).orElse(null);
        return formDto(kaydedilen, talep.getId(), tedarikci == null ? "-" : tedarikci.getAd());
    }

    @Transactional
    public TalepTedarikciFormuDto tedarikciFormuAmirKarar(Long id, Long kayitId, Long kullaniciId, AmirFormKararIstegi istek) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = bul(id);
        amirOnayYetkisi(kullanici, talep);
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
        String temizNot = (istek.not() == null) ? null : istek.not().trim();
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
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TEDARIKCI_FORMU_AMIR_KARARI, talep, kullanici,
                (istek.onay() ? "ONAY" : "RED") + ":" + kayitId + ":" + (temizNot == null ? "" : temizNot)));
        Tedarikci tedarikci = tedarikciler.findById(iliski.getTedarikciId()).orElse(null);
        return formDto(kaydedilen, talep.getId(), tedarikci == null ? "-" : tedarikci.getAd());
    }

    @Transactional(readOnly = true)
    public List<TedarikciFormYazismaDto> tedarikciFormlari(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = bul(id);
        yazismaYetkisi(kullanici, talep);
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
        Talep talep = bul(id);
        yazismaYetkisi(kullanici, talep);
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

    private TalepTedarikci iliskiBul(Long talepId, Long tedarikciId) {
        return talepTedarikciler.findByTalepIdAndTedarikciId(talepId, tedarikciId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "talep.tedarikciTalebeBagliDegil"));
    }

    private String mesaj(String kod, Object... argumanlar) {
        return mesajlar.getMessage(kod, argumanlar, kod, LocaleContextHolder.getLocale());
    }

    private void yazismaYetkisi(Kullanici kullanici, Talep talep) {
        if (kullanici.getRol() == Rol.ADMIN || kullanici.getRol() == Rol.SATIN_ALMA) {
            return;
        }
        if (kullanici.getRol() == Rol.BIRIM_AMIRI && kullanici.getBirim() != null
                && kullanici.getBirim().equals(talep.getBirim())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "talep.yazismaYetkisiz");
    }

    public record FormDosyaCevabi(Resource kaynak, String icerikTuru, String dosyaAdi) {
    }


    @Transactional(readOnly = true)
    public List<TalepYaniti> kuyrukListele(String durum, String birim, String arama) {
        String aramaDegeri = (arama == null || arama.isBlank()) ? null : arama.trim();
        String birimDegeri = (birim == null || birim.isBlank()) ? null : birim.trim();
        List<Durum> durumlar = kuyrukDurumlari(durum);
        if (durumlar.isEmpty()) {
            return List.of();
        }
        List<Talep> kuyruk = talepler.kuyrukAra(durumlar, Durum.ONAYLANDI, birimDegeri, aramaDegeri).stream()
                .sorted(Comparator.comparingInt(t -> t.getSira() == null ? Integer.MAX_VALUE : t.getSira()))
                .toList();
        return yanitlar(kuyruk, false);
    }

    private List<Durum> kuyrukDurumlari(String durum) {
        if (durum == null || durum.isBlank()) {
            return List.of(Durum.ONAYLANDI, Durum.SATIN_ALINDI, Durum.TESLIM_EDILDI);
        }
        return switch (durum.trim()) {
            case "BEKLIYOR" -> List.of(Durum.ONAYLANDI);
            case "SATIN_ALINDI" -> List.of(Durum.SATIN_ALINDI);
            case "TESLIM_EDILDI" -> List.of(Durum.TESLIM_EDILDI);
            default -> List.of();
        };
    }

    @Transactional
    public void kuyrukSirala(Map<Long, Integer> siralar) {
        if (siralar == null || siralar.isEmpty()) {
            return;
        }
        List<Long> idler = siralar.keySet().stream().sorted().toList();
        List<Talep> kilitliTalepler = talepler.kilitleVeGetir(idler);
        if (kilitliTalepler.size() != idler.size()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi");
        }
        for (Talep talep : kilitliTalepler) {
            talep.setSira(siralar.get(talep.getId()));
        }
        talepler.flush();
    }

    @Transactional(readOnly = true)
    public SatinAlmaOzet satinAlmaOzet() {
        BigDecimal toplam = BigDecimal.ZERO;
        long bekleyen = 0;
        long satinAlinan = 0;
        long teslimEdilen = 0;
        List<Object[]> gruplar = talepler.satinAlmaOzetGruplari(
                List.of(Durum.ONAYLANDI, Durum.SATIN_ALINDI, Durum.TESLIM_EDILDI));
        for (Object[] grup : gruplar) {
            Durum durum = (Durum) grup[0];
            boolean satinAlindiMi = Boolean.TRUE.equals(grup[1]);
            long adet = ((Number) grup[2]).longValue();
            BigDecimal tutar = (BigDecimal) grup[3];
            boolean kuyrukta = (durum == Durum.ONAYLANDI && !satinAlindiMi)
                    || durum == Durum.SATIN_ALINDI
                    || durum == Durum.TESLIM_EDILDI;
            if (kuyrukta) {
                toplam = toplam.add(tutar == null ? BigDecimal.ZERO : tutar);
            }
            if (durum == Durum.ONAYLANDI && !satinAlindiMi) {
                bekleyen += adet;
            } else if (durum == Durum.SATIN_ALINDI) {
                satinAlinan += adet;
            } else if (durum == Durum.TESLIM_EDILDI) {
                teslimEdilen += adet;
            }
        }
        return new SatinAlmaOzet(toplam, bekleyen, satinAlinan, teslimEdilen);
    }

    private void satinAlmaYetkisi(Kullanici kullanici) {
        if (kullanici.getRol() != Rol.SATIN_ALMA && kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
        }
    }

    @Transactional
    public void sil(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = bul(id);
        boolean admin = kullanici.getRol() == Rol.ADMIN;
        if (!admin) {
            if (talep.getDurum() != Durum.YENI) {
                throw new ApiException(HttpStatus.CONFLICT, "talep.silmeDurum");
            }
            boolean satinAlma = kullanici.getRol() == Rol.SATIN_ALMA;
            boolean sahibi = talep.getTalepEdenId().equals(kullanici.getId());
            if (!satinAlma && !sahibi) {
                throw new ApiException(HttpStatus.FORBIDDEN, "talep.silmeYetkisiz");
            }
        }
        talep.setSilindi(true);
        talep.setSilinmeTarihi(LocalDateTime.now());
        talep.setSilenId(kullanici.getId());
        talep.setSilenAd(kullanici.getAdSoyad());
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_SILINDI, kaydedilen, kullanici, null));
    }

    @Transactional
    public TalepTopluCopeTasimaSonucu topluCopeTasima(List<Long> talepIdleri, Long kullaniciId) {
        List<Long> idler = talepIdleri == null
                ? List.of()
                : talepIdleri.stream().filter(Objects::nonNull).distinct().toList();
        List<TalepTopluCopeTasimaSonucu.Atlanan> atlananlar = new ArrayList<>();
        int tasinan = 0;
        for (Long id : idler) {
            String baslik = null;
            try {
                baslik = bul(id).getBaslik();
                sil(id, kullaniciId);
                tasinan++;
            } catch (ApiException hata) {
                atlananlar.add(new TalepTopluCopeTasimaSonucu.Atlanan(
                        id, baslik, mesaj(hata.getHataKodu(), hata.getArgumanlar())));
            } catch (DataIntegrityViolationException hata) {
                throw new ApiException(HttpStatus.CONFLICT, "talep.topluTasimaVeriButunlugu");
            } catch (RuntimeException hata) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "talep.topluTasimaIslemYapilmadi");
            }
        }
        return new TalepTopluCopeTasimaSonucu(tasinan, atlananlar);
    }

    @Transactional
    public TalepYaniti geriYukle(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = talepler.findByIdAndSilindiTrue(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));
        boolean admin = kullanici.getRol() == Rol.ADMIN;
        boolean silen = talep.getSilenId() != null && talep.getSilenId().equals(kullanici.getId());
        boolean talepEden = talep.getTalepEdenId() != null && talep.getTalepEdenId().equals(kullanici.getId());
        if (!admin && !silen && !talepEden) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.geriYuklemeYetkisiz");
        }
        talep.setSilindi(false);
        talep.setSilinmeTarihi(null);
        talep.setSilenId(null);
        talep.setSilenAd(null);
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_GERI_YUKLENDI, kaydedilen, kullanici, null));
        return yanit(kaydedilen, false);
    }

    @Transactional
    public void kaliciSil(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = talepler.findByIdAndSilindiTrue(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));
        if (kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.kaliciSilmeYetkisiz");
        }
        kaliciSilHazirla(talep, kullanici);
        talepler.delete(talep);
        talepler.flush();
    }

    @Transactional
    public void copKutusuTopluSil(List<Long> talepIdleri, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        if (kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.kaliciSilmeYetkisiz");
        }
        List<Long> hedefIdler;
        if (talepIdleri == null || talepIdleri.isEmpty()) {
            hedefIdler = talepler.findBySilindiTrue(Sort.unsorted()).stream().map(Talep::getId).toList();
        } else {
            hedefIdler = talepIdleri;
        }
        for (Long tid : hedefIdler) {
            Talep talep = talepler.findByIdAndSilindiTrue(tid)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));
            kaliciSilHazirla(talep, kullanici);
            talepler.delete(talep);
        }
        talepler.flush();
    }

    private void kaliciSilHazirla(Talep talep, Kullanici kullanici) {
        List<TalepTedarikciFormu> formlar = tedarikciFormlari.talebeGoreListele(talep.getId());
        for (TalepTedarikciFormu form : formlar) {
            String dosyaYolu = form.getDosyaYolu();
            if (dosyaYolu != null && !dosyaYolu.isBlank()) {
                olayYayinlayici.publishEvent(new TalepDosyaSilmeOlayi(dosyaYolu));
            }
        }
        tedarikciFormlari.deleteAllInBatch(formlar);
        tedarikciFormlari.flush();
        List<TalepTedarikci> iliskiler = talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(talep.getId());
        talepTedarikciler.deleteAllInBatch(iliskiler);
        talepTedarikciler.flush();
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_KALICI_SILINDI, talep, kullanici, null));
        String dosyaAdi = talep.getFotoYolu();
        if (dosyaAdi != null && !dosyaAdi.isBlank()) {
            olayYayinlayici.publishEvent(new TalepDosyaSilmeOlayi(dosyaAdi));
        }
    }

    @Transactional
    public TalepYaniti olustur(Long kullaniciId,
                               String baslik,
                               String aciklama,
                               String kategori,
                               BigDecimal tutarTahmini,
                               Integer miktar,
                               Aciliyet aciliyet,
                               String tedarikciButce,
                               String yorumEksikBilgi,
                               MultipartFile foto) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        String baslikT = baslik == null ? "" : baslik.trim();
        String aciklamaT = aciklama == null ? "" : aciklama.trim();
        if (baslikT.length() < 3 || baslikT.length() > 120) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.baslikUzunluk");
        }
        if (aciklamaT.length() < 5 || aciklamaT.length() > 1000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.aciklamaUzunluk");
        }
        if (tutarTahmini != null && tutarTahmini.signum() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.tutarNegatif");
        }
        Kategori kat;
        try {
            kat = Kategori.valueOf(kategori == null ? "" : kategori.trim());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.kategoriGecersiz");
        }
        boolean mukerrer = false;
        if (aciliyet != null) {
            LocalDateTime sinir = LocalDateTime.now().minusHours(24);
            List<Talep> benzer = talepler.findByBaslikAndTalepEdenIdAndAciliyetAndCreatedAtAfterAndSilindiFalse(
                    baslikT, kullanici.getId(), aciliyet, sinir);
            mukerrer = !benzer.isEmpty();
        }
        DosyaDeposu.KayitliDosya kayitli = dosyaDeposu.kaydet(foto);
        Talep talep = new Talep();
        talep.setBaslik(baslikT);
        talep.setAciklama(aciklamaT);
        talep.setKategori(kat);
        talep.setDurum(Durum.YENI);
        talep.setTalepEdenId(kullanici.getId());
        talep.setTalepEdenAd(kullanici.getAdSoyad());
        talep.setBirim(kullanici.getBirim());
        talep.setTutarTahmini(tutarTahmini);
        talep.setMiktar(miktar);
        talep.setAciliyet(aciliyet);
        talep.setTedarikciButce(tedarikciButce);
        talep.setYorumEksikBilgi(yorumEksikBilgi);
        talep.setMukerrerUyarisiGonderildiMi(mukerrer);
        if (kayitli != null) {
            talep.setFotoYolu(kayitli.yeniAd());
            talep.setFotoAdi(kayitli.orijinalAd());
        }
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_OLUSTURULDU, kaydedilen, kullanici, null));
        return yanit(kaydedilen, mukerrer);
    }

    @Transactional
    public TalepYaniti guncelle(Long id, Long kullaniciId, TalepGuncellemeIstegi istek) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = bul(id);
        boolean sahibi = talep.getTalepEdenId().equals(kullanici.getId());
        if (!sahibi || talep.getDurum() != Durum.YENI) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.duzenlemeDurum");
        }
        if (istek == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "istek.gecersiz");
        }
        String baslikT = istek.baslik() == null ? "" : istek.baslik().trim();
        String aciklamaT = istek.aciklama() == null ? "" : istek.aciklama().trim();
        if (baslikT.length() < 3 || baslikT.length() > 120) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.baslikUzunluk");
        }
        if (aciklamaT.length() < 5 || aciklamaT.length() > 1000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.aciklamaUzunluk");
        }
        Kategori kat;
        try {
            kat = Kategori.valueOf(istek.kategori() == null ? "" : istek.kategori().trim());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.kategoriGecersiz");
        }
        Integer miktar = istek.miktar();
        if (miktar == null || miktar < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.miktarGecersiz");
        }
        BigDecimal tutarTahmini = istek.tutarTahmini();
        if (tutarTahmini != null && tutarTahmini.signum() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.tutarNegatif");
        }
        Aciliyet aciliyet = null;
        if (istek.aciliyet() != null && !istek.aciliyet().isBlank()) {
            try {
                aciliyet = Aciliyet.valueOf(istek.aciliyet().trim());
            } catch (IllegalArgumentException e) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "talep.aciliyetGecersiz");
            }
        }
        talep.setBaslik(baslikT);
        talep.setAciklama(aciklamaT);
        talep.setKategori(kat);
        talep.setTutarTahmini(tutarTahmini);
        talep.setMiktar(miktar);
        talep.setAciliyet(aciliyet);
        talep.setTedarikciButce(temizMetin(istek.tedarikciButce(), 255));
        talep.setYorumEksikBilgi(temizMetin(istek.yorumEksikBilgi(), 1000));
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_GUNCELLENDI, kaydedilen, kullanici, null));
        return yanit(kaydedilen, false);
    }

    @Transactional(readOnly = true)
    public FotoCevabi foto(Long id) {
        Talep talep = bul(id);
        if (talep.getFotoYolu() == null || talep.getFotoYolu().isBlank()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "talep.fotoYok");
        }
        Resource kaynak = dosyaDeposu.yukle(talep.getFotoYolu());
        String tur = dosyaDeposu.icerikTuru(talep.getFotoYolu());
        return new FotoCevabi(kaynak, tur);
    }

    private void pazarArastirmaYetkisi(Kullanici kullanici) {
        if (kullanici.getRol() != Rol.SATIN_ALMA && kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
        }
    }

    private void amirOnayYetkisi(Kullanici kullanici, Talep talep) {
        if (kullanici.getRol() == Rol.ADMIN) {
            return;
        }
        if (kullanici.getRol() == Rol.BIRIM_AMIRI && kullanici.getBirim() != null
                && kullanici.getBirim().equals(talep.getBirim())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
    }

    private byte[] satinAlmaFormuPdfOlustur(Talep talep) {
        try (ByteArrayOutputStream cikti = new ByteArrayOutputStream()) {
            Document belge = new Document(PageSize.A4, 36, 36, 40, 36);
            PdfWriter.getInstance(belge, cikti);
            belge.open();

            Font baslikFont = pdfFont(16, Font.BOLD);
            Font etiketFont = pdfFont(9, Font.BOLD);
            Font degerFont = pdfFont(9, Font.NORMAL);
            Font bolumFont = pdfFont(10, Font.BOLD);
            Font kucukFont = pdfFont(8, Font.NORMAL);

            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
            DateTimeFormatter df = DateTimeFormatter.ofPattern("dd.MM.yyyy");
            String bugun = LocalDate.now().format(df);
            String belgeNo = "SAF-" + talep.getId() + "-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            AmirOnayOzeti amirOnay = etkinAmirOnay(talep);

            PdfPTable ust = new PdfPTable(2);
            ust.setWidthPercentage(100f);
            ust.setWidths(new float[]{68f, 32f});

            PdfPCell sol = new PdfPCell();
            sol.setBorder(Rectangle.BOX);
            sol.setPadding(10f);
            sol.setVerticalAlignment(Element.ALIGN_MIDDLE);
            sol.addElement(new Paragraph("MUSFAR", baslikFont));
            sol.addElement(new Paragraph("SATIN ALMA / TEKLİF DEĞERLENDİRME FORMU", bolumFont));
            sol.addElement(new Paragraph("Karşı kuruma gönderilecek resmi satın alma formu", kucukFont));

            PdfPCell sag = new PdfPCell();
            sag.setBorder(Rectangle.BOX);
            sag.setPadding(10f);
            sag.addElement(new Paragraph("Belge No: " + belgeNo, degerFont));
            sag.addElement(new Paragraph("Belge Tarihi: " + bugun, degerFont));
            sag.addElement(new Paragraph("Talep No: " + deger(talep.getId()), degerFont));
            sag.addElement(new Paragraph("Talep Durumu: " + etiketliDurum(talep.getDurum()), degerFont));

            ust.addCell(sol);
            ust.addCell(sag);
            ust.setSpacingAfter(12f);
            belge.add(ust);

            belge.add(bolumBaslikTablo("TALEP BİLGİLERİ", bolumFont));
            PdfPTable talepTablo = bilgiTablosu();
            bilgiSatiri(talepTablo, "Talep No", deger(talep.getId()), "Oluşturma Tarihi",
                    talep.getCreatedAt() == null ? "-" : talep.getCreatedAt().format(dtf), etiketFont, degerFont);
            bilgiSatiri(talepTablo, "Başlık", deger(talep.getBaslik()), "Durum",
                    etiketliDurum(talep.getDurum()), etiketFont, degerFont);
            bilgiSatiri(talepTablo, "Talep Eden", deger(talep.getTalepEdenAd()), "Birim",
                    deger(talep.getBirim()), etiketFont, degerFont);
            bilgiSatiri(talepTablo, "Kategori", etiketliKategori(talep.getKategori()), "Aciliyet",
                    talep.getAciliyet() == null ? "Belirtilmedi" : talep.getAciliyet().name(), etiketFont, degerFont);
            bilgiSatiri(talepTablo, "Miktar", deger(talep.getMiktar()), "Tahmini Tutar",
                    tutarPdf(talep.getTutarTahmini()), etiketFont, degerFont);
            aciklamaSatiri(talepTablo, "Açıklama", deger(talep.getAciklama()), etiketFont, degerFont);
            talepTablo.setSpacingAfter(10f);
            belge.add(talepTablo);

            belge.add(bolumBaslikTablo("TEDARİKÇİ / FİRMA VE TEKLİF BİLGİLERİ", bolumFont));
            PdfPTable teklifTablo = bilgiTablosu();
            List<String[]> tedarikciBilgileri = tedarikciSatirlari(talep);
            if (tedarikciBilgileri.isEmpty()) {
                aciklamaSatiri(teklifTablo, "Firma / Yetkili / İletişim", "Belirtilmedi", etiketFont, degerFont);
            } else {
                for (int i = 0; i < tedarikciBilgileri.size(); i++) {
                    String[] s = tedarikciBilgileri.get(i);
                    String baslik = tedarikciBilgileri.size() == 1 ? "Firma Adı" : ("Firma " + (i + 1));
                    bilgiSatiri(teklifTablo, baslik, deger(s[0]), "Yetkili Kişi / İsim", deger(s[1]), etiketFont, degerFont);
                    aciklamaSatiri(teklifTablo, "İletişim Bilgisi", deger(s[2]), etiketFont, degerFont);
                }
            }
            bilgiSatiri(teklifTablo, "Teklif Fiyatı", tutarPdf(talep.getTeklifFiyati()), "Miktar",
                    deger(talep.getMiktar()), etiketFont, degerFont);
            bilgiSatiri(teklifTablo, "Teslim Süresi", deger(talep.getTeklifTeslimSuresi()), "Form Durumu",
                    etiketliFormDurumu(amirOnay.durumu()), etiketFont, degerFont);
            aciklamaSatiri(teklifTablo, "Teklif Notu", deger(talep.getTeklifNotu()), etiketFont, degerFont);
            teklifTablo.setSpacingAfter(10f);
            belge.add(teklifTablo);

            belge.add(bolumBaslikTablo("ONAY / DURUM BİLGİLERİ", bolumFont));
            PdfPTable onayTablo = bilgiTablosu();
            bilgiSatiri(onayTablo, "Talep Onayı", deger(talep.getKararVerenAd()), "Onay Tarihi",
                    talep.getKararTarihi() == null ? "Belirtilmedi" : talep.getKararTarihi().format(dtf), etiketFont, degerFont);
            bilgiSatiri(onayTablo, "Amir Onaylayan", deger(amirOnay.verenAd()), "Amir Onay Tarihi",
                    amirOnay.tarihi() == null ? "Belirtilmedi" : amirOnay.tarihi().format(dtf), etiketFont, degerFont);
            aciklamaSatiri(onayTablo, "Talep Onay Notu", deger(talep.getKararNotu()), etiketFont, degerFont);
            aciklamaSatiri(onayTablo, "Amir Onay/Red Notu", deger(amirOnay.notu()), etiketFont, degerFont);
            aciklamaSatiri(onayTablo, "Red Gerekçesi", deger(talep.getRedGerekcesi()), etiketFont, degerFont);
            onayTablo.setSpacingAfter(12f);
            belge.add(onayTablo);

            belge.add(bolumBaslikTablo("İMZA / ONAY ALANLARI", bolumFont));
            PdfPTable imza = new PdfPTable(3);
            imza.setWidthPercentage(100f);
            imza.setWidths(new float[]{34f, 33f, 33f});
            imzaHucre(imza, "Hazırlayan (Satın Alma)\n\nAd Soyad / Ünvan:\n\nİmza:\n\nTarih:", degerFont);
            imzaHucre(imza, "Onaylayan (Birim Amiri / Yetkili)\n\nAd Soyad / Ünvan:\n\nİmza:\n\nTarih:", degerFont);
            imzaHucre(imza, "Karşı Kurum Yetkilisi\n\nFirma / Ad Soyad / Ünvan:\n\nİmza / Kaşe:\n\nTarih:", degerFont);
            imza.setSpacingAfter(10f);
            belge.add(imza);

            Paragraph alt = new Paragraph("Bu belge " + talep.getId() + " numaralı talep için sistem üzerinden "
                    + LocalDateTime.now().format(dtf) + " tarihinde oluşturulmuştur.", kucukFont);
            alt.setAlignment(Element.ALIGN_CENTER);
            belge.add(alt);

            belge.close();
            return cikti.toByteArray();
        } catch (Exception e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
    }

    private PdfPTable bolumBaslikTablo(String baslik, Font font) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100f);
        PdfPCell c = new PdfPCell(new Phrase(baslik, font));
        c.setBackgroundColor(new Color(242, 244, 247));
        c.setPadding(6f);
        c.setBorder(Rectangle.BOX);
        t.addCell(c);
        t.setSpacingAfter(4f);
        return t;
    }

    private PdfPTable bilgiTablosu() {
        PdfPTable t = new PdfPTable(4);
        t.setWidthPercentage(100f);
        try {
            t.setWidths(new float[]{22f, 28f, 22f, 28f});
        } catch (Exception ignored) {
        }
        return t;
    }

    private void bilgiSatiri(PdfPTable tablo, String e1, String d1, String e2, String d2, Font etiket, Font deger) {
        hucre(tablo, e1, etiket, true);
        hucre(tablo, d1, deger, false);
        hucre(tablo, e2, etiket, true);
        hucre(tablo, d2, deger, false);
    }

    private void aciklamaSatiri(PdfPTable tablo, String etiketMetni, String degerMetni, Font etiket, Font deger) {
        hucre(tablo, etiketMetni, etiket, true);
        PdfPCell c = new PdfPCell(new Phrase(degerMetni == null ? "-" : degerMetni, deger));
        c.setColspan(3);
        c.setPadding(6f);
        c.setBorder(Rectangle.BOX);
        c.setMinimumHeight(18f);
        tablo.addCell(c);
    }

    private void hucre(PdfPTable tablo, String metin, Font font, boolean baslik) {
        PdfPCell c = new PdfPCell(new Phrase(metin == null ? "-" : metin, font));
        c.setPadding(6f);
        c.setBorder(Rectangle.BOX);
        if (baslik) {
            c.setBackgroundColor(new Color(250, 250, 250));
        }
        tablo.addCell(c);
    }

    private void imzaHucre(PdfPTable tablo, String metin, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(metin, font));
        c.setBorder(Rectangle.BOX);
        c.setPadding(8f);
        c.setMinimumHeight(90f);
        c.setVerticalAlignment(Element.ALIGN_TOP);
        tablo.addCell(c);
    }

    private Font pdfFont(int boyut, int stil) {
        try (InputStream is = TalepService.class.getResourceAsStream("/fonts/arial.ttf")) {
            if (is != null) {
                byte[] bytes = is.readAllBytes();
                BaseFont bf = BaseFont.createFont("embedded.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null);
                return new Font(bf, boyut, stil);
            }
        } catch (Exception ignored) {
        }
        return new Font(Font.HELVETICA, boyut, stil);
    }

    private List<String[]> tedarikciSatirlari(Talep talep) {
        List<String[]> satirlar = new ArrayList<>();
        List<TalepTedarikci> iliskiler = talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(talep.getId());
        for (TalepTedarikci iliski : iliskiler) {
            Tedarikci t = tedarikciler.findById(iliski.getTedarikciId()).orElse(null);
            if (t != null) {
                String yetkili = (t.getYetkiliKisi() == null || t.getYetkiliKisi().isBlank()) ? "Belirtilmedi" : t.getYetkiliKisi().trim();
                satirlar.add(new String[]{deger(t.getAd()), yetkili, deger(t.getIletisimBilgisi())});
            }
        }
        if (satirlar.isEmpty() && talep.getTedarikciListesi() != null && !talep.getTedarikciListesi().isBlank()) {
            satirlar.add(new String[]{deger(talep.getTedarikciListesi()), "Belirtilmedi", "-"});
        }
        return satirlar;
    }

    private String tutarPdf(BigDecimal tutar) {
        if (tutar == null) {
            return "-";
        }
        DecimalFormatSymbols s = new DecimalFormatSymbols(new Locale("tr", "TR"));
        s.setGroupingSeparator('.');
        s.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0.00", s);
        return df.format(tutar) + " TL";
    }

    private String deger(Object o) {
        if (o == null) {
            return "-";
        }
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? "-" : s;
    }

    private String etiketliDurum(Durum durum) {
        if (durum == null) {
            return "-";
        }
        return switch (durum) {
            case YENI -> "Yeni";
            case ONAY_BEKLIYOR -> "Onay Bekliyor";
            case ONAYLANDI -> "Onaylandı";
            case REDDEDILDI -> "Reddedildi";
            case SATIN_ALINDI -> "Satın Alındı";
            case TESLIM_EDILDI -> "Teslim Edildi";
        };
    }

    private String etiketliKategori(Kategori kategori) {
        if (kategori == null) {
            return "-";
        }
        return switch (kategori) {
            case SARF_MALZEME -> "Sarf Malzeme";
            case KIRTASIYE -> "Kırtasiye";
            case IT_EKIPMAN -> "IT Ekipman";
            case ATOLYE_IG -> "Atölye / İSG";
            case TEMIZLIK -> "Temizlik";
            case DIGER -> "Diğer";
        };
    }

    private String etiketliFormDurumu(SatinAlmaFormuDurumu durum) {
        if (durum == null) {
            return "Beklemede";
        }
        return switch (durum) {
            case BEKLIYOR -> "Beklemede";
            case TEKLIF_GONDERILDI -> "Teklif Gönderildi";
            case TEKLIF_ALINDI -> "Teklif Alındı";
            case AMIR_ONAYI_BEKLIYOR -> "Amir Onayı Bekleniyor";
            case ONAYLANDI -> "Onaylandı";
            case REDDEDILDI -> "Reddedildi";
            case TESLIM_EDILDI -> "Teslim Edildi";
        };
    }

    private String kisalt(String metin, int max) {
        if (metin == null) {
            return null;
        }
        if (metin.length() <= max) {
            return metin;
        }
        return metin.substring(0, Math.max(0, max - 1)) + "…";
    }

    private Talep bul(Long id) {
        return talepler.findByIdAndSilindiFalse(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));
    }

    private void kararYetkisi(Kullanici kullanici, Talep talep) {
        if (kullanici.getRol() == Rol.ADMIN) {
            return;
        }
        if (kullanici.getRol() == Rol.BIRIM_AMIRI && kullanici.getBirim() != null
                && kullanici.getBirim().equals(talep.getBirim())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
    }

    private void kararDurumuKontrol(Talep talep) {
        if (talep.getDurum() != Durum.YENI && talep.getDurum() != Durum.ONAY_BEKLIYOR) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.durumUygunDegil");
        }
    }

    private CopKutusuTalebi copYaniti(Talep talep) {
        return new CopKutusuTalebi(
                talep.getId(),
                talep.getBaslik(),
                talep.getAciklama(),
                talep.getKategori() == null ? null : talep.getKategori().name(),
                talep.getDurum() == null ? null : talep.getDurum().name(),
                talep.getTalepEdenId(),
                talep.getTalepEdenAd(),
                talep.getBirim(),
                talep.getTutarTahmini(),
                fotoUrl(talep),
                talep.getCreatedAt(),
                talep.getSilinmeTarihi(),
                talep.getSilenId(),
                talep.getSilenAd()
        );
    }

    private String fotoUrl(Talep talep) {
        if (talep.getFotoYolu() == null || talep.getFotoYolu().isBlank()) {
            return null;
        }
        return "/api/talepler/" + talep.getId() + "/foto";
    }

    private AmirOnayOzeti etkinAmirOnay(Talep talep) {
        List<TalepTedarikciFormu> kararVerilenler = tedarikciFormlari.kararVerilenler(talep.getId());
        TalepTedarikciFormu onay = kararVerilenler.stream()
                .filter(form -> form.getAmirDurumu() == AmirFormDurumu.ONAYLANDI)
                .findFirst()
                .orElse(null);
        if (onay == null) {
            onay = kararVerilenler.stream()
                    .filter(form -> form.getAmirDurumu() == AmirFormDurumu.REDDEDILDI)
                    .findFirst()
                    .orElse(null);
        }
        if (onay == null) {
            return new AmirOnayOzeti(talep.getSatinAlmaFormuDurumu(), talep.getAmirOnayTarihi(),
                    talep.getAmirOnayNotu(), null);
        }
        SatinAlmaFormuDurumu durum = onay.getAmirDurumu() == AmirFormDurumu.REDDEDILDI
                ? SatinAlmaFormuDurumu.REDDEDILDI : SatinAlmaFormuDurumu.ONAYLANDI;
        return new AmirOnayOzeti(durum, onay.getAmirKararTarihi(), onay.getAmirNotu(), onay.getAmirKararVerenAd());
    }

    private List<TalepYaniti> yanitlar(List<Talep> taleplerListe, boolean mukerrerUyarisi) {
        Map<Long, AmirOnayOzeti> onaylar = new HashMap<>();
        Map<Long, AmirOnayOzeti> redler = new HashMap<>();
        List<Long> idler = taleplerListe.stream().map(Talep::getId).filter(Objects::nonNull).toList();
        if (!idler.isEmpty()) {
            for (TalepTedarikciFormuRepository.KararFormuOzeti ozet : tedarikciFormlari.kararOzetleri(idler)) {
                SatinAlmaFormuDurumu durum = ozet.getAmirDurumu() == AmirFormDurumu.REDDEDILDI
                        ? SatinAlmaFormuDurumu.REDDEDILDI : SatinAlmaFormuDurumu.ONAYLANDI;
                AmirOnayOzeti aday = new AmirOnayOzeti(durum, ozet.getAmirKararTarihi(),
                        ozet.getAmirNotu(), ozet.getAmirKararVerenAd());
                if (durum == SatinAlmaFormuDurumu.ONAYLANDI) {
                    onaylar.putIfAbsent(ozet.getTalepId(), aday);
                } else {
                    redler.putIfAbsent(ozet.getTalepId(), aday);
                }
            }
        }
        Map<Long, AmirOnayOzeti> etkinOnaylar = new HashMap<>(redler);
        etkinOnaylar.putAll(onaylar);
        return taleplerListe.stream()
                .map(t -> yanit(t, mukerrerUyarisi, etkinOnaylar.get(t.getId())))
                .toList();
    }

    private TalepYaniti yanit(Talep talep, boolean mukerrerUyarisi) {
        return yanit(talep, mukerrerUyarisi, etkinAmirOnay(talep));
    }

    private TalepYaniti yanit(Talep talep, boolean mukerrerUyarisi, AmirOnayOzeti verilenOnay) {
        AmirOnayOzeti amirOnay = verilenOnay != null ? verilenOnay : new AmirOnayOzeti(
                talep.getSatinAlmaFormuDurumu(), talep.getAmirOnayTarihi(), talep.getAmirOnayNotu(), null);
        return new TalepYaniti(
                talep.getId(),
                talep.getBaslik(),
                talep.getAciklama(),
                talep.getKategori() == null ? null : talep.getKategori().name(),
                etiketliKategori(talep.getKategori()),
                talep.getDurum() == null ? null : talep.getDurum().name(),
                etiketliDurum(talep.getDurum()),
                talep.getTalepEdenId(),
                talep.getTalepEdenAd(),
                talep.getBirim(),
                talep.getTutarTahmini(),
                fotoUrl(talep),
                talep.getFotoAdi(),
                talep.getCreatedAt(),
                talep.getUpdatedAt(),
                talep.getKararVerenId(),
                talep.getKararVerenAd(),
                talep.getKararTarihi(),
                talep.getKararNotu(),
                talep.getRedGerekcesi(),
                talep.isSatinAlindiMi(),
                talep.isTeslimEdildiMi(),
                talep.getSatinAlmaTarihi(),
                talep.getTeslimTarihi(),
                talep.getSatinAlanId(),
                talep.getSatinAlanAd(),
                talep.getTeslimEdenId(),
                talep.getTeslimEdenAd(),
                talep.getOnay2Id(),
                talep.getOnay2Tarihi(),
                talep.getOnay2Ad(),
                talep.getOnay2Notu(),
                talep.getMiktar(),
                talep.getAciliyet() == null ? null : talep.getAciliyet().name(),
                talep.getTedarikciButce(),
                talep.getYorumEksikBilgi(),
                mukerrerUyarisi,
                null,
                talep.getSatinAlmaFormuDurumu() == null ? null : talep.getSatinAlmaFormuDurumu().name(),
                talep.getTedarikciListesi(),
                talep.getTeklifFiyati(),
                talep.getTeklifTeslimSuresi(),
                talep.getTeklifNotu(),
                talep.getSatinAlmaFormuDokumu(),
                talep.getAmirOnayTarihi(),
                talep.getAmirOnayNotu(),
                tedarikciFormlari == null ? 0 : (int) tedarikciFormlari.countByTalepIdAndAmirDurumu(talep.getId(), AmirFormDurumu.BEKLIYOR),
                amirOnay.durumu() == null ? null : amirOnay.durumu().name(),
                amirOnay.tarihi(),
                amirOnay.notu(),
                amirOnay.verenAd()
        );
    }

    private record AmirOnayOzeti(SatinAlmaFormuDurumu durumu, LocalDateTime tarihi, String notu, String verenAd) {
    }

    public record FotoCevabi(Resource kaynak, String icerikTuru) {
    }
}
