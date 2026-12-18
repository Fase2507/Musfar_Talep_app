package com.musfar.talep.service;

import com.musfar.talep.domain.AmirFormDurumu;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kategori;
import com.musfar.talep.domain.SatinAlmaFormuDurumu;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.domain.TalepTedarikci;
import com.musfar.talep.domain.TalepTedarikciFormu;
import com.musfar.talep.domain.Tedarikci;
import com.musfar.talep.dto.CopKutusuTalebi;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class TalepMapper {

    private final TedarikciRepository tedarikciler;
    private final TalepTedarikciRepository talepTedarikciler;
    private final TalepTedarikciFormuRepository tedarikciFormlari;
    private final TalepYetkiYardimcisi yardimci;

    public TalepMapper(TedarikciRepository tedarikciler,
                       TalepTedarikciRepository talepTedarikciler,
                       TalepTedarikciFormuRepository tedarikciFormlari,
                       TalepYetkiYardimcisi yardimci) {
        this.tedarikciler = tedarikciler;
        this.talepTedarikciler = talepTedarikciler;
        this.tedarikciFormlari = tedarikciFormlari;
        this.yardimci = yardimci;
    }

    public List<TalepYaniti> yanitlar(List<Talep> taleplerListe, boolean mukerrerUyarisi) {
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
        Map<Long, String> tedarikciListesiHaritasi = tedarikciListeleri(idler);
        Map<Long, Integer> bekleyenFormHaritasi = bekleyenFormSayilari(idler);
        return taleplerListe.stream()
                .map(t -> yanit(t, mukerrerUyarisi, etkinOnaylar.get(t.getId()),
                        tedarikciListesiHaritasi.getOrDefault(t.getId(), ""),
                        bekleyenFormHaritasi.getOrDefault(t.getId(), 0)))
                .toList();
    }

    public TalepYaniti yanit(Talep talep, boolean mukerrerUyarisi) {
        return yanit(talep, mukerrerUyarisi, etkinAmirOnay(talep), tedarikciListesi(talep.getId()),
                bekleyenFormSayisi(talep.getId()));
    }

    public CopKutusuTalebi copYaniti(Talep talep) {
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

    public String fotoUrl(Talep talep) {
        if (talep.getFotoYolu() == null || talep.getFotoYolu().isBlank()) {
            return null;
        }
        long surum = talep.getUpdatedAt() != null
                ? talep.getUpdatedAt().toEpochSecond(ZoneOffset.UTC)
                : 0L;
        String yolHash = Integer.toUnsignedString(talep.getFotoYolu().hashCode(), 36);
        return "/api/talepler/" + talep.getId() + "/foto?v=" + surum + "-" + yolHash;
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

    private Map<Long, Integer> bekleyenFormSayilari(List<Long> talepIdler) {
        if (talepIdler.isEmpty()) {
            return Map.of();
        }
        Map<Long, Integer> sonuc = new HashMap<>();
        for (TalepTedarikciFormuRepository.BekleyenFormSayisi ozet
                : tedarikciFormlari.bekleyenFormSayilari(talepIdler, AmirFormDurumu.BEKLIYOR)) {
            sonuc.put(ozet.getTalepId(), ozet.getSayi().intValue());
        }
        return sonuc;
    }

    private int bekleyenFormSayisi(Long talepId) {
        return bekleyenFormSayilari(List.of(talepId)).getOrDefault(talepId, 0);
    }

    private Map<Long, String> tedarikciListeleri(List<Long> talepIdler) {
        if (talepIdler.isEmpty()) {
            return Map.of();
        }
        List<TalepTedarikci> iliskiler = talepTedarikciler.findByTalepIdInOrderByTeklifIstemeTarihiDesc(talepIdler);
        if (iliskiler.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> adlar = tedarikciler.findAllById(
                        iliskiler.stream().map(TalepTedarikci::getTedarikciId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(Tedarikci::getId, Tedarikci::getAd));
        Map<Long, List<String>> talepBazli = new HashMap<>();
        for (TalepTedarikci iliski : iliskiler) {
            String ad = adlar.get(iliski.getTedarikciId());
            if (ad != null) {
                talepBazli.computeIfAbsent(iliski.getTalepId(), k -> new ArrayList<>()).add(ad);
            }
        }
        Map<Long, String> sonuc = new HashMap<>();
        talepBazli.forEach((talepId, liste) -> sonuc.put(talepId, String.join(", ", liste)));
        return sonuc;
    }

    private String tedarikciListesi(Long talepId) {
        return tedarikciListeleri(List.of(talepId)).getOrDefault(talepId, "");
    }

    private TalepYaniti yanit(Talep talep, boolean mukerrerUyarisi, AmirOnayOzeti verilenOnay,
                             String tedarikciListesi, int bekleyenFormSayisi) {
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
                mukerrerUyarisi,
                null,
                talep.getSatinAlmaFormuDurumu() == null ? null : talep.getSatinAlmaFormuDurumu().name(),
                tedarikciListesi,
                talep.getTeklifFiyati(),
                talep.getTeklifTeslimSuresi(),
                talep.getTeklifNotu(),
                talep.getAmirOnayTarihi(),
                talep.getAmirOnayNotu(),
                bekleyenFormSayisi,
                amirOnay.durumu() == null ? null : amirOnay.durumu().name(),
                amirOnay.tarihi(),
                amirOnay.notu(),
                amirOnay.verenAd()
        );
    }

    private String etiketliDurum(Durum durum) {
        if (durum == null) {
            return "-";
        }
        return yardimci.mesaj("durum." + durum.name());
    }

    private String etiketliKategori(Kategori kategori) {
        if (kategori == null) {
            return "-";
        }
        return yardimci.mesaj("kategori." + kategori.name());
    }

    private record AmirOnayOzeti(SatinAlmaFormuDurumu durumu, LocalDateTime tarihi, String notu, String verenAd) {
    }
}
