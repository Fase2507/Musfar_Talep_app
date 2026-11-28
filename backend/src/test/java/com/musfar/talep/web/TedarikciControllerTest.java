package com.musfar.talep.web;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.dto.TedarikciDto;
import com.musfar.talep.dto.TedarikciIstegi;
import com.musfar.talep.service.OturumFiltresi;
import com.musfar.talep.service.TedarikciService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TedarikciControllerTest {

    @Mock
    private TedarikciService tedarikciServisi;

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
        mockMvc = MockMvcBuilders.standaloneSetup(new TedarikciController(tedarikciServisi))
                .setControllerAdvice(new ApiHataYakalayici(mesajlar))
                .build();
    }

    @Test
    void listeleYetkisizRolIse403Doner() throws Exception {
        mockMvc.perform(get("/api/tedarikciler")
                .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L, Rol.CALISAN)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.hataKodu").value("auth.yetkisiz"));

        verifyNoInteractions(tedarikciServisi);
    }

    @Test
    void listeleBasarili200Doner() throws Exception {
        TedarikciDto dto = new TedarikciDto(1L, "Aksoy Kırtasiye", "Kırtasiye", "Ali Veli",
                "0555 123 45 67", null, true, LocalDateTime.now());
        when(tedarikciServisi.listele(null, null, Boolean.TRUE, Rol.SATIN_ALMA)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/tedarikciler")
                .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(6L, Rol.SATIN_ALMA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].ad").value("Aksoy Kırtasiye"));

        verify(tedarikciServisi).listele(null, null, Boolean.TRUE, Rol.SATIN_ALMA);
    }

    @Test
    void listeleFiltreliBasarili200Doner() throws Exception {
        when(tedarikciServisi.listele("IT", "lite", Boolean.TRUE, Rol.SATIN_ALMA)).thenReturn(List.of());

        mockMvc.perform(get("/api/tedarikciler")
                .param("sektor", "IT")
                .param("arama", "lite")
                .param("aktif", "true")
                .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(6L, Rol.SATIN_ALMA)))
                .andExpect(status().isOk());

        verify(tedarikciServisi).listele("IT", "lite", Boolean.TRUE, Rol.SATIN_ALMA);
    }

    @Test
    void olusturGecerliIstekle201Doner() throws Exception {
        TedarikciDto dto = new TedarikciDto(2L, "Tekno IT", "IT", null, "0212 555 00 00", null, true, LocalDateTime.now());
        when(tedarikciServisi.olustur(any(TedarikciIstegi.class))).thenReturn(dto);

        mockMvc.perform(post("/api/tedarikciler")
                        .contentType("application/json")
                        .content("{\"ad\":\"Tekno IT\",\"sektor\":\"IT\",\"iletisimBilgisi\":\"0212 555 00 00\"}")
                .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(6L, Rol.SATIN_ALMA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.ad").value("Tekno IT"));

        verify(tedarikciServisi).olustur(any(TedarikciIstegi.class));
    }

    @Test
    void olusturEksikAlanIse400Doner() throws Exception {
        when(tedarikciServisi.olustur(any(TedarikciIstegi.class)))
                .thenThrow(new ApiException(HttpStatus.BAD_REQUEST, "tedarikci.adZorunlu"));

        mockMvc.perform(post("/api/tedarikciler")
                        .contentType("application/json")
                        .content("{\"ad\":\"\",\"sektor\":\"IT\",\"iletisimBilgisi\":\"x\"}")
                .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(6L, Rol.SATIN_ALMA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hataKodu").value("tedarikci.adZorunlu"));

        verify(tedarikciServisi).olustur(any(TedarikciIstegi.class));
    }

    @Test
    void guncelleBasarili200Doner() throws Exception {
        TedarikciDto dto = new TedarikciDto(1L, "Guncel", "Temizlik", "Ayşe", "0555 000 00 00", null, true, LocalDateTime.now());
        when(tedarikciServisi.guncelle(eq(1L), any(TedarikciIstegi.class), any(Kullanici.class))).thenReturn(dto);

        mockMvc.perform(put("/api/tedarikciler/1")
                        .contentType("application/json")
                        .content("{\"ad\":\"Guncel\",\"sektor\":\"Temizlik\",\"iletisimBilgisi\":\"0555 000 00 00\"}")
                .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L, Rol.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ad").value("Guncel"));

        verify(tedarikciServisi).guncelle(eq(1L), any(TedarikciIstegi.class), any(Kullanici.class));
    }

    @Test
    void guncelBulunamadiIse404Doner() throws Exception {
        when(tedarikciServisi.guncelle(eq(99L), any(TedarikciIstegi.class), any(Kullanici.class)))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "tedarikci.bulunamadi"));

        mockMvc.perform(put("/api/tedarikciler/99")
                        .contentType("application/json")
                        .content("{\"ad\":\"X\",\"sektor\":\"Y\",\"iletisimBilgisi\":\"z\"}")
                .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L, Rol.ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.hataKodu").value("tedarikci.bulunamadi"));
    }

    @Test
    void pasiflestirBasarili204Doner() throws Exception {
        mockMvc.perform(delete("/api/tedarikciler/3")
                .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L, Rol.ADMIN)))
                .andExpect(status().isNoContent());

        verify(tedarikciServisi).pasiflestir(eq(3L), any(Kullanici.class));
    }
}
