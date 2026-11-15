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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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

    @InjectMocks
    private TalepService servis;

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
    void ustEsikTalebiIkinciOnayYoksakReddedilir() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep talep = talep(11L, Durum.ONAYLANDI, "İdari İşler", new BigDecimal("9500.00"));
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(11L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.satinAl(11L, 6L));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.ikinciOnayGerekli");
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
    void onayladanFarkliKisiIkinciOnayVerir() {
        Kullanici amir = kullanici(5L, "Murat Demir", Rol.BIRIM_AMIRI, "İdari İşler");
        Kullanici diger = kullanici(8L, "Selin Koç", Rol.ADMIN, "Yönetim");
        Talep talep = talep(18L, Durum.ONAYLANDI, "İdari İşler", new BigDecimal("9500.00"));
        talep.setKararVerenId(5L);
        when(kimlikServisi.bul(8L)).thenReturn(diger);
        when(talepler.findByIdAndSilindiFalse(18L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        TalepYaniti yanit = servis.onayla(18L, 8L, null);

        assertThat(yanit.durum()).isEqualTo(Durum.ONAYLANDI.name());
        assertThat(talep.getOnay2Id()).isEqualTo(8L);
        assertThat(talep.getOnay2Tarihi()).isNotNull();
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
        Talep yeni = talep(23L, Durum.YENI, "İdari İşler", new BigDecimal("400.00"));
        when(talepler.findBySilindiFalse(any()))
                .thenReturn(java.util.List.of(bekleyen, satinAlinan, teslimEdilen, yeni));

        var liste = servis.kuyrukListele(null, null, null);

        assertThat(liste).hasSize(3);
    }

    @Test
    void ozetToplamlariHesaplanir() {
        Kullanici satinAlma = kullanici(6L, "Zeynep Kaya", Rol.SATIN_ALMA, "Satın Alma");
        Talep bekleyen = talep(24L, Durum.ONAYLANDI, "Birim A", new BigDecimal("100.00"));
        bekleyen.setSatinAlindiMi(false);
        Talep satinAlinan = talep(25L, Durum.SATIN_ALINDI, "Birim A", new BigDecimal("200.00"));
        satinAlinan.setSatinAlindiMi(true);
        Talep teslimEdilen = talep(26L, Durum.TESLIM_EDILDI, "Birim B", new BigDecimal("300.00"));
        teslimEdilen.setTeslimEdildiMi(true);
        when(talepler.findBySilindiFalse(any()))
                .thenReturn(java.util.List.of(bekleyen, satinAlinan, teslimEdilen));

        var ozet = servis.satinAlmaOzet();

        assertThat(ozet.toplamTutar()).isEqualByComparingTo(new BigDecimal("600.00"));
        assertThat(ozet.bekleyenSayisi()).isEqualTo(1);
        assertThat(ozet.satinAlinanSayisi()).isEqualTo(1);
        assertThat(ozet.teslimEdilenSayisi()).isEqualTo(1);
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
