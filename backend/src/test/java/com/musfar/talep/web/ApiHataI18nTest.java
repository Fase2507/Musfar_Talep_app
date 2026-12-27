package com.musfar.talep.web;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.config.WebConfig;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Oturum;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.repo.KullaniciRepository;
import com.musfar.talep.repo.OturumRepository;
import com.musfar.talep.service.OturumFiltresi;
import com.musfar.talep.service.TalepCopKutusuServisi;
import com.musfar.talep.service.TalepPdfServisi;
import com.musfar.talep.service.TalepService;
import com.musfar.talep.service.TedarikciSurecServisi;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TalepController.class)
@Import(WebConfig.class)
class ApiHataI18nTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TalepService talepServisi;

    @MockBean
    private TedarikciSurecServisi tedarikciSurecServisi;

    @MockBean
    private TalepCopKutusuServisi copKutusuServisi;

    @MockBean
    private TalepPdfServisi talepPdfServisi;

    @MockBean
    private OturumRepository oturumRepository;

    @MockBean
    private KullaniciRepository kullaniciRepository;

    private static final String TEST_TOKEN = "test-oturum-token";

    private Kullanici kullanici(long id) {
        Kullanici k = new Kullanici();
        k.setId(id);
        k.setRol(Rol.CALISAN);
        k.setAktif(true);
        k.setEmailDogrulandi(true);
        return k;
    }

    private void oturumHazirla() {
        Kullanici k = kullanici(1L);
        Oturum o = new Oturum();
        o.setKullanici(k);
        o.setTokenHash(OturumFiltresi.sha256Hex(TEST_TOKEN));
        o.setSonKullanma(Instant.now().plusSeconds(3600));
        o.setIptal(false);
        when(oturumRepository.findByTokenHashAndIptalFalse(OturumFiltresi.sha256Hex(TEST_TOKEN)))
                .thenReturn(Optional.of(o));
        when(kullaniciRepository.findById(1L)).thenReturn(Optional.of(k));
    }

    @Test
    void basliksizIstekTurkceDoner() throws Exception {
        oturumHazirla();
        when(talepServisi.detay(any(), any()))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));

        mockMvc.perform(get("/api/talepler/99")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.hata").value("Talep bulunamadı."))
                .andExpect(jsonPath("$.hataKodu").value("talep.bulunamadi"));
    }

    @Test
    void turkceBaslikTurkceDoner() throws Exception {
        oturumHazirla();
        when(talepServisi.detay(any(), any()))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));

        mockMvc.perform(get("/api/talepler/99")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "tr"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.hata").value("Talep bulunamadı."))
                .andExpect(jsonPath("$.hataKodu").value("talep.bulunamadi"));
    }

    @Test
    void ingilizceBaslikIngilizceDoner() throws Exception {
        oturumHazirla();
        when(talepServisi.detay(any(), any()))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));

        mockMvc.perform(get("/api/talepler/99")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.hata").value("Request not found."))
                .andExpect(jsonPath("$.hataKodu").value("talep.bulunamadi"));
    }

    @Test
    void desteklenmeyenDilTurkceDoner() throws Exception {
        oturumHazirla();
        when(talepServisi.detay(any(), any()))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));

        mockMvc.perform(get("/api/talepler/99")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "fr"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.hata").value("Talep bulunamadı."))
                .andExpect(jsonPath("$.hataKodu").value("talep.bulunamadi"));
    }

    @Test
    void ingilizceYetkiHatasiIngilizceDoner() throws Exception {
        mockMvc.perform(delete("/api/talepler/7").header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.hata").value("You must sign in to delete a request."))
                .andExpect(jsonPath("$.hataKodu").value("talep.silmeGiris"));

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void copKutusuGirisHatasiIngilizceDoner() throws Exception {
        mockMvc.perform(get("/api/talepler/cop-kutusu").header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.hata").value("You must sign in to view the trash."))
                .andExpect(jsonPath("$.hataKodu").value("talep.copKutusuGiris"));

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void geriYuklemeYetkisizHatasiIngilizceDoner() throws Exception {
        when(copKutusuServisi.geriYukle(7L, 1L))
                .thenThrow(new ApiException(HttpStatus.FORBIDDEN, "talep.geriYuklemeYetkisiz"));

        mockMvc.perform(post("/api/talepler/7/geri-yukle")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L))
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.hata").value("You are not authorized to restore this request."))
                .andExpect(jsonPath("$.hataKodu").value("talep.geriYuklemeYetkisiz"));
    }

    @Test
    void kaliciSilmeYetkisizHatasiIngilizceDoner() throws Exception {
        org.mockito.Mockito.doThrow(new ApiException(HttpStatus.FORBIDDEN, "talep.kaliciSilmeYetkisiz"))
                .when(copKutusuServisi).kaliciSil(7L, 1L);

        mockMvc.perform(delete("/api/talepler/7/kalici")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L))
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.hata").value("You are not authorized to permanently delete this request."))
                .andExpect(jsonPath("$.hataKodu").value("talep.kaliciSilmeYetkisiz"));
    }

    @Test
    void bozukJson400Doner() throws Exception {
        mockMvc.perform(post("/api/talepler/1/onayla")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(5L))
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "tr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bozuk"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata").value("Geçersiz istek."))
                .andExpect(jsonPath("$.hataKodu").value("istek.gecersiz"));

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void eksikMultipartAlani400Doner() throws Exception {
        MockMultipartFile foto = new MockMultipartFile("foto", "foto.jpg", "image/jpeg", new byte[]{1});

        mockMvc.perform(multipart("/api/talepler")
                        .file(foto)
                        .param("kategori", "KIRTASIYE")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L))
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.hata").value("Invalid request."))
                .andExpect(jsonPath("$.hataKodu").value("istek.gecersiz"));

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void desteklenmeyenContentType415Doner() throws Exception {
        mockMvc.perform(post("/api/talepler")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L))
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "tr")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.hata").value("Desteklenmeyen içerik türü."))
                .andExpect(jsonPath("$.hataKodu").value("istek.medyaTuru"));

        verifyNoInteractions(copKutusuServisi);
    }

    @Test
    void buyukDosya413Doner() throws Exception {
        when(talepServisi.olustur(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new MaxUploadSizeExceededException(5L));

        mockMvc.perform(multipart("/api/talepler")
                        .param("baslik", "Dosya testi")
                        .param("aciklama", "Dosya boyutu testi için açıklama.")
                        .param("kategori", "KIRTASIYE")
                        .requestAttr(OturumFiltresi.KULLANICI_ATTR, kullanici(1L))
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.hata").value("File size can be at most 5 MB."))
                .andExpect(jsonPath("$.hataKodu").value("dosya.boyut"));
    }
}
