package com.musfar.talep.web;

import com.musfar.talep.dto.AmirFormKararIstegi;
import com.musfar.talep.dto.TalepTedarikciFormuDto;
import com.musfar.talep.dto.TedarikciFormGonderimDto;
import com.musfar.talep.dto.TedarikciFormYazismaDto;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TalepControllerFormYazismaTest {

    @Mock
    private TalepService talepServisi;

    @Mock
    private TedarikciSurecServisi tedarikciSurecServisi;

    @Mock
    private TalepCopKutusuServisi copKutusuServisi;

    @Mock
    private TalepPdfServisi talepPdfServisi;

    private MockMvc mockMvc;

    private Kullanici kullanici(Long id, Rol rol) {
        Kullanici k = new Kullanici();
        k.setId(id);
        k.setRol(rol);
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
    void satinalmaFormuGonderUcuServisiCagirir() throws Exception {
        when(tedarikciSurecServisi.satinalmaFormuGonder(eq(1L), eq(6L), eq(10L), eq("Ofis malzemesi"), eq("deneme-1"), any()))
                .thenReturn(new TedarikciFormGonderimDto(10L, "fthsvr2026", "fthsvr2026@gmail.com",
                        true, LocalDateTime.now(), null, false));

        mockMvc.perform(multipart("/api/talepler/1/satinalma-formu-gonder")
                        .param("tedarikciId", "10")
                        .param("disTanim", "Ofis malzemesi")
                        .param("denemeKimligi", "deneme-1")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(6L, Rol.SATIN_ALMA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ePosta").value("fthsvr2026@gmail.com"));

        verify(tedarikciSurecServisi).satinalmaFormuGonder(1L, 6L, 10L, "Ofis malzemesi", "deneme-1", null);
    }

    @Test
    void girisYoksaFormGonderim401Doner() throws Exception {
        mockMvc.perform(multipart("/api/talepler/1/satinalma-formu-gonder")
                        .param("tedarikciId", "10")
                        .param("disTanim", "Ofis malzemesi")
                        .param("denemeKimligi", "deneme-1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tedarikciFormuYukleMultipartCalisir() throws Exception {
        when(tedarikciSurecServisi.tedarikciFormuYukle(eq(1L), eq(6L), eq(10L), any(), any()))
                .thenReturn(new TalepTedarikciFormuDto(200L, 10L, "fthsvr2026", "Zeynep Kaya",
                        LocalDateTime.now(), "teklif-formu.pdf", "/api/talepler/1/tedarikci-formu/200/dosya",
                        "Not", "BEKLIYOR", null, null, null));

        MockMultipartFile dosya = new MockMultipartFile("dosya", "teklif-formu.pdf",
                "application/pdf", "%PDF-1.4".getBytes());

        mockMvc.perform(multipart("/api/talepler/1/tedarikci-formu-yukle")
                        .file(dosya)
                        .param("tedarikciId", "10")
                        .param("not", "Not")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(6L, Rol.SATIN_ALMA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amirDurumu").value("BEKLIYOR"));

        verify(tedarikciSurecServisi).tedarikciFormuYukle(eq(1L), eq(6L), eq(10L), any(), eq("Not"));
    }

    @Test
    void yazismaListesi200Doner() throws Exception {
        when(tedarikciSurecServisi.tedarikciFormlari(1L, 6L))
                .thenReturn(List.of(new TedarikciFormYazismaDto(10L, "fthsvr2026", "fthsvr2026@gmail.com",
                        true, LocalDateTime.now(), null, false, LocalDateTime.now(),
                        null, null, null, null, List.of())));

        mockMvc.perform(get("/api/talepler/1/tedarikci-formlari")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(6L, Rol.SATIN_ALMA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tedarikciAdi").value("fthsvr2026"))
                .andExpect(jsonPath("$[0].formGonderildiMi").value(true));
    }

    @Test
    void amirKararUcuServisiCagirir() throws Exception {
        when(tedarikciSurecServisi.tedarikciFormuAmirKarar(eq(1L), eq(200L), eq(5L),
                any(AmirFormKararIstegi.class)))
                .thenReturn(new TalepTedarikciFormuDto(200L, 10L, "fthsvr2026", "Zeynep Kaya",
                        LocalDateTime.now(), "teklif-formu.pdf", null, null, "ONAYLANDI",
                        "Uygun", LocalDateTime.now(), "Murat Demir"));

        mockMvc.perform(post("/api/talepler/1/tedarikci-formu/200/amir-karar")
                        .contentType("application/json")
                        .content("{\"onay\":true,\"not\":\"Uygun\"}")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(5L, Rol.BIRIM_AMIRI)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amirDurumu").value("ONAYLANDI"))
                .andExpect(jsonPath("$.amirKararVerenAd").value("Murat Demir"));
    }

    @Test
    void tedarikciFormuDosyasi200Doner() throws Exception {
        when(tedarikciSurecServisi.tedarikciFormuDosya(eq(1L), eq(200L), eq(6L)))
                .thenReturn(new TedarikciSurecServisi.FormDosyaCevabi(
                        new org.springframework.core.io.ByteArrayResource("%PDF-1.4".getBytes()),
                        "application/pdf", "tedarikci-formu-200.pdf"));

        mockMvc.perform(get("/api/talepler/1/tedarikci-formu/200/dosya")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(6L, Rol.SATIN_ALMA)))
                .andExpect(status().isOk());
    }
}
