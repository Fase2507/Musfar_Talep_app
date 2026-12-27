package com.musfar.talep.web;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Aciliyet;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kategori;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.dto.AmirFormKararIstegi;
import com.musfar.talep.dto.CopKutusuTalebi;
import com.musfar.talep.dto.FkfSofBelgeDurumuDto;
import com.musfar.talep.dto.OnayIstegi;
import com.musfar.talep.dto.PazarArastirmaIstegi;
import com.musfar.talep.dto.RedIstegi;
import com.musfar.talep.dto.RozetYaniti;
import com.musfar.talep.dto.TalepGuncellemeIstegi;
import com.musfar.talep.dto.TalepTopluCopeTasimaSonucu;
import com.musfar.talep.dto.TalepTopluGeriYuklemeSonucu;
import com.musfar.talep.dto.TalepTedarikciFormuDto;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.dto.TedarikciFormGonderimDto;
import com.musfar.talep.dto.TedarikciFormYazismaDto;
import com.musfar.talep.dto.TeklifIstegi;
import com.musfar.talep.service.OturumFiltresi;
import com.musfar.talep.service.TalepCopKutusuServisi;
import com.musfar.talep.service.TalepPdfServisi;
import com.musfar.talep.service.TalepService;
import com.musfar.talep.service.TedarikciSurecServisi;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/talepler")
public class TalepController {

    private final TalepService talepServisi;
    private final TedarikciSurecServisi tedarikciSurecServisi;
    private final TalepCopKutusuServisi copKutusuServisi;
    private final TalepPdfServisi talepPdfServisi;

    public TalepController(TalepService talepServisi,
                           TedarikciSurecServisi tedarikciSurecServisi,
                           TalepCopKutusuServisi copKutusuServisi,
                           TalepPdfServisi talepPdfServisi) {
        this.talepServisi = talepServisi;
        this.tedarikciSurecServisi = tedarikciSurecServisi;
        this.copKutusuServisi = copKutusuServisi;
        this.talepPdfServisi = talepPdfServisi;
    }

