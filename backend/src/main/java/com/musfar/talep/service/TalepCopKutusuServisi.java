package com.musfar.talep.service;

import com.musfar.talep.audit.TalepDosyaSilmeOlayi;
import com.musfar.talep.audit.TalepOlayTuru;
import com.musfar.talep.audit.TalepOlayi;
import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.domain.TalepFkfSofBelgesi;
import com.musfar.talep.domain.TalepTedarikci;
import com.musfar.talep.domain.TalepTedarikciFormu;
import com.musfar.talep.dto.CopKutusuTalebi;
import com.musfar.talep.dto.TalepTopluCopeTasimaSonucu;
import com.musfar.talep.dto.TalepTopluGeriYuklemeSonucu;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.repo.TalepFkfSofBelgesiRepository;
import com.musfar.talep.repo.TalepRepository;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import com.musfar.talep.repo.TalepTedarikciRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class TalepCopKutusuServisi {

    private final TalepRepository talepler;
    private final KimlikService kimlikServisi;
    private final ApplicationEventPublisher olayYayinlayici;
    private final TalepTedarikciRepository talepTedarikciler;
    private final TalepTedarikciFormuRepository tedarikciFormlari;
    private final TalepFkfSofBelgesiRepository fkfSofBelgeleri;
    private final TalepYetkiYardimcisi yardimci;
    private final TalepMapper mapper;

    public TalepCopKutusuServisi(TalepRepository talepler,
                                 KimlikService kimlikServisi,
                                 ApplicationEventPublisher olayYayinlayici,
                                 TalepTedarikciRepository talepTedarikciler,
                                 TalepTedarikciFormuRepository tedarikciFormlari,
                                 TalepFkfSofBelgesiRepository fkfSofBelgeleri,
                                 TalepYetkiYardimcisi yardimci,
                                 TalepMapper mapper) {
        this.talepler = talepler;
        this.kimlikServisi = kimlikServisi;
        this.olayYayinlayici = olayYayinlayici;
        this.talepTedarikciler = talepTedarikciler;
        this.tedarikciFormlari = tedarikciFormlari;
        this.fkfSofBelgeleri = fkfSofBelgeleri;
        this.yardimci = yardimci;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<CopKutusuTalebi> copKutusu(Long kullaniciId, String arama) {
        Kullanici k = kimlikServisi.bul(kullaniciId);
        String aramaDegeri = (arama == null || arama.isBlank()) ? null : arama.trim();
        List<Talep> liste = (k.getRol() == Rol.ADMIN)
                ? talepler.copKutusuAra(aramaDegeri)
                : talepler.copKutusuAraGorunur(k.getId(), aramaDegeri);
        return liste.stream()
                .map(mapper::copYaniti)
                .toList();
    }

    @Transactional
    public void sil(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = yardimci.bul(id);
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
                baslik = yardimci.bul(id).getBaslik();
                sil(id, kullaniciId);
                tasinan++;
            } catch (ApiException hata) {
                atlananlar.add(new TalepTopluCopeTasimaSonucu.Atlanan(
                        id, baslik, yardimci.mesaj(hata.getHataKodu(), hata.getArgumanlar())));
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
        return mapper.yanit(kaydedilen, false);
    }

    @Transactional
    public TalepTopluGeriYuklemeSonucu topluGeriYukle(List<Long> talepIdleri, Long kullaniciId) {
        List<Long> idler = talepIdleri == null
                ? List.of()
                : talepIdleri.stream().filter(Objects::nonNull).distinct().toList();
        List<TalepTopluGeriYuklemeSonucu.Atlanan> atlananlar = new ArrayList<>();
        int geriYuklenen = 0;
        for (Long id : idler) {
            String baslik = talepler.findById(id).map(Talep::getBaslik).orElse(null);
            try {
                geriYukle(id, kullaniciId);
                geriYuklenen++;
            } catch (ApiException hata) {
                atlananlar.add(new TalepTopluGeriYuklemeSonucu.Atlanan(
                        id, baslik, yardimci.mesaj(hata.getHataKodu(), hata.getArgumanlar())));
            }
        }
        return new TalepTopluGeriYuklemeSonucu(geriYuklenen, atlananlar);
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
        fkfSofBelgeleri.findByTalepId(talep.getId()).ifPresent(belge -> {
            if (belge.getGonderilenDosyaYolu() != null && !belge.getGonderilenDosyaYolu().isBlank()) {
                olayYayinlayici.publishEvent(new TalepDosyaSilmeOlayi(belge.getGonderilenDosyaYolu()));
            }
            if (belge.getOnayliDosyaYolu() != null && !belge.getOnayliDosyaYolu().isBlank()) {
                olayYayinlayici.publishEvent(new TalepDosyaSilmeOlayi(belge.getOnayliDosyaYolu()));
            }
            fkfSofBelgeleri.delete(belge);
            fkfSofBelgeleri.flush();
        });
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
}
