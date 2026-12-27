package com.musfar.talep.service;

import com.musfar.talep.audit.TalepDosyaSilmeOlayi;
import com.musfar.talep.audit.TalepOlayi;
import com.musfar.talep.audit.TalepOlayTuru;
import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kategori;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.dto.CopKutusuTalebi;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.repo.TalepFkfSofBelgesiRepository;
import com.musfar.talep.repo.TalepRepository;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TalepServiceCopKutusuTest {

    @Mock
    private TalepRepository talepler;

    @Mock
    private KimlikService kimlikServisi;

    @Mock
    private DosyaDeposu dosyaDeposu;

    @Mock
    private ApplicationEventPublisher olayYayinlayici;

    @Mock
    private MessageSource mesajlar;

    @Mock
    private TedarikciRepository tedarikciler;

    @Mock
    private TalepTedarikciRepository talepTedarikciler;

    @Mock
    private TalepTedarikciFormuRepository tedarikciFormlari;

    @Mock
    private TalepFkfSofBelgesiRepository fkfSofBelgeleri;

    @Mock
    private MailGonderici mailGonderici;

    @Mock
    private AyarlarService ayarlarServisi;

    private TalepCopKutusuServisi servis;
    private TalepService talepServisi;

    @BeforeEach
    void varsayilanMocklariKur() {
        TalepYetkiYardimcisi yardimci = new TalepYetkiYardimcisi(talepler, mesajlar);
        TalepMapper mapper = new TalepMapper(tedarikciler, talepTedarikciler, tedarikciFormlari, yardimci);
        servis = new TalepCopKutusuServisi(
                talepler, kimlikServisi, olayYayinlayici, talepTedarikciler, tedarikciFormlari, fkfSofBelgeleri, yardimci, mapper);
        talepServisi = new TalepService(talepler, kimlikServisi, dosyaDeposu, olayYayinlayici, yardimci, mapper);
        lenient().when(tedarikciFormlari.talebeGoreListele(any())).thenReturn(List.of());
        lenient().when(fkfSofBelgeleri.findByTalepId(any())).thenReturn(Optional.empty());
        lenient().when(tedarikciFormlari.kararVerilenler(any())).thenReturn(List.of());
        lenient().when(tedarikciFormlari.kararOzetleri(any())).thenReturn(List.of());
        lenient().when(tedarikciFormlari.bekleyenFormSayilari(any(), any())).thenReturn(List.of());
        lenient().when(talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(any())).thenReturn(List.of());
        lenient().when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));
    }

    @Test
    void adminTumSilinenleriVeritabaniSorgusuIleGorur() {
        Kullanici admin = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        when(kimlikServisi.bul(8L)).thenReturn(admin);
        when(talepler.copKutusuAra(null))
                .thenReturn(List.of(silinmisTalep(11L, "Kalem talebi", 1L), silinmisTalep(12L, "Defter talebi", 2L)));

        List<CopKutusuTalebi> sonuc = servis.copKutusu(8L, null);

        assertThat(sonuc).hasSize(2);
        verify(talepler).copKutusuAra(null);
        verify(talepler, never()).copKutusuAraGorunur(any(), any());
    }

    @Test
    void calisanYalnizKendiSilinenleriniVeritabaniSorgusuIleGorur() {
        Kullanici calisan = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        when(kimlikServisi.bul(1L)).thenReturn(calisan);
        when(talepler.copKutusuAraGorunur(1L, null))
                .thenReturn(List.of(silinmisTalep(11L, "Kalem talebi", 1L)));

        List<CopKutusuTalebi> sonuc = servis.copKutusu(1L, null);

        assertThat(sonuc).hasSize(1);
        assertThat(sonuc.get(0).talepEdenId()).isEqualTo(1L);
        verify(talepler).copKutusuAraGorunur(1L, null);
        verify(talepler, never()).copKutusuAra(any());
    }

    @Test
    void aramaMetniKirpilarakVeritabaninaIletilir() {
        Kullanici admin = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep eslesen = silinmisTalep(11L, "Kırtasiye kalem", 1L);
        eslesen.setAciklama("Mavi KALEM ihtiyacı");
        Talep aciklamada = silinmisTalep(12L, "Fotokopi kağıdı", 1L);
        aciklamada.setAciklama("Kalem de gerekiyor");
        when(kimlikServisi.bul(8L)).thenReturn(admin);
        when(talepler.copKutusuAra("kalem")).thenReturn(List.of(eslesen, aciklamada));

        List<CopKutusuTalebi> sonuc = servis.copKutusu(8L, "  kalem ");

        assertThat(sonuc).extracting(CopKutusuTalebi::id).containsExactly(11L, 12L);
        verify(talepler).copKutusuAra("kalem");
    }

    @Test
    void adminSilinenTalebiGeriYukler() {
        Kullanici admin = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep talep = silinmisTalep(11L, "Kalem talebi", 1L);
        when(kimlikServisi.bul(8L)).thenReturn(admin);
        when(talepler.findByIdAndSilindiTrue(11L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        TalepYaniti yanit = servis.geriYukle(11L, 8L);

        assertThat(yanit.id()).isEqualTo(11L);
        assertThat(talep.isSilindi()).isFalse();
        assertThat(talep.getSilinmeTarihi()).isNull();
        assertThat(talep.getSilenId()).isNull();
        assertThat(talep.getSilenAd()).isNull();
        ArgumentCaptor<Object> olaylar = ArgumentCaptor.forClass(Object.class);
        verify(olayYayinlayici).publishEvent(olaylar.capture());
        assertThat(olaylar.getValue()).isInstanceOfSatisfying(TalepOlayi.class, olay -> {
            assertThat(olay.tur()).isEqualTo(TalepOlayTuru.TALEP_GERI_YUKLENDI);
            assertThat(olay.talepId()).isEqualTo(11L);
        });
    }

    @Test
    void silenKullaniciKendiSildigiTalebiGeriYukler() {
        Kullanici calisan = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        Talep talep = silinmisTalep(11L, "Kalem talebi", 1L);
        talep.setSilenId(1L);
        talep.setSilenAd("Elif Yılmaz");
        when(kimlikServisi.bul(1L)).thenReturn(calisan);
        when(talepler.findByIdAndSilindiTrue(11L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        assertDoesNotThrow(() -> servis.geriYukle(11L, 1L));

        assertThat(talep.isSilindi()).isFalse();
    }

    @Test
    void sahibiAmaSilmeyenKullaniciGeriYukler() {
        Kullanici sahip = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        Talep talep = silinmisTalep(11L, "Kalem talebi", 1L);
        talep.setSilenId(8L);
        talep.setSilenAd("Selin Koç");
        when(kimlikServisi.bul(1L)).thenReturn(sahip);
        when(talepler.findByIdAndSilindiTrue(11L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        assertDoesNotThrow(() -> servis.geriYukle(11L, 1L));

        assertThat(talep.isSilindi()).isFalse();
    }

    @Test
    void ilgisizKullaniciGeriYukleyemez() {
        Kullanici diger = kullanici(2L, "Ahmet Kaya", Rol.CALISAN, "İdari İşler");
        Talep talep = silinmisTalep(11L, "Kalem talebi", 1L);
        talep.setSilenId(8L);
        talep.setSilenAd("Selin Koç");
        when(kimlikServisi.bul(2L)).thenReturn(diger);
        when(talepler.findByIdAndSilindiTrue(11L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.geriYukle(11L, 2L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(hata.getHataKodu()).isEqualTo("talep.geriYuklemeYetkisiz");
        assertThat(talep.isSilindi()).isTrue();
    }

    @Test
    void silinmemisTalepGeriYuklenemez() {
        Kullanici admin = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        when(kimlikServisi.bul(8L)).thenReturn(admin);
        when(talepler.findByIdAndSilindiTrue(99L)).thenReturn(Optional.empty());

        ApiException hata = assertThrows(ApiException.class, () -> servis.geriYukle(99L, 8L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(hata.getHataKodu()).isEqualTo("talep.bulunamadi");
    }

    @Test
    void adminKaliciSilerVeLogOlaylariniYayinlar() {
        Kullanici admin = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep talep = silinmisTalep(11L, "Fotoğraflı talep", 1L);
        talep.setFotoYolu("0123456789abcdef0123456789abcdef.jpg");
        when(kimlikServisi.bul(8L)).thenReturn(admin);
        when(talepler.findByIdAndSilindiTrue(11L)).thenReturn(Optional.of(talep));

        servis.kaliciSil(11L, 8L);

        verify(talepler).delete(talep);
        verify(talepler).flush();
        ArgumentCaptor<Object> olaylar = ArgumentCaptor.forClass(Object.class);
        verify(olayYayinlayici, times(2)).publishEvent(olaylar.capture());
        assertThat(olaylar.getAllValues()).anySatisfy(olay -> {
            assertThat(olay).isInstanceOf(TalepOlayi.class);
            TalepOlayi talepOlayi = (TalepOlayi) olay;
            assertThat(talepOlayi.tur()).isEqualTo(TalepOlayTuru.TALEP_KALICI_SILINDI);
            assertThat(talepOlayi.talepId()).isEqualTo(11L);
            assertThat(talepOlayi.baslik()).isEqualTo("Fotoğraflı talep");
        });
        assertThat(olaylar.getAllValues()).anySatisfy(olay -> {
            assertThat(olay).isInstanceOf(TalepDosyaSilmeOlayi.class);
            assertThat(((TalepDosyaSilmeOlayi) olay).dosyaAdi())
                    .isEqualTo("0123456789abcdef0123456789abcdef.jpg");
        });
    }

    @Test
    void adminOlmayanKullaniciKaliciSilemez() {
        Kullanici calisan = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        Talep talep = silinmisTalep(11L, "Kalem talebi", 1L);
        when(kimlikServisi.bul(1L)).thenReturn(calisan);
        when(talepler.findByIdAndSilindiTrue(11L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.kaliciSil(11L, 1L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(hata.getHataKodu()).isEqualTo("talep.kaliciSilmeYetkisiz");
        verify(talepler, never()).delete(any(Talep.class));
    }

    @Test
    void silinmemisTalepKaliciSilinemez() {
        Kullanici admin = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        when(kimlikServisi.bul(8L)).thenReturn(admin);
        when(talepler.findByIdAndSilindiTrue(99L)).thenReturn(Optional.empty());

        ApiException hata = assertThrows(ApiException.class, () -> servis.kaliciSil(99L, 8L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(hata.getHataKodu()).isEqualTo("talep.bulunamadi");
    }

    @Test
    void gecersizKullaniciCopKutusunda401Doner() {
        when(kimlikServisi.bul(999L))
                .thenThrow(new ApiException(HttpStatus.UNAUTHORIZED, "auth.kullaniciYok"));

        ApiException hata = assertThrows(ApiException.class, () -> servis.copKutusu(999L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void normalListeSilinmisleriDislayanSorguyuKullanir() {
        when(kimlikServisi.bul(8L)).thenReturn(kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim"));
        when(talepler.ara(null, null, null, null, null))
                .thenReturn(List.of(talep(1L, Durum.YENI, 1L)));

        List<TalepYaniti> sonuc = talepServisi.listele(8L, null, null, null, null, null);

        assertThat(sonuc).hasSize(1);
        verify(talepler).ara(null, null, null, null, null);
    }

    private Kullanici kullanici(Long id, String adSoyad, Rol rol, String birim) {
        Kullanici kullanici = new Kullanici();
        kullanici.setId(id);
        kullanici.setAdSoyad(adSoyad);
        kullanici.setRol(rol);
        kullanici.setBirim(birim);
        return kullanici;
    }

    private Talep talep(Long id, Durum durum, Long talepEdenId) {
        Talep talep = new Talep();
        talep.setId(id);
        talep.setBaslik("Kalem talebi");
        talep.setAciklama("Kalem ihtiyacı için açıklama.");
        talep.setKategori(Kategori.KIRTASIYE);
        talep.setDurum(durum);
        talep.setTalepEdenId(talepEdenId);
        talep.setTalepEdenAd("Elif Yılmaz");
        talep.setBirim("İdari İşler");
        return talep;
    }

    private Talep silinmisTalep(Long id, String baslik, Long talepEdenId) {
        Talep talep = talep(id, Durum.ONAY_BEKLIYOR, talepEdenId);
        talep.setBaslik(baslik);
        talep.setSilindi(true);
        talep.setSilinmeTarihi(LocalDateTime.now());
        talep.setSilenId(8L);
        talep.setSilenAd("Selin Koç");
        return talep;
    }
}
