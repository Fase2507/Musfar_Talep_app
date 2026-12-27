package com.musfar.talep.web;

import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.dto.CopKutusuTalebi;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.service.OturumFiltresi;
import com.musfar.talep.service.TalepCopKutusuServisi;
import com.musfar.talep.service.TalepPdfServisi;
import com.musfar.talep.service.TalepService;
import com.musfar.talep.service.TedarikciSurecServisi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TalepControllerCopKutusuTest {

    @Mock
    private TalepService talepServisi;

    @Mock
    private TedarikciSurecServisi tedarikciSurecServisi;

    @Mock
    private TalepCopKutusuServisi copKutusuServisi;

    @Mock
    private TalepPdfServisi talepPdfServisi;

    private MockMvc mockMvc;

    private Kullanici kullanici(long id) {
        Kullanici k = new Kullanici();
        k.setId(id);
        k.setRol(Rol.CALISAN);
        k.setAktif(true);
        k.setEmailDogrulandi(true);
        return k;
    }

    @BeforeEach
    void kur() {
        ResourceBundleMessageSource mesajlar = new ResourceBundleMessageSource();
        mesajlar.setBasename("messages");
        mesajlar.setDefaultEncoding("UTF-8");
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new TalepController(talepServisi, tedarikciSurecServisi, copKutusuServisi, talepPdfServisi))
                .setControllerAdvice(new ApiHataYakalayici(mesajlar))
                .build();
    }

    @Test
    void copKutusuBasliksiz401Doner() throws Exception {
        mockMvc.perform(get("/api/talepler/cop-kutusu"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.hataKodu").value("talep.copKutusuGiris"));

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void copKutusuGecersizBaslik401Doner() throws Exception {
        mockMvc.perform(get("/api/talepler/cop-kutusu"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.hataKodu").value("talep.copKutusuGiris"));

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void copKutusuSabitYoluDetayaDusmez() throws Exception {
        when(copKutusuServisi.copKutusu(8L, "kalem")).thenReturn(List.of(new CopKutusuTalebi(
                11L,
                "Kalem talebi",
                "Kalem ihtiyacı",
                "KIRTASIYE",
                "ONAY_BEKLIYOR",
                1L,
                "Elif Yılmaz",
                "İdari İşler",
                new BigDecimal("120.00"),
                null,
                LocalDateTime.now(),
                LocalDateTime.now(),
                8L,
                "Selin Koç"
        )));

        mockMvc.perform(get("/api/talepler/cop-kutusu")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(8L))
                        .param("arama", "kalem"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(11))
                .andExpect(jsonPath("$[0].silenAd").value("Selin Koç"));

        verify(copKutusuServisi).copKutusu(8L, "kalem");
        verify(talepServisi, never()).detay(any(), any());
    }

    @Test
    void geriYuklemeBasliksiz401Doner() throws Exception {
        mockMvc.perform(post("/api/talepler/7/geri-yukle"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.hataKodu").value("talep.geriYuklemeGiris"));

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void geriYuklemeGecerliBaslikla200Doner() throws Exception {
        when(copKutusuServisi.geriYukle(7L, 1L)).thenReturn(new TalepYaniti(
                7L, "Kalem talebi", "Kalem ihtiyacı", "KIRTASIYE", "Kırtasiye",
                "YENI", "Yeni", 1L, "Elif Yılmaz", "İdari İşler", null,
                null, null, LocalDateTime.now(), LocalDateTime.now(),
                null, null, null, null, null,
                false, false, null, null, null, null, null, null, null, null, null, null,
                null, null, false, null,
                null, null, null, null, null, null, null,
                null, null, null, null, null
        ));

        mockMvc.perform(post("/api/talepler/7/geri-yukle").requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));

        verify(copKutusuServisi).geriYukle(7L, 1L);
    }

    @Test
    void kaliciSilmeBasliksiz401Doner() throws Exception {
        mockMvc.perform(delete("/api/talepler/7/kalici"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.hataKodu").value("talep.kaliciSilmeGiris"));

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void kaliciSilmeGecerliBaslikla204Doner() throws Exception {
        mockMvc.perform(delete("/api/talepler/7/kalici").requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(8L)))
                .andExpect(status().isNoContent());

        verify(copKutusuServisi).kaliciSil(7L, 8L);
    }
}
