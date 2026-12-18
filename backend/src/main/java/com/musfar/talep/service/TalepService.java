package com.musfar.talep.service;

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
import com.musfar.talep.dto.RozetYaniti;
import com.musfar.talep.dto.SatinAlmaDashboardYaniti;
import com.musfar.talep.dto.SatinAlmaOzet;
import com.musfar.talep.dto.TalepGuncellemeIstegi;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.repo.TalepRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TalepService {

    private final TalepRepository talepler;
    private final KimlikService kimlikServisi;
    private final DosyaDeposu dosyaDeposu;
    private final ApplicationEventPublisher olayYayinlayici;
    private final TalepYetkiYardimcisi yardimci;
    private final TalepMapper mapper;

    public TalepService(TalepRepository talepler,
                        KimlikService kimlikServisi,
                        DosyaDeposu dosyaDeposu,
                        ApplicationEventPublisher olayYayinlayici,
                        TalepYetkiYardimcisi yardimci,
                        TalepMapper mapper) {
        this.talepler = talepler;
        this.kimlikServisi = kimlikServisi;
        this.dosyaDeposu = dosyaDeposu;
        this.olayYayinlayici = olayYayinlayici;
        this.yardimci = yardimci;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<TalepYaniti> listele(Long kullaniciId, Durum durum, Kategori kategori, String arama,
                                     String birim, Long talepEdenId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        String aramaDegeri = (arama == null || arama.isBlank()) ? null : arama.trim();
        String birimDegeri = (birim == null || birim.isBlank()) ? null : birim.trim();
        Long talepEdenDegeri = talepEdenId;
        if (kullanici.getRol() == Rol.CALISAN) {
            birimDegeri = null;
            talepEdenDegeri = kullanici.getId();
        } else if (kullanici.getRol() == Rol.BIRIM_AMIRI) {
            talepEdenDegeri = null;
            birimDegeri = (kullanici.getBirim() == null || kullanici.getBirim().isBlank())
                    ? null : kullanici.getBirim().trim();
            if (birimDegeri == null) {
                return List.of();
            }
        }
        return mapper.yanitlar(talepler.ara(durum, kategori, aramaDegeri, birimDegeri, talepEdenDegeri), false);
    }

    @Transactional(readOnly = true)
    public RozetYaniti rozetSayisi(Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        if (kullanici.getRol() == Rol.BIRIM_AMIRI) {
            String birim = kullanici.getBirim() == null ? "" : kullanici.getBirim().trim();
            if (birim.isEmpty()) {
                return new RozetYaniti(0L);
            }
            return new RozetYaniti(talepler.birimAmiriRozetSayisi(
                    birim, List.of(Durum.YENI, Durum.ONAY_BEKLIYOR)));
        }
        if (kullanici.getRol() == Rol.SATIN_ALMA) {
            return new RozetYaniti(talepler.kuyrukBekleyenFormSayisi(
                    AmirFormDurumu.BEKLIYOR,
                    List.of(Durum.ONAYLANDI, Durum.SATIN_ALINDI, Durum.TESLIM_EDILDI),
                    Durum.ONAYLANDI,
                    null));
        }
        if (kullanici.getRol() == Rol.ADMIN) {
            return new RozetYaniti(talepler.kuyrukBekleyenFormSayisi(
                    AmirFormDurumu.BEKLIYOR,
                    List.of(Durum.ONAYLANDI, Durum.SATIN_ALINDI, Durum.TESLIM_EDILDI),
                    Durum.ONAYLANDI,
                    SatinAlmaFormuDurumu.BEKLIYOR));
        }
        return new RozetYaniti(0L);
    }

    @Transactional(readOnly = true)
    public TalepYaniti detay(Long id, Long kullaniciId) {
        Talep talep = yardimci.bul(id);
        yardimci.goruntulemeYetkisi(kimlikServisi.bul(kullaniciId), talep);
        return mapper.yanit(talep, false);
    }

    @Transactional
    public TalepYaniti onayla(Long id, Long kararVerenId, String not) {
        Kullanici kullanici = kimlikServisi.bul(kararVerenId);
        Talep talep = yardimci.bul(id);
        yardimci.kararYetkisi(kullanici, talep);
        kararDurumuKontrol(talep);
        String temizNot = yardimci.temizMetin(not, 500);
        talep.setDurum(Durum.ONAYLANDI);
        talep.setKararVerenId(kullanici.getId());
        talep.setKararVerenAd(kullanici.getAdSoyad());
        talep.setKararTarihi(LocalDateTime.now());
        talep.setKararNotu(temizNot);
        talep.setRedGerekcesi(null);
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_ONAYLANDI, kaydedilen, kullanici, null));
        return mapper.yanit(kaydedilen, false);
    }

    @Transactional
    public TalepYaniti reddet(Long id, Long kararVerenId, String gerekce) {
        Kullanici kullanici = kimlikServisi.bul(kararVerenId);
        Talep talep = yardimci.bul(id);
        yardimci.kararYetkisi(kullanici, talep);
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
        return mapper.yanit(kaydedilen, false);
    }

    @Transactional
    public TalepYaniti satinAl(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.satinAlmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
        if (talep.getDurum() != Durum.ONAYLANDI) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.satinAlmaDurum");
        }
        if (talep.isSatinAlindiMi()) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.zatenSatinAlindi");
        }
        talep.setDurum(Durum.SATIN_ALINDI);
        talep.setSatinAlindiMi(true);
        talep.setSatinAlmaTarihi(LocalDateTime.now());
        talep.setSatinAlanId(kullanici.getId());
        talep.setSatinAlanAd(kullanici.getAdSoyad());
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_SATIN_ALINDI, kaydedilen, kullanici, null));
        return mapper.yanit(kaydedilen, false);
    }

    @Transactional
    public TalepYaniti teslimEt(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        yardimci.satinAlmaYetkisi(kullanici);
        Talep talep = yardimci.bul(id);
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
        return mapper.yanit(kaydedilen, false);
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
        return mapper.yanitlar(kuyruk, false);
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
    public SatinAlmaOzet satinAlmaOzet(String durum, String birim) {
        BigDecimal toplam = BigDecimal.ZERO;
        BigDecimal bekleyenTutar = BigDecimal.ZERO;
        BigDecimal satinAlinanTutar = BigDecimal.ZERO;
        BigDecimal teslimEdilenTutar = BigDecimal.ZERO;
        long bekleyen = 0;
        long satinAlinan = 0;
        long teslimEdilen = 0;
        List<Object[]> gruplar = talepler.satinAlmaOzetGruplari(
                List.of(Durum.ONAYLANDI, Durum.SATIN_ALINDI, Durum.TESLIM_EDILDI));
        for (Object[] grup : gruplar) {
            Durum grupDurumu = (Durum) grup[0];
            boolean satinAlindiMi = Boolean.TRUE.equals(grup[1]);
            long adet = ((Number) grup[2]).longValue();
            BigDecimal tutar = (BigDecimal) grup[3];
            boolean kuyrukta = (grupDurumu == Durum.ONAYLANDI && !satinAlindiMi)
                    || grupDurumu == Durum.SATIN_ALINDI
                    || grupDurumu == Durum.TESLIM_EDILDI;
            if (kuyrukta) {
                toplam = toplam.add(tutar == null ? BigDecimal.ZERO : tutar);
            }
            BigDecimal grupTutari = tutar == null ? BigDecimal.ZERO : tutar;
            if (grupDurumu == Durum.ONAYLANDI && !satinAlindiMi) {
                bekleyen += adet;
                bekleyenTutar = bekleyenTutar.add(grupTutari);
            } else if (grupDurumu == Durum.SATIN_ALINDI) {
                satinAlinan += adet;
                satinAlinanTutar = satinAlinanTutar.add(grupTutari);
            } else if (grupDurumu == Durum.TESLIM_EDILDI) {
                teslimEdilen += adet;
                teslimEdilenTutar = teslimEdilenTutar.add(grupTutari);
            }
        }
        String birimDegeri = (birim == null || birim.isBlank()) ? null : birim.trim();
        List<Durum> durumlar = kuyrukDurumlari(durum);
        BigDecimal filtreliTutar = BigDecimal.ZERO;
        long filtreliAdet = 0;
        if (!durumlar.isEmpty()) {
            List<Object[]> filtre = talepler.kuyrukOzet(durumlar, Durum.ONAYLANDI, birimDegeri);
            if (!filtre.isEmpty() && filtre.get(0) != null) {
                Object[] satir = filtre.get(0);
                filtreliAdet = satir[0] == null ? 0 : ((Number) satir[0]).longValue();
                filtreliTutar = satir[1] == null ? BigDecimal.ZERO : (BigDecimal) satir[1];
            }
        }
        return new SatinAlmaOzet(toplam, bekleyenTutar, satinAlinanTutar, teslimEdilenTutar,
                bekleyen, satinAlinan, teslimEdilen, filtreliTutar, filtreliAdet);
    }

    @Transactional(readOnly = true)
    public SatinAlmaDashboardYaniti satinAlmaDashboard(String donem) {
        String etkinDonem = "30g".equalsIgnoreCase(donem) ? "30g"
                : "90g".equalsIgnoreCase(donem) ? "90g" : "tumu";
        LocalDateTime simdi = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime baslangic = switch (etkinDonem) {
            case "30g" -> simdi.minusDays(30);
            case "90g" -> simdi.minusDays(90);
            default -> null;
        };

        BigDecimal toplamHarcama = BigDecimal.ZERO;
        BigDecimal bekleyenTutar = BigDecimal.ZERO;
        long tamamlananAdet = 0;
        long bekleyenAdet = 0;
        long reddedilenAdet = 0;

        for (Object[] satir : talepler.dashboardDurumGruplari(baslangic)) {
            Durum grupDurumu = (Durum) satir[0];
            boolean satinAlindiMi = Boolean.TRUE.equals(satir[1]);
            long adet = satir[2] == null ? 0 : ((Number) satir[2]).longValue();
            BigDecimal tutar = satir[3] == null ? BigDecimal.ZERO : toBigDecimal(satir[3]);

            if (grupDurumu == Durum.SATIN_ALINDI || grupDurumu == Durum.TESLIM_EDILDI) {
                tamamlananAdet += adet;
                toplamHarcama = toplamHarcama.add(tutar);
            } else if (grupDurumu == Durum.REDDEDILDI) {
                reddedilenAdet += adet;
            } else if (grupDurumu == Durum.YENI || grupDurumu == Durum.ONAY_BEKLIYOR
                    || (grupDurumu == Durum.ONAYLANDI && !satinAlindiMi)) {
                bekleyenAdet += adet;
                bekleyenTutar = bekleyenTutar.add(tutar);
            }
        }

        BigDecimal ortalamaTalepTutari = tamamlananAdet > 0
                ? toplamHarcama.divide(BigDecimal.valueOf(tamamlananAdet), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        List<Durum> tamamlananDurumlar = List.of(Durum.SATIN_ALINDI, Durum.TESLIM_EDILDI);

        List<SatinAlmaDashboardYaniti.BirimMaliyetSatiri> hamBirimler = new ArrayList<>();
        for (Object[] satir : talepler.dashboardBirimMaliyetleri(tamamlananDurumlar, baslangic)) {
            String birim = satir[0] == null ? "-" : satir[0].toString();
            long adet = satir[1] == null ? 0 : ((Number) satir[1]).longValue();
            BigDecimal tutar = satir[2] == null ? BigDecimal.ZERO : toBigDecimal(satir[2]);
            double yuzde = toplamHarcama.compareTo(BigDecimal.ZERO) > 0
                    ? tutar.multiply(BigDecimal.valueOf(100))
                            .divide(toplamHarcama, 1, RoundingMode.HALF_UP)
                            .doubleValue()
                    : 0.0;
            hamBirimler.add(new SatinAlmaDashboardYaniti.BirimMaliyetSatiri(birim, tutar, adet, yuzde));
        }
        hamBirimler.sort(Comparator
                .comparing(SatinAlmaDashboardYaniti.BirimMaliyetSatiri::toplamTutar, Comparator.reverseOrder())
                .thenComparing(SatinAlmaDashboardYaniti.BirimMaliyetSatiri::talepAdedi, Comparator.reverseOrder()));

        List<SatinAlmaDashboardYaniti.KategoriDagilimSatiri> kategoriler = new ArrayList<>();
        for (Object[] satir : talepler.dashboardKategoriDagilimi(tamamlananDurumlar, baslangic)) {
            String kategori = satir[0] == null ? "-" : satir[0].toString();
            long adet = satir[1] == null ? 0 : ((Number) satir[1]).longValue();
            BigDecimal tutar = satir[2] == null ? BigDecimal.ZERO : toBigDecimal(satir[2]);
            kategoriler.add(new SatinAlmaDashboardYaniti.KategoriDagilimSatiri(kategori, tutar, adet));
        }
        kategoriler.sort(Comparator
                .comparing(SatinAlmaDashboardYaniti.KategoriDagilimSatiri::toplamTutar, Comparator.reverseOrder())
                .thenComparing(SatinAlmaDashboardYaniti.KategoriDagilimSatiri::talepAdedi, Comparator.reverseOrder()));

        YearMonth simdikiAy = YearMonth.from(simdi);
        YearMonth baslangicAyi = simdikiAy.minusMonths(5);
        LocalDateTime altiAyOnce = baslangicAyi.atDay(1).atStartOfDay();
        Map<YearMonth, Object[]> aylikHarita = new HashMap<>();
        for (Object[] satir : talepler.dashboardAylikTrend(tamamlananDurumlar, altiAyOnce)) {
            int yil = ((Number) satir[0]).intValue();
            int ay = ((Number) satir[1]).intValue();
            aylikHarita.put(YearMonth.of(yil, ay), satir);
        }

        List<SatinAlmaDashboardYaniti.AylikTrendSatiri> aylikTrend = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            YearMonth ym = baslangicAyi.plusMonths(i);
            Object[] satir = aylikHarita.get(ym);
            long adet = satir == null || satir[2] == null ? 0 : ((Number) satir[2]).longValue();
            BigDecimal tutar = satir == null || satir[3] == null ? BigDecimal.ZERO : toBigDecimal(satir[3]);
            aylikTrend.add(new SatinAlmaDashboardYaniti.AylikTrendSatiri(ym.toString(), tutar, adet));
        }

        return new SatinAlmaDashboardYaniti(
                etkinDonem,
                toplamHarcama,
                bekleyenTutar,
                tamamlananAdet,
                bekleyenAdet,
                reddedilenAdet,
                ortalamaTalepTutari,
                hamBirimler,
                kategoriler,
                aylikTrend
        );
    }

    @Transactional
    public TalepYaniti olustur(Long kullaniciId,
                               String baslik,
                               String aciklama,
                               String kategori,
                               BigDecimal tutarTahmini,
                               Integer miktar,
                               Aciliyet aciliyet,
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
        talep.setMukerrerUyarisiGonderildiMi(mukerrer);
        if (kayitli != null) {
            talep.setFotoYolu(kayitli.yeniAd());
            talep.setFotoAdi(kayitli.orijinalAd());
        }
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_OLUSTURULDU, kaydedilen, kullanici, null));
        return mapper.yanit(kaydedilen, mukerrer);
    }

    @Transactional
    public TalepYaniti guncelle(Long id, Long kullaniciId, TalepGuncellemeIstegi istek) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = yardimci.bul(id);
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
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_GUNCELLENDI, kaydedilen, kullanici, null));
        return mapper.yanit(kaydedilen, false);
    }

    @Transactional(readOnly = true)
    public FotoCevabi foto(Long id, Long kullaniciId) {
        Talep talep = yardimci.bul(id);
        yardimci.goruntulemeYetkisi(kimlikServisi.bul(kullaniciId), talep);
        if (talep.getFotoYolu() == null || talep.getFotoYolu().isBlank()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "talep.fotoYok");
        }
        Resource kaynak = dosyaDeposu.yukle(talep.getFotoYolu());
        String tur = dosyaDeposu.icerikTuru(talep.getFotoYolu());
        return new FotoCevabi(kaynak, tur);
    }

    private static BigDecimal toBigDecimal(Object deger) {
        if (deger instanceof BigDecimal bd) {
            return bd;
        }
        if (deger instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        return BigDecimal.ZERO;
    }

    private void kararDurumuKontrol(Talep talep) {
        if (talep.getDurum() != Durum.YENI && talep.getDurum() != Durum.ONAY_BEKLIYOR) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.durumUygunDegil");
        }
    }

    public record FotoCevabi(Resource kaynak, String icerikTuru) {
    }
}
