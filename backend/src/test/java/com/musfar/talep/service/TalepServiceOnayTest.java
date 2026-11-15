package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kategori;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.repo.TalepRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TalepServiceOnayTest {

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
    void ayniBirimAmiriTalebiOnaylar() {
        Kullanici amir = kullanici(5L, "Murat Demir", Rol.BIRIM_AMIRI, "İdari İşler");
        Talep talep = talep(1L, Durum.YENI, "İdari İşler");
        when(kimlikServisi.bul(5L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        TalepYaniti yanit = servis.onayla(1L, 5L, "Uygun");

        assertThat(yanit.durum()).isEqualTo(Durum.ONAYLANDI.name());
        assertThat(yanit.kararVerenId()).isEqualTo(5L);
        assertThat(yanit.kararVerenAd()).isEqualTo("Murat Demir");
        assertThat(yanit.kararTarihi()).isNotNull();
        assertThat(yanit.kararNotu()).isEqualTo("Uygun");
        assertThat(yanit.redGerekcesi()).isNull();
    }

    @Test
    void calisanTalebiOnaylayamaz() {
        Kullanici calisan = kullanici(1L, "Elif Yılmaz", Rol.CALISAN, "İdari İşler");
        Talep talep = talep(1L, Durum.YENI, "İdari İşler");
        when(kimlikServisi.bul(1L)).thenReturn(calisan);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.onayla(1L, 1L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void farkliBirimAmiriTalebiOnaylayamaz() {
        Kullanici amir = kullanici(7L, "Hakan Arslan", Rol.BIRIM_AMIRI, "Servis Koordinasyon");
        Talep talep = talep(1L, Durum.YENI, "İdari İşler");
        when(kimlikServisi.bul(7L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.onayla(1L, 7L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void kararVerilmisTalepTekrarOnaylanamaz() {
        Kullanici amir = kullanici(5L, "Murat Demir", Rol.BIRIM_AMIRI, "İdari İşler");
        Talep talep = talep(1L, Durum.ONAYLANDI, "İdari İşler");
        when(kimlikServisi.bul(5L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.onayla(1L, 5L, null));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(hata.getHataKodu()).isEqualTo("talep.durumUygunDegil");
    }

    @Test
    void kisaGerekceyleReddedilemez() {
        Kullanici amir = kullanici(5L, "Murat Demir", Rol.BIRIM_AMIRI, "İdari İşler");
        Talep talep = talep(1L, Durum.YENI, "İdari İşler");
        when(kimlikServisi.bul(5L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class, () -> servis.reddet(1L, 5L, "yok"));

        assertThat(hata.getDurum()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void gecerliGerekceyleTalepReddedilir() {
        Kullanici amir = kullanici(5L, "Murat Demir", Rol.BIRIM_AMIRI, "İdari İşler");
        Talep talep = talep(1L, Durum.ONAY_BEKLIYOR, "İdari İşler");
        when(kimlikServisi.bul(5L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));

        TalepYaniti yanit = servis.reddet(1L, 5L, "Bütçe aşıldı");

        assertThat(yanit.durum()).isEqualTo(Durum.REDDEDILDI.name());
        assertThat(yanit.redGerekcesi()).isEqualTo("Bütçe aşıldı");
        assertThat(yanit.kararNotu()).isNull();
        assertThat(yanit.kararVerenId()).isEqualTo(5L);
    }

    private Kullanici kullanici(Long id, String adSoyad, Rol rol, String birim) {
        Kullanici kullanici = new Kullanici();
        kullanici.setId(id);
        kullanici.setAdSoyad(adSoyad);
        kullanici.setRol(rol);
        kullanici.setBirim(birim);
        return kullanici;
    }

    private Talep talep(Long id, Durum durum, String birim) {
        Talep talep = new Talep();
        talep.setId(id);
        talep.setBaslik("Test talebi");
        talep.setAciklama("Test açıklaması");
        talep.setKategori(Kategori.KIRTASIYE);
        talep.setDurum(durum);
        talep.setTalepEdenId(1L);
        talep.setTalepEdenAd("Elif Yılmaz");
        talep.setBirim(birim);
        return talep;
    }
}
