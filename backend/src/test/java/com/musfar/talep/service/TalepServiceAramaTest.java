package com.musfar.talep.service;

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TalepServiceAramaTest {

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
    private MailGonderici mailGonderici;

    private TalepService servis;

    @BeforeEach
    void kur() {
        TalepYetkiYardimcisi yardimci = new TalepYetkiYardimcisi(talepler, mesajlar);
        TalepMapper mapper = new TalepMapper(tedarikciler, talepTedarikciler, tedarikciFormlari, yardimci);
        servis = new TalepService(talepler, kimlikServisi, dosyaDeposu, olayYayinlayici, yardimci, mapper);
    }

    @ParameterizedTest
    @ValueSource(strings = {"İdari", "idari", "IŞIK", "ışık"})
    void aramaMetniVeritabaninaHamIletilir(String arama) {
        Talep talep = talep(1L, "İdari işler için IŞIK kontrolü");
        when(kimlikServisi.bul(8L)).thenReturn(kullanici(8L, Rol.ADMIN));
        when(talepler.ara(null, null, arama, null, null)).thenReturn(List.of(talep));

        List<TalepYaniti> sonuc = servis.listele(8L, null, null, arama, null, null);

        assertThat(sonuc).hasSize(1);
        verify(talepler).ara(null, null, arama, null, null);
        verify(talepler, never()).findBySilindiFalse(any());
    }

    @Test
    void kuyrukAramasiVeritabaninaFiltreSorgusuIleGider() {
        Talep talep = talep(2L, "IŞIK armatür değişimi");
        when(talepler.kuyrukAra(any(), any(), any(), any())).thenReturn(List.of(talep));

        List<TalepYaniti> sonuc = servis.kuyrukListele(null, null, "ışık");

        assertThat(sonuc).hasSize(1);
        verify(talepler).kuyrukAra(
                List.of(Durum.ONAYLANDI, Durum.SATIN_ALINDI, Durum.TESLIM_EDILDI),
                Durum.ONAYLANDI,
                null,
                "ışık");
        verify(talepler, never()).findBySilindiFalse(any());
    }

    private Kullanici kullanici(Long id, Rol rol) {
        Kullanici kullanici = new Kullanici();
        kullanici.setId(id);
        kullanici.setRol(rol);
        return kullanici;
    }

    private Talep talep(Long id, String baslik) {
        Talep talep = new Talep();
        talep.setId(id);
        talep.setBaslik(baslik);
        talep.setAciklama("Arama testi açıklaması.");
        talep.setKategori(Kategori.KIRTASIYE);
        talep.setDurum(Durum.ONAYLANDI);
        talep.setTalepEdenId(1L);
        talep.setTalepEdenAd("Elif Yılmaz");
        talep.setBirim("İdari İşler");
        return talep;
    }
}
