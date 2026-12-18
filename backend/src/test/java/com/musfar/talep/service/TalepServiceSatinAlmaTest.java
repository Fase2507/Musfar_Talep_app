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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TalepServiceSatinAlmaTest {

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

    private TalepService servis;

    @BeforeEach
    void kur() {
        TalepYetkiYardimcisi yardimci = new TalepYetkiYardimcisi(talepler, mesajlar);
        TalepMapper mapper = new TalepMapper(tedarikciler, talepTedarikciler, tedarikciFormlari, yardimci);
        servis = new TalepService(talepler, kimlikServisi, dosyaDeposu, olayYayinlayici, yardimci, mapper);
        lenient().when(ayarlarServisi.satinAlmaEsigi()).thenReturn(new BigDecimal("5000"));
        lenient().when(tedarikciFormlari.talebeGoreListele(any())).thenReturn(List.of());
        lenient().when(tedarikciFormlari.kararVerilenler(any())).thenReturn(List.of());
        lenient().when(tedarikciFormlari.kararOzetleri(any())).thenReturn(List.of());
        lenient().when(tedarikciFormlari.bekleyenFormSayilari(any(), any())).thenReturn(List.of());
        lenient().when(talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(any())).thenReturn(List.of());
        lenient().when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));
    }

    @Test
    void altEsikTalebiSatinalinir() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep talep = talep(10L, Durum.ONAYLANDI, "İdari İşler", new BigDecimal("480.00"));
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(10L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        ArgumentCaptor<TalepOlayi> olayCaptor = ArgumentCaptor.forClass(TalepOlayi.class);
        TalepYaniti yanit = servis.satinAl(10L, 6L);

        assertThat(yanit.durum()).isEqualTo(Durum.SATIN_ALINDI.name());
        assertThat(yanit.satinAlindiMi()).isTrue();
        assertThat(yanit.satinAlanId()).isEqualTo(6L);
        assertThat(yanit.satinAlanAd()).isEqualTo("Zeynep Kaya");
        assertThat(yanit.satinAlmaTarihi()).isNotNull();
        verify(olayYayinlayici).publishEvent(olayCaptor.capture());
        assertThat(olayCaptor.getValue().tur()).isEqualTo(TalepOlayTuru.TALEP_SATIN_ALINDI);
    }

    @Test
    void ustEsikTalebiIkinciOnayOlmadanSatinalinir() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep talep = talep(11L, Durum.ONAYLANDI, "İdari İşler", new BigDecimal("9500.00"));
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(11L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        TalepYaniti yanit = servis.satinAl(11L, 6L);

        assertThat(yanit.durum()).isEqualTo(Durum.SATIN_ALINDI.name());
        assertThat(yanit.satinAlindiMi()).isTrue();
    }

    @Test
    void ustEsikTalebiIkinciOnayVarSatinalinir() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep talep = talep(12L, Durum.ONAYLANDI, "İdari İşler", new BigDecimal("9500.00"));
        talep.setOnay2Id(5L);
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(12L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        TalepYaniti yanit = servis.satinAl(12L, 6L);

        assertThat(yanit.durum()).isEqualTo(Durum.SATIN_ALINDI.name());
    }

    @Test
    void onaylanmamisTalepSatinalinamaz() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep talep = talep(13L, Durum.YENI, "İdari İşler", new BigDecimal("100.00"));
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(13L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.satinAl(13L, 6L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.satinAlmaDurum");
    }

    @Test
    void calisanSatinalamaz() {
        Kullanici calisan = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        when(kimlikServisi.bul(1L)).thenReturn(calisan);

        ApiException hata = assertThrows(ApiException.class, () -> servis.satinAl(14L, 1L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void birimAmiriSatinalamaz() {
        Kullanici amir = kullanici(5L, "Murat Demir", Rol.BIRIM_AMIRI, "İdari İşler");
        when(kimlikServisi.bul(5L)).thenReturn(amir);

        ApiException hata = assertThrows(ApiException.class, () -> servis.satinAl(15L, 5L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void satinalinanTalepTeslimEdilir() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep talep = talep(16L, Durum.SATIN_ALINDI, "İdari İşler", new BigDecimal("480.00"));
        talep.setSatinAlindiMi(true);
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(16L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        TalepYaniti yanit = servis.teslimEt(16L, 6L);

        assertThat(yanit.durum()).isEqualTo(Durum.TESLIM_EDILDI.name());
        assertThat(yanit.teslimEdildiMi()).isTrue();
        assertThat(yanit.teslimEdenId()).isEqualTo(6L);
        assertThat(yanit.teslimEdenAd()).isEqualTo("Zeynep Kaya");
        assertThat(yanit.teslimTarihi()).isNotNull();
    }

    @Test
    void teslimEdilmemisTalepTeslimEdilemez() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep talep = talep(17L, Durum.ONAYLANDI, "İdari İşler", new BigDecimal("480.00"));
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(17L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.teslimEt(17L, 6L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.teslimDurum");
    }

    @Test
    void onaylanmisTalebeFarkliKisiTekrarOnayVeremez() {
        Kullanici diger = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep talep = talep(18L, Durum.ONAYLANDI, "İdari İşler", new BigDecimal("9500.00"));
        talep.setKararVerenId(5L);
        when(kimlikServisi.bul(8L)).thenReturn(diger);
        when(talepler.findByIdAndSilindiFalse(18L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.onayla(18L, 8L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.durumUygunDegil");
    }

    @Test
    void ayniKisiIkinciOnayVeremez() {
        Kullanici amir = kullanici(5L, "Murat Demir", Rol.BIRIM_AMIRI, "İdari İşler");
        Talep talep = talep(19L, Durum.ONAYLANDI, "İdari İşler", new BigDecimal("9500.00"));
        talep.setKararVerenId(5L);
        when(kimlikServisi.bul(5L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(19L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.onayla(19L, 5L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.durumUygunDegil");
    }

    @Test
    void kuyrukListesiSadeceSatinAlmaDurumlariniDondurur() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep bekleyen = talep(20L, Durum.ONAYLANDI, "İdari İşler", new BigDecimal("100.00"));
        bekleyen.setSatinAlindiMi(false);
        Talep satinAlinan = talep(21L, Durum.SATIN_ALINDI, "Servis", new BigDecimal("200.00"));
        satinAlinan.setSatinAlindiMi(true);
        Talep teslimEdilen = talep(22L, Durum.TESLIM_EDILDI, "İdari İşler", new BigDecimal("300.00"));
        teslimEdilen.setTeslimEdildiMi(true);
        when(talepler.kuyrukAra(any(), any(), any(), any()))
                .thenReturn(java.util.List.of(bekleyen, satinAlinan, teslimEdilen));

        var liste = servis.kuyrukListele(null, null, null);

        assertThat(liste).hasSize(3);
    }

    @Test
    void kuyrukListesiBekleyenFiltresindeOnaylanmisDurumuKullanir() {
        when(talepler.kuyrukAra(any(), any(), any(), any())).thenReturn(java.util.List.of());

        servis.kuyrukListele("BEKLIYOR", null, null);

        verify(talepler).kuyrukAra(
                java.util.List.of(Durum.ONAYLANDI),
                Durum.ONAYLANDI,
                null,
                null);
    }

    @Test
    void ozetToplamlariVeritabaniAggregateSorgusundanHesaplanir() {
        when(talepler.satinAlmaOzetGruplari(any()))
                .thenReturn(List.of(
                        new Object[]{Durum.ONAYLANDI, false, 1L, new BigDecimal("100.00")},
                        new Object[]{Durum.SATIN_ALINDI, true, 1L, new BigDecimal("200.00")},
                        new Object[]{Durum.TESLIM_EDILDI, true, 1L, new BigDecimal("300.00")}));

        var ozet = servis.satinAlmaOzet(null, null);

        assertThat(ozet.toplamTutar()).isEqualByComparingTo(new BigDecimal("600.00"));
        assertThat(ozet.bekleyenSayisi()).isEqualTo(1);
        assertThat(ozet.satinAlinanSayisi()).isEqualTo(1);
        assertThat(ozet.teslimEdilenSayisi()).isEqualTo(1);
        verify(talepler).satinAlmaOzetGruplari(
                List.of(Durum.ONAYLANDI, Durum.SATIN_ALINDI, Durum.TESLIM_EDILDI));
        verify(talepler, never()).findBySilindiFalse(any());
    }

    private Kullanici kullanici(Long id, String adSoyad, Rol rol, String birim) {
        Kullanici kullanici = new Kullanici();
        kullanici.setId(id);
        kullanici.setAdSoyad(adSoyad);
        kullanici.setRol(rol);
        kullanici.setBirim(birim);
        return kullanici;
    }

    private Talep talep(Long id, Durum durum, String birim, BigDecimal tutar) {
        Talep talep = new Talep();
        talep.setId(id);
        talep.setBaslik("Test talebi");
        talep.setAciklama("Test açıklaması");
        talep.setKategori(Kategori.KIRTASIYE);
        talep.setDurum(durum);
        talep.setTalepEdenId(1L);
        talep.setTalepEdenAd("Elif Yılmaz");
        talep.setBirim(birim);
        talep.setTutarTahmini(tutar);
        return talep;
    }

}
