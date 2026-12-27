package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kategori;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.repo.TalepFkfSofBelgesiRepository;
import com.musfar.talep.repo.TalepRepository;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TalepServiceSilmeTest {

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

    @BeforeEach
    void varsayilanMocklariKur() {
        TalepYetkiYardimcisi yardimci = new TalepYetkiYardimcisi(talepler, mesajlar);
        TalepMapper mapper = new TalepMapper(tedarikciler, talepTedarikciler, tedarikciFormlari, yardimci);
        servis = new TalepCopKutusuServisi(
                talepler, kimlikServisi, olayYayinlayici, talepTedarikciler, tedarikciFormlari, fkfSofBelgeleri, yardimci, mapper);
        lenient().when(tedarikciFormlari.talebeGoreListele(any())).thenReturn(List.of());
        lenient().when(fkfSofBelgeleri.findByTalepId(any())).thenReturn(Optional.empty());
        lenient().when(tedarikciFormlari.kararVerilenler(any())).thenReturn(List.of());
        lenient().when(tedarikciFormlari.kararOzetleri(any())).thenReturn(List.of());
        lenient().when(tedarikciFormlari.bekleyenFormSayilari(any(), any())).thenReturn(List.of());
        lenient().when(talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(any())).thenReturn(List.of());
        lenient().when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));
    }

    @Test
    void sahibiYeniTalebiSiler() {
        Kullanici sahip = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        Talep talep = talep(10L, Durum.YENI, 1L);
        when(kimlikServisi.bul(1L)).thenReturn(sahip);
        when(talepler.findByIdAndSilindiFalse(10L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        servis.sil(10L, 1L);

        assertThat(talep.isSilindi()).isTrue();
        assertThat(talep.getSilinmeTarihi()).isNotNull();
        assertThat(talep.getSilenId()).isEqualTo(1L);
        assertThat(talep.getSilenAd()).isEqualTo("Elif Yılmaz");
    }

    @Test
    void sahibiYeniOlmayanTalebiSilemez() {
        Kullanici sahip = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        Talep talep = talep(10L, Durum.ONAY_BEKLIYOR, 1L);
        when(kimlikServisi.bul(1L)).thenReturn(sahip);
        when(talepler.findByIdAndSilindiFalse(10L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.sil(10L, 1L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.silmeDurum");
        assertThat(talep.isSilindi()).isFalse();
    }

    @Test
    void baskaCalisanBaskaTalebiSilemez() {
        Kullanici calisan = kullanici(2L, "Burak Şen", Rol.CALISAN, "Servis Koordinasyon");
        Talep talep = talep(10L, Durum.YENI, 1L);
        when(kimlikServisi.bul(2L)).thenReturn(calisan);
        when(talepler.findByIdAndSilindiFalse(10L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.sil(10L, 2L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(hata.getHataKodu()).isEqualTo("talep.silmeYetkisiz");
    }

    @Test
    void satinAlmaOnayBekleyenTalebiSilemez() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep talep = talep(10L, Durum.ONAY_BEKLIYOR, 1L);
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(10L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.sil(10L, 6L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.silmeDurum");
    }

    @Test
    void amirSahibiDegilseSilemez() {
        Kullanici amir = kullanici(5L, "Murat Demir", Rol.BIRIM_AMIRI, "İdari İşler");
        Talep talep = talep(10L, Durum.YENI, 1L);
        when(kimlikServisi.bul(5L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(10L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.sil(10L, 5L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminHerDurumdakiTalebiSiler() {
        Kullanici admin = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep talep = talep(10L, Durum.ONAYLANDI, 1L);
        when(kimlikServisi.bul(8L)).thenReturn(admin);
        when(talepler.findByIdAndSilindiFalse(10L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        assertDoesNotThrow(() -> servis.sil(10L, 8L));

        assertThat(talep.isSilindi()).isTrue();
        assertThat(talep.getSilenId()).isEqualTo(8L);
    }

    @Test
    void olmayanVeyaSilinmisTalep404Doner() {
        Kullanici sahip = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        when(kimlikServisi.bul(1L)).thenReturn(sahip);
        when(talepler.findByIdAndSilindiFalse(99L)).thenReturn(Optional.empty());

        ApiException hata = assertThrows(ApiException.class, () -> servis.sil(99L, 1L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void ikinciSilme404Doner() {
        Kullanici sahip = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        Talep talep = talep(10L, Durum.YENI, 1L);
        when(kimlikServisi.bul(1L)).thenReturn(sahip);
        when(talepler.findByIdAndSilindiFalse(10L))
                .thenReturn(Optional.of(talep))
                .thenReturn(Optional.empty());
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        servis.sil(10L, 1L);
        ApiException hata = assertThrows(ApiException.class, () -> servis.sil(10L, 1L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void gecersizKullanici401Doner() {
        when(kimlikServisi.bul(999L))
                .thenThrow(new ApiException(HttpStatus.UNAUTHORIZED, "auth.kullaniciYok"));

        ApiException hata = assertThrows(ApiException.class, () -> servis.sil(10L, 999L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.UNAUTHORIZED);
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
        talep.setBaslik("Silme test talebi");
        talep.setAciklama("Silme testi için oluşturulmuş açıklama.");
        talep.setKategori(Kategori.KIRTASIYE);
        talep.setDurum(durum);
        talep.setTalepEdenId(talepEdenId);
        talep.setTalepEdenAd("Elif Yılmaz");
        talep.setBirim("İdari İşler");
        return talep;
    }
}
