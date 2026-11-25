package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.audit.TalepOlayi;
import com.musfar.talep.audit.TalepOlayTuru;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kategori;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.repo.TalepRepository;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TalepServiceIkinciOnayTest {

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
    private AyarlarService ayarlarServisi;

    @Mock
    private TedarikciRepository tedarikciler;

    @Mock
    private TalepTedarikciRepository talepTedarikciler;

    @Mock
    private TalepTedarikciFormuRepository tedarikciFormlari;

    @Mock
    private MailGonderici mailGonderici;

    @Mock
    private TedarikciFormuPdfServisi formPdfServisi;

    @InjectMocks
    private TalepService servis;

    @BeforeEach
    void kur() {
        lenient().when(ayarlarServisi.satinAlmaEsigi()).thenReturn(new BigDecimal("5000"));
        lenient().when(tedarikciFormlari.talebeGoreListele(any())).thenReturn(List.of());
        lenient().when(tedarikciFormlari.kararVerilenler(any())).thenReturn(List.of());
        lenient().when(tedarikciFormlari.kararOzetleri(any())).thenReturn(List.of());
        lenient().when(tedarikciFormlari.countByTalepIdAndAmirDurumu(any(), any())).thenReturn(0L);
        lenient().when(talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(any())).thenReturn(List.of());
        lenient().when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));
    }

    @Test
    void yoneticiIkinciOnayVerirVeKaydiBilgilerleTutuyor() {
        Kullanici yonetici = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep talep = talep(20L, Durum.ONAYLANDI, new BigDecimal("6000.00"));
        when(kimlikServisi.bul(8L)).thenReturn(yonetici);
        when(talepler.findByIdAndSilindiFalse(20L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        TalepYaniti yanit = servis.ikinciOnayVer(20L, 8L, "Bütçe onayı");

        assertThat(talep.getOnay2Id()).isEqualTo(8L);
        assertThat(talep.getOnay2Ad()).isEqualTo("Selin Koç");
        assertThat(talep.getOnay2Notu()).isEqualTo("Bütçe onayı");
        assertThat(talep.getOnay2Tarihi()).isNotNull();
        assertThat(yanit.onay2Id()).isEqualTo(8L);
        assertThat(yanit.onay2Ad()).isEqualTo("Selin Koç");
        assertThat(yanit.onay2Notu()).isEqualTo("Bütçe onayı");

        ArgumentCaptor<TalepOlayi> olayCaptor = ArgumentCaptor.forClass(TalepOlayi.class);
        verify(olayYayinlayici).publishEvent(olayCaptor.capture());
        assertThat(olayCaptor.getValue().tur()).isEqualTo(TalepOlayTuru.TALEP_IKINCI_ONAYLANDI);
        assertThat(olayCaptor.getValue().ayrinti()).contains("Bütçe onayı");
        assertThat(olayCaptor.getValue().ayrinti()).contains("Selin Koç");
    }

    @Test
    void calisanIkinciOnayVeremez() {
        Kullanici calisan = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        when(kimlikServisi.bul(1L)).thenReturn(calisan);

        ApiException hata = assertThrows(ApiException.class,
                () -> servis.ikinciOnayVer(20L, 1L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void birimAmiriIkinciOnayVeremez() {
        Kullanici amir = kullanici(5L, "Murat Demir", Rol.BIRIM_AMIRI, "İdari İşler");
        when(kimlikServisi.bul(5L)).thenReturn(amir);

        ApiException hata = assertThrows(ApiException.class,
                () -> servis.ikinciOnayVer(20L, 5L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void satinAlmaIkinciOnayVeremez() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);

        ApiException hata = assertThrows(ApiException.class,
                () -> servis.ikinciOnayVer(20L, 6L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void onaylanmamisTalebeIkinciOnayVerilemez() {
        Kullanici yonetici = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep talep = talep(21L, Durum.ONAY_BEKLIYOR, new BigDecimal("6000.00"));
        when(kimlikServisi.bul(8L)).thenReturn(yonetici);
        when(talepler.findByIdAndSilindiFalse(21L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.ikinciOnayVer(21L, 8L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.ikinciOnayDurum");
    }

    @Test
    void besBinAltindakiTalebeIkinciOnayVerilemez() {
        Kullanici yonetici = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep talep = talep(22L, Durum.ONAYLANDI, new BigDecimal("3000.00"));
        when(kimlikServisi.bul(8L)).thenReturn(yonetici);
        when(talepler.findByIdAndSilindiFalse(22L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.ikinciOnayVer(22L, 8L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.ikinciOnayGerekliDegil");
    }

    @Test
    void zatenIkinciOnayVerilmisTalebeTekrarOnayVerilemez() {
        Kullanici yonetici = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep talep = talep(23L, Durum.ONAYLANDI, new BigDecimal("6000.00"));
        talep.setOnay2Id(5L);
        when(kimlikServisi.bul(8L)).thenReturn(yonetici);
        when(talepler.findByIdAndSilindiFalse(23L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.ikinciOnayVer(23L, 8L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.ikinciOnayZatenVar");
    }

    @Test
    void uzunNotKabulEdilmez() {
        Kullanici yonetici = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep talep = talep(24L, Durum.ONAYLANDI, new BigDecimal("6000.00"));
        when(kimlikServisi.bul(8L)).thenReturn(yonetici);
        when(talepler.findByIdAndSilindiFalse(24L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class,
                () -> servis.ikinciOnayVer(24L, 8L, "n".repeat(501)));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(hata.getHataKodu()).isEqualTo("talep.notUzun");
    }

    @Test
    void ikinciOnaydanSonraUstEsikTalepSatinalinir() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep talep = talep(25L, Durum.ONAYLANDI, new BigDecimal("6000.00"));
        talep.setOnay2Id(8L);
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(25L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        TalepYaniti yanit = servis.satinAl(25L, 6L);

        assertThat(yanit.durum()).isEqualTo(Durum.SATIN_ALINDI.name());
        assertThat(yanit.satinAlindiMi()).isTrue();
    }

    private Kullanici kullanici(Long id, String adSoyad, Rol rol, String birim) {
        Kullanici kullanici = new Kullanici();
        kullanici.setId(id);
        kullanici.setAdSoyad(adSoyad);
        kullanici.setRol(rol);
        kullanici.setBirim(birim);
        return kullanici;
    }

    private Talep talep(Long id, Durum durum, BigDecimal tutar) {
        Talep talep = new Talep();
        talep.setId(id);
        talep.setBaslik("Test talebi");
        talep.setAciklama("Test açıklaması");
        talep.setKategori(Kategori.KIRTASIYE);
        talep.setDurum(durum);
        talep.setTalepEdenId(1L);
        talep.setTalepEdenAd("Elif Yılmaz");
        talep.setBirim("İdari İşler");
        talep.setTutarTahmini(tutar);
        return talep;
    }
}
