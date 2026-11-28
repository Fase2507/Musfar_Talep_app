package com.musfar.talep.service;

import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.domain.Tedarikci;
import com.musfar.talep.dto.TedarikciIstegi;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TedarikciServiceOnbellekTest.Konfigurasyon.class)
class TedarikciServiceOnbellekTest {

    @Autowired
    private TedarikciService servis;

    @Autowired
    private TedarikciRepository tedarikciler;

    @Autowired
    private CacheManager onbellekYoneticisi;

    @BeforeEach
    void temizle() {
        reset(tedarikciler);
        Cache onbellek = onbellekYoneticisi.getCache("tedarikciler");
        if (onbellek != null) {
            onbellek.clear();
        }
    }

    @Test
    void ayniParametrelerleListeleVeritabaninaBirKezGider() {
        when(tedarikciler.findAll()).thenReturn(List.of(tedarikci(1L, "ABC Kırtasiye")));

        servis.listele(null, null, null, Rol.ADMIN);
        servis.listele(null, null, null, Rol.ADMIN);

        verify(tedarikciler, times(1)).findAll();
    }

    @Test
    void farkliParametrelerOnbellekteAyriGirdiOlusturur() {
        when(tedarikciler.findAll()).thenReturn(List.of(tedarikci(1L, "ABC Kırtasiye")));

        servis.listele(null, null, null, Rol.ADMIN);
        servis.listele("Kırtasiye", null, null, Rol.ADMIN);
        servis.listele(null, null, null, Rol.ADMIN);

        verify(tedarikciler, times(2)).findAll();
    }

    @Test
    void tedarikciOlusturmaOnbellegiTemizler() {
        when(tedarikciler.findAll()).thenReturn(List.of(tedarikci(1L, "ABC Kırtasiye")));
        servis.listele(null, null, null, Rol.ADMIN);
        when(tedarikciler.findByAdIgnoreCase("Yeni Tedarikçi")).thenReturn(Optional.empty());
        when(tedarikciler.saveAndFlush(any(Tedarikci.class))).thenAnswer(cagri -> cagri.getArgument(0));

        servis.olustur(new TedarikciIstegi("Yeni Tedarikçi", "Kırtasiye", "Ayşe", "555-0100", null, null));
        servis.listele(null, null, null, Rol.ADMIN);

        verify(tedarikciler, times(2)).findAll();
    }

    @Test
    void tedarikciGuncellemeOnbellegiTemizler() {
        Tedarikci mevcut = tedarikci(1L, "ABC Kırtasiye");
        when(tedarikciler.findAll()).thenReturn(List.of(mevcut));
        servis.listele(null, null, null, Rol.ADMIN);
        when(tedarikciler.findById(1L)).thenReturn(Optional.of(mevcut));
        when(tedarikciler.findByAdIgnoreCaseAndIdNot("ABC Kırtasiye", 1L)).thenReturn(Optional.empty());
        when(tedarikciler.saveAndFlush(any(Tedarikci.class))).thenAnswer(cagri -> cagri.getArgument(0));

        servis.guncelle(1L, new TedarikciIstegi("ABC Kırtasiye", "Kırtasiye", "Ayşe", "555-0100", null, null), kullanici());
        servis.listele(null, null, null, Rol.ADMIN);

        verify(tedarikciler, times(2)).findAll();
    }

    @Test
    void tedarikciPasiflestirmeOnbellegiTemizler() {
        Tedarikci mevcut = tedarikci(1L, "ABC Kırtasiye");
        when(tedarikciler.findAll()).thenReturn(List.of(mevcut));
        servis.listele(null, null, null, Rol.ADMIN);
        when(tedarikciler.findById(1L)).thenReturn(Optional.of(mevcut));
        when(tedarikciler.saveAndFlush(any(Tedarikci.class))).thenAnswer(cagri -> cagri.getArgument(0));

        servis.pasiflestir(1L, kullanici());
        servis.listele(null, null, null, Rol.ADMIN);

        verify(tedarikciler, times(2)).findAll();
    }

    private Kullanici kullanici() {
        Kullanici aktor = new Kullanici();
        aktor.setId(9L);
        aktor.setAdSoyad("Denetim Kullanıcısı");
        return aktor;
    }

    private Tedarikci tedarikci(Long id, String ad) {
        Tedarikci tedarikci = new Tedarikci();
        tedarikci.setId(id);
        tedarikci.setAd(ad);
        tedarikci.setSektor("Kırtasiye");
        tedarikci.setYetkiliKisi("Ayşe");
        tedarikci.setIletisimBilgisi("555-0100");
        tedarikci.setAktif(true);
        tedarikci.setOlusturulmaTarihi(LocalDateTime.now());
        return tedarikci;
    }

    @Configuration
    @EnableCaching
    static class Konfigurasyon {

        @Bean
        TedarikciRepository tedarikciRepository() {
            return mock(TedarikciRepository.class);
        }

        @Bean
        TalepTedarikciRepository talepTedarikciRepository() {
            return mock(TalepTedarikciRepository.class);
        }

        @Bean
        TedarikciService tedarikciService(TedarikciRepository tedarikciRepository,
                                          TalepTedarikciRepository talepTedarikciRepository) {
            return new TedarikciService(tedarikciRepository, talepTedarikciRepository);
        }

        @Bean
        CacheManager cacheManager() {
            CaffeineCacheManager yonetici = new CaffeineCacheManager("tedarikciler");
            yonetici.setCacheSpecification("maximumSize=1000,expireAfterWrite=10m");
            return yonetici;
        }
    }
}
