package com.musfar.talep.web;

import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TalepControllerOlusturTest {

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

    private MockMultipartFile foto() {
        return new MockMultipartFile("foto", "foto.jpg", "image/jpeg", new byte[]{1});
    }

    @Test
    void miktarSifirdanKucukse400Doner() throws Exception {
        mockMvc.perform(multipart("/api/talepler")
                        .file(foto())
                        .param("baslik", "Kalem talebi")
                        .param("aciklama", "Kalem ihtiyacı var.")
                        .param("kategori", "KIRTASIYE")
                        .param("miktar", "0")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hataKodu").value("talep.miktarGecersiz"));

        verifyNoInteractions(talepServisi);
    }

    @Test
    void miktarNegatifse400Doner() throws Exception {
        mockMvc.perform(multipart("/api/talepler")
                        .file(foto())
                        .param("baslik", "Kalem talebi")
                        .param("aciklama", "Kalem ihtiyacı var.")
                        .param("kategori", "KIRTASIYE")
                        .param("miktar", "-3")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hataKodu").value("talep.miktarGecersiz"));

        verifyNoInteractions(talepServisi);
    }

    @Test
    void aciliyetGecersizse400Doner() throws Exception {
        mockMvc.perform(multipart("/api/talepler")
                        .file(foto())
                        .param("baslik", "Kalem talebi")
                        .param("aciklama", "Kalem ihtiyacı var.")
                        .param("kategori", "KIRTASIYE")
                        .param("aciliyet", "KRITIK")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hataKodu").value("talep.aciliyetGecersiz"));

        verifyNoInteractions(talepServisi);
    }

    @Test
    void gecerliIstekte201VeYeniAlanlarDoner() throws Exception {
        when(talepServisi.olustur(any(), any(), any(), any(), any(),
                any(), any(), any()))
                .thenReturn(yeniTalepYaniti(1L, 2, "ORTA", false, null));

        mockMvc.perform(multipart("/api/talepler")
                        .file(foto())
                        .param("baslik", "Kalem")
                        .param("aciklama", "Kalem ihtiyacı.")
                        .param("kategori", "KIRTASIYE")
                        .param("miktar", "2")
                        .param("aciliyet", "ORTA")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.miktar").value(2))
                .andExpect(jsonPath("$.aciliyet").value("ORTA"))
                .andExpect(jsonPath("$.mukerrerTalep").value(false));

        verify(talepServisi).olustur(any(), any(), any(), any(), any(),
                any(), any(), any());
    }

    @Test
    void mukerrerIstekteMukerrerTalepTrueDoner() throws Exception {
        when(talepServisi.olustur(any(), any(), any(), any(), any(),
                any(), any(), any()))
                .thenReturn(yeniTalepYaniti(2L, 1, "ORTA", true, "talep.mukerrerUyarisi"));

        mockMvc.perform(multipart("/api/talepler")
                        .file(foto())
                        .param("baslik", "Kalem")
                        .param("aciklama", "Kalem ihtiyacı.")
                        .param("kategori", "KIRTASIYE")
                        .param("miktar", "1")
                        .param("aciliyet", "ORTA")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mukerrerTalep").value(true))
                .andExpect(jsonPath("$.hataKodu").value("talep.mukerrerUyarisi"));
    }

    private TalepYaniti yeniTalepYaniti(Long id, Integer miktar, String aciliyet,
                                        Boolean mukerrerTalep, String hataKodu) {
        return new TalepYaniti(
                id, "Kalem", "Kalem ihtiyacı.", "KIRTASIYE", "Kırtasiye",
                "YENI", "Yeni", 1L, "Elif Yılmaz", "İdari İşler", new BigDecimal("10.00"),
                null, null, LocalDateTime.now(), LocalDateTime.now(),
                null, null, null, null, null,
                false, false, null, null, null, null, null, null, null, null, null, null,
                miktar, aciliyet, mukerrerTalep, hataKodu,
                null, null, null, null, null, null, null,
                null, null, null, null, null
        );
    }
}
