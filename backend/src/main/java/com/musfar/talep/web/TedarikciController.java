package com.musfar.talep.web;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.dto.TedarikciDto;
import com.musfar.talep.dto.TedarikciIstegi;
import com.musfar.talep.dto.TedarikciSecimDto;
import com.musfar.talep.service.OturumFiltresi;
import com.musfar.talep.service.TedarikciService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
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

import java.util.List;

@RestController
@RequestMapping("/api/tedarikciler")
public class TedarikciController {

    private final TedarikciService tedarikciServisi;

    public TedarikciController(TedarikciService tedarikciServisi) {
        this.tedarikciServisi = tedarikciServisi;
    }

    private Kullanici kullanici(HttpServletRequest request) {
        return OturumFiltresi.mevcutKullanici(request)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "auth.oturumGecersiz"));
    }

    private void satinAlmaYetkisi(Kullanici kullanici) {
        if (kullanici.getRol() != Rol.ADMIN && kullanici.getRol() != Rol.SATIN_ALMA) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.yetkisiz");
        }
    }

    private void adminYetkisi(Kullanici kullanici) {
        if (kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.yetkisiz");
        }
    }

    @GetMapping
    public List<TedarikciDto> listele(HttpServletRequest request,
                                      @RequestParam(required = false) String sektor,
                                      @RequestParam(required = false) String arama,
                                      @RequestParam(required = false) Boolean aktif) {
        Kullanici k = kullanici(request);
        satinAlmaYetkisi(k);
        boolean admin = k.getRol() == Rol.ADMIN;
        if (Boolean.FALSE.equals(aktif) && !admin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.yetkisiz");
        }
        Boolean gorunurAktif = admin ? aktif : Boolean.TRUE;
        return tedarikciServisi.listele(sektor, arama, gorunurAktif, k.getRol());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TedarikciDto olustur(HttpServletRequest request,
                                @RequestBody TedarikciIstegi istek) {
        Kullanici k = kullanici(request);
        satinAlmaYetkisi(k);
        return tedarikciServisi.olustur(istek);
    }

    @PutMapping("/{id}")
    public TedarikciDto guncelle(HttpServletRequest request,
                                 @PathVariable Long id,
                                 @RequestBody TedarikciIstegi istek) {
        Kullanici k = kullanici(request);
        satinAlmaYetkisi(k);
        return tedarikciServisi.guncelle(id, istek, k);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void pasiflestir(HttpServletRequest request,
                            @PathVariable Long id) {
        Kullanici k = kullanici(request);
        adminYetkisi(k);
        tedarikciServisi.pasiflestir(id, k);
    }

    @GetMapping("/talep/{talepId}")
    public List<TedarikciSecimDto> talebeBagliTedarikciler(HttpServletRequest request,
                                                           @PathVariable Long talepId) {
        Kullanici k = kullanici(request);
        return tedarikciServisi.tedarikcileriTalepleGetir(talepId);
    }
}
