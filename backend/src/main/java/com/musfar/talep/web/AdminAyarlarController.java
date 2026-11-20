package com.musfar.talep.web;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.dto.SatinAlmaEsigiIstegi;
import com.musfar.talep.dto.SatinAlmaEsigiYaniti;
import com.musfar.talep.service.AyarlarService;
import com.musfar.talep.service.OturumFiltresi;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ayar")
public class AdminAyarlarController {

    private final AyarlarService ayarlarServisi;

    public AdminAyarlarController(AyarlarService ayarlarServisi) {
        this.ayarlarServisi = ayarlarServisi;
    }

    private Kullanici aktor(HttpServletRequest request) {
        Kullanici k = OturumFiltresi.mevcutKullanici(request)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "auth.oturumGecersiz"));
        if (k.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.yetkisiz");
        }
        return k;
    }

    @GetMapping("/satin-alma-esigi")
    public SatinAlmaEsigiYaniti satinAlmaEsigi(HttpServletRequest request) {
        aktor(request);
        return new SatinAlmaEsigiYaniti(ayarlarServisi.satinAlmaEsigi());
    }

    @PutMapping("/satin-alma-esigi")
    public SatinAlmaEsigiYaniti guncelle(@RequestBody(required = false) SatinAlmaEsigiIstegi istek,
                                         HttpServletRequest request) {
        aktor(request);
        return new SatinAlmaEsigiYaniti(
                ayarlarServisi.satinAlmaEsigiGuncelle(istek == null ? null : istek.deger()));
    }
}
