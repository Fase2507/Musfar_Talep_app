package com.musfar.talep.web;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TalepControllerSilmeTest {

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
    void baslikYoksa401Doner() throws Exception {
        mockMvc.perform(delete("/api/talepler/7"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void gecersizBearer401Doner() throws Exception {
        mockMvc.perform(delete("/api/talepler/7").header("Authorization", "Bearer gecersiz"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void gecerliBaslikla204Doner() throws Exception {
        mockMvc.perform(delete("/api/talepler/7").requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L)))
                .andExpect(status().isNoContent());

        verify(copKutusuServisi).sil(7L, 1L);
    }
}