    private long kullaniciId(HttpServletRequest request, String hataKodu) {
        Kullanici k = OturumFiltresi.mevcutKullanici(request)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, hataKodu));
        return k.getId();
    }

    @GetMapping
    public List<TalepYaniti> listele(HttpServletRequest request,
            @RequestParam(required = false) Durum durum,
            @RequestParam(required = false) Kategori kategori,
            @RequestParam(required = false) String arama,
            @RequestParam(required = false) String birim,
            @RequestParam(required = false) Long talepEdenId) {
        long kullaniciId = kullaniciId(request, "talep.listeleGiris");
        return talepServisi.listele(kullaniciId, durum, kategori, arama, birim, talepEdenId);
    }

    @GetMapping("/rozet")
    public RozetYaniti rozet(HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.listeleGiris");
        return talepServisi.rozetSayisi(kullaniciId);
    }

    @GetMapping("/{id}")
    public TalepYaniti detay(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.detayGiris");
        return talepServisi.detay(id, kullaniciId);
    }

    @GetMapping("/cop-kutusu")
    public List<CopKutusuTalebi> copKutusu(HttpServletRequest request,
                                           @RequestParam(required = false) String arama) {
        long id = kullaniciId(request, "talep.copKutusuGiris");
        return copKutusuServisi.copKutusu(id, arama);
    }

    @PostMapping("/{id}/geri-yukle")
    public TalepYaniti geriYukle(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.geriYuklemeGiris");
        return copKutusuServisi.geriYukle(id, kullaniciId);
    }

    @PostMapping("/cop-kutusu/toplu-geri-yukle")
    public TalepTopluGeriYuklemeSonucu topluGeriYukle(HttpServletRequest request,
                                                      @RequestBody(required = false) Long[] talepIdleri) {
        long kullaniciId = kullaniciId(request, "talep.geriYuklemeGiris");
        List<Long> idler = talepIdleri == null ? List.of() : List.of(talepIdleri);
        return copKutusuServisi.topluGeriYukle(idler, kullaniciId);
    }

    @DeleteMapping("/{id}/kalici")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void kaliciSil(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.kaliciSilmeGiris");
        copKutusuServisi.kaliciSil(id, kullaniciId);
    }

    @DeleteMapping("/cop-kutusu/toplu-silme")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void copKutusuTopluSil(HttpServletRequest request,
                                  @RequestBody(required = false) Long[] talepIdleri) {
        long kullaniciId = kullaniciId(request, "talep.kaliciSilmeGiris");
        List<Long> idler = talepIdleri == null ? List.of() : List.of(talepIdleri);
        copKutusuServisi.copKutusuTopluSil(idler, kullaniciId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public TalepYaniti olustur(HttpServletRequest request,
                               @RequestParam String baslik,
                               @RequestParam String aciklama,
                               @RequestParam String kategori,
                               @RequestParam(required = false) BigDecimal tutarTahmini,
                               @RequestParam(required = false) Integer miktar,
                               @RequestParam(required = false) String aciliyet,
                               @RequestParam(required = false) MultipartFile foto) {
        long kullaniciId = kullaniciId(request, "talep.olusturmaGiris");

        Integer miktarDegeri = miktar == null ? 1 : miktar;
        if (miktarDegeri < 1) {
            throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "talep.miktarGecersiz");
        }
        Aciliyet aciliyetDegeri = null;
        if (aciliyet != null && !aciliyet.isBlank()) {
            try {
                aciliyetDegeri = Aciliyet.valueOf(aciliyet.trim());
            } catch (IllegalArgumentException e) {
                throw new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "talep.aciliyetGecersiz");
            }
        }

        return talepServisi.olustur(kullaniciId, baslik, aciklama, kategori, tutarTahmini,
                miktarDegeri, aciliyetDegeri, foto);
    }

    @PutMapping("/{id}")
    public TalepYaniti guncelle(@PathVariable Long id,
                                HttpServletRequest request,
                                @RequestBody(required = false) TalepGuncellemeIstegi istek) {
        long kullaniciId = kullaniciId(request, "talep.duzenlemeGiris");
        return talepServisi.guncelle(id, kullaniciId, istek);
    }

    @PostMapping("/{id}/onayla")
    public TalepYaniti onayla(@PathVariable Long id, HttpServletRequest request,
                              @RequestBody(required = false) OnayIstegi istek) {
        long kullaniciId = kullaniciId(request, "talep.kararGiris");
        return talepServisi.onayla(id, kullaniciId, istek == null ? null : istek.not());
    }

    @PostMapping("/{id}/reddet")
    public TalepYaniti reddet(@PathVariable Long id, HttpServletRequest request,
                              @RequestBody(required = false) RedIstegi istek) {
        long kullaniciId = kullaniciId(request, "talep.kararGiris");
        return talepServisi.reddet(id, kullaniciId, istek == null ? null : istek.gerekce());
    }

    @PostMapping("/{id}/satin-al")
    public TalepYaniti satinAl(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.satinAlmaGiris");
        return talepServisi.satinAl(id, kullaniciId);
    }

    @PostMapping("/{id}/teslim-et")
    public TalepYaniti teslimEt(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.teslimEtGiris");
        return talepServisi.teslimEt(id, kullaniciId);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.pdfGiris");
        byte[] icerik = talepPdfServisi.pdfOlustur(id, kullaniciId);
        String dosyaAdi = "musfar-talep-" + id + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + dosyaAdi + "\"")
                .body(icerik);
    }

    @GetMapping("/{id}/foto")
    public ResponseEntity<Resource> foto(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.fotoGiris");
        TalepService.FotoCevabi cevap = talepServisi.foto(id, kullaniciId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(3600, TimeUnit.SECONDS).cachePrivate())
                .contentType(MediaType.parseMediaType(cevap.icerikTuru()))
                .body(cevap.kaynak());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void sil(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.silmeGiris");
        copKutusuServisi.sil(id, kullaniciId);
    }

    @PostMapping("/toplu-cope-tasima")
    public TalepTopluCopeTasimaSonucu topluCopeTasima(HttpServletRequest request,
                                                       @RequestBody(required = false) Long[] talepIdleri) {
        long kullaniciId = kullaniciId(request, "talep.silmeGiris");
        List<Long> idler = talepIdleri == null ? List.of() : List.of(talepIdleri);
        return copKutusuServisi.topluCopeTasima(idler, kullaniciId);
    }

    @PostMapping("/{id}/pazar-arastirma-baslat")
    public TalepYaniti pazarArastirmaBaslat(@PathVariable Long id, HttpServletRequest request,
                                            @RequestBody(required = false) PazarArastirmaIstegi istek) {
        long kullaniciId = kullaniciId(request, "talep.pazarArastirmaGiris");
        return tedarikciSurecServisi.pazarArastirmaBaslat(id, kullaniciId, istek);
    }

    @PostMapping("/{id}/teklif-kaydet")
    public TalepYaniti teklifKaydet(@PathVariable Long id, HttpServletRequest request,
                                    @RequestBody TeklifIstegi istek) {
        long kullaniciId = kullaniciId(request, "talep.teklifKaydetGiris");
        return tedarikciSurecServisi.teklifKaydet(id, kullaniciId, istek);
    }

    @PostMapping("/{id}/satinalma-formu-olustur")
    public TalepYaniti satinalmaFormuOlustur(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.formOlusturmaGiris");
        return tedarikciSurecServisi.satinalmaFormuOlustur(id, kullaniciId);
    }

    @GetMapping("/{id}/fkf-sof-indir")
    public ResponseEntity<Resource> fkfSofIndir(@PathVariable Long id,
                                                HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.formIndirmeGiris");
        Resource kaynak = tedarikciSurecServisi.fkfSofIndir(id, kullaniciId);
        String dosyaAdi = "musfar-" + id + "-fkf-sof.xlsx";
        return ResponseEntity.ok()
                .contentType(new MediaType("application", "vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + dosyaAdi + "\"")
                .body(kaynak);
    }

    @GetMapping("/{id}/fkf-sof")
    public FkfSofBelgeDurumuDto fkfSofDurumu(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.fkfSofGoruntulemeGiris");
        return tedarikciSurecServisi.fkfSofDurumu(id, kullaniciId);
    }

    @PostMapping(value = "/{id}/fkf-sof/gonder", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FkfSofBelgeDurumuDto fkfSofGonder(@PathVariable Long id,
                                             HttpServletRequest request,
                                             @RequestParam("dosya") MultipartFile dosya) {
        long kullaniciId = kullaniciId(request, "talep.fkfSofYuklemeGiris");
        return tedarikciSurecServisi.fkfSofGonder(id, kullaniciId, dosya);
    }

    @GetMapping("/{id}/fkf-sof/satin-alma-dosya")
    public ResponseEntity<Resource> fkfSofSatinAlmaDosya(@PathVariable Long id,
                                                         HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.fkfSofIndirmeGiris");
        TedarikciSurecServisi.FormDosyaCevabi cevap = tedarikciSurecServisi.fkfSofSatinAlmaDosya(id, kullaniciId);
        return belgeYaniti(cevap, "musfar-" + id + "-fkf-sof");
    }

    @PostMapping(value = "/{id}/fkf-sof/yonetici-yukle", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FkfSofBelgeDurumuDto fkfSofYoneticiYukle(@PathVariable Long id,
                                                    HttpServletRequest request,
                                                    @RequestParam("dosya") MultipartFile dosya) {
        long kullaniciId = kullaniciId(request, "talep.fkfSofYuklemeGiris");
        return tedarikciSurecServisi.fkfSofYoneticiYukle(id, kullaniciId, dosya);
    }

    @GetMapping("/{id}/fkf-sof/yonetici-dosya")
    public ResponseEntity<Resource> fkfSofYoneticiDosya(@PathVariable Long id,
                                                        HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.fkfSofIndirmeGiris");
        TedarikciSurecServisi.FormDosyaCevabi cevap = tedarikciSurecServisi.fkfSofYoneticiDosya(id, kullaniciId);
        return belgeYaniti(cevap, "musfar-" + id + "-fkf-sof-onayli");
    }

    private ResponseEntity<Resource> belgeYaniti(TedarikciSurecServisi.FormDosyaCevabi cevap, String varsayilanAd) {
        String guvenliAd = cevap.dosyaAdi() != null && !cevap.dosyaAdi().isBlank() ? cevap.dosyaAdi() : varsayilanAd;
        String contentDisposition = "attachment; filename*=UTF-8''"
                + java.net.URLEncoder.encode(guvenliAd, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(cevap.icerikTuru()))
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition)
                .body(cevap.kaynak());
    }

    @PostMapping(value = "/{id}/satinalma-formu-gonder", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<TedarikciFormGonderimDto> satinalmaFormuGonder(@PathVariable Long id,
                                                               HttpServletRequest request,
                                                               @RequestParam("tedarikciId") Long tedarikciId,
                                                               @RequestParam(value = "disTanim", required = false) String disTanim,
                                                               @RequestParam(value = "denemeKimligi", required = false) String denemeKimligi,
                                                               @RequestParam(value = "dosya", required = false) MultipartFile dosya) {
        long kullaniciId = kullaniciId(request, "talep.formGonderimGiris");
        TedarikciFormGonderimDto sonuc = tedarikciSurecServisi.satinalmaFormuGonder(id, kullaniciId, tedarikciId,
                disTanim, denemeKimligi, dosya);
        return List.of(sonuc);
    }

    @PostMapping(value = "/{id}/tedarikci-formu-yukle", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TalepTedarikciFormuDto tedarikciFormuYukle(@PathVariable Long id,
                                                      HttpServletRequest request,
                                                      @RequestParam("tedarikciId") Long tedarikciId,
                                                      @RequestParam("dosya") MultipartFile dosya,
                                                      @RequestParam(value = "not", required = false) String not) {
        long kullaniciId = kullaniciId(request, "talep.formYuklemeGiris");
        return tedarikciSurecServisi.tedarikciFormuYukle(id, kullaniciId, tedarikciId, dosya, not);
    }

    @GetMapping("/{id}/tedarikci-formlari")
    public List<TedarikciFormYazismaDto> tedarikciFormlari(@PathVariable Long id, HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.yazismaGiris");
        return tedarikciSurecServisi.tedarikciFormlari(id, kullaniciId);
    }

    @PostMapping("/{id}/tedarikci-formu/{kayitId}/amir-karar")
    public TalepTedarikciFormuDto tedarikciFormuAmirKarar(@PathVariable Long id,
                                                          @PathVariable Long kayitId,
                                                          HttpServletRequest request,
                                                          @RequestBody AmirFormKararIstegi istek) {
        long kullaniciId = kullaniciId(request, "talep.amirKararGiris");
        return tedarikciSurecServisi.tedarikciFormuAmirKarar(id, kayitId, kullaniciId, istek);
    }

    @GetMapping("/{id}/tedarikci-formu/{kayitId}/dosya")
    public ResponseEntity<Resource> tedarikciFormuDosya(@PathVariable Long id,
                                                        @PathVariable Long kayitId,
                                                        HttpServletRequest request) {
        long kullaniciId = kullaniciId(request, "talep.yazismaGiris");
        TedarikciSurecServisi.FormDosyaCevabi cevap = tedarikciSurecServisi.tedarikciFormuDosya(id, kayitId, kullaniciId);
        String guvenliAd = cevap.dosyaAdi() != null ? cevap.dosyaAdi() : "tedarikci-formu.pdf";
        String contentDisposition = "attachment; filename*=UTF-8''"
                + java.net.URLEncoder.encode(guvenliAd, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(cevap.icerikTuru()))
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition)
                .body(cevap.kaynak());
    }
}
