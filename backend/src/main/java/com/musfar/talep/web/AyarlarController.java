package com.musfar.talep.web;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.dto.SatinAlmaEsigiYaniti;
import com.musfar.talep.service.AyarlarService;
import com.musfar.talep.service.OturumFiltresi;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ayar")
public class AyarlarController {

    private final AyarlarService ayarlarServisi;

    public AyarlarController(AyarlarService ayarlarServisi) {
        this.ayarlarServisi = ayarlarServisi;
    }

    @GetMapping("/satin-alma-esigi")
    public SatinAlmaEsigiYaniti satinAlmaEsigi(HttpServletRequest request) {
        if (OturumFiltresi.mevcutKullanici(request).isEmpty()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "auth.oturumGecersiz");
        }
        return new SatinAlmaEsigiYaniti(ayarlarServisi.satinAlmaEsigi());
    }
}
