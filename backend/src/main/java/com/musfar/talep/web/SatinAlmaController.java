package com.musfar.talep.web;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.dto.SatinAlmaDashboardYaniti;
import com.musfar.talep.dto.SatinAlmaOzet;
import com.musfar.talep.dto.TalepYaniti;
import com.musfar.talep.service.OturumFiltresi;
import com.musfar.talep.service.TalepService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/satin-alma")
public class SatinAlmaController {

    private final TalepService talepServisi;

    public SatinAlmaController(TalepService talepServisi) {
        this.talepServisi = talepServisi;
    }

    private Kullanici kullanici(HttpServletRequest request) {
        return OturumFiltresi.mevcutKullanici(request)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "talep.kuyrukGiris"));
    }

    private void kuyrukYetkisi(Kullanici kullanici) {
        if (kullanici.getRol() == Rol.CALISAN || kullanici.getRol() == Rol.BIRIM_AMIRI) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.kuyrukYetkisiz");
        }
    }

    @GetMapping("/kuyruk")
    public List<TalepYaniti> kuyruk(HttpServletRequest request,
                                    @RequestParam(required = false) String durum,
                                    @RequestParam(required = false) String birim,
                                    @RequestParam(required = false) String arama) {
        Kullanici kullanici = kullanici(request);
        kuyrukYetkisi(kullanici);
        return talepServisi.kuyrukListele(durum, birim, arama);
    }

    @PostMapping("/kuyruk/sirala")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sirala(HttpServletRequest request, @RequestBody Map<Long, Integer> siralar) {
        Kullanici kullanici = kullanici(request);
        if (kullanici.getRol() != Rol.SATIN_ALMA && kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
        }
        talepServisi.kuyrukSirala(siralar);
    }

    @GetMapping("/ozet")
    public SatinAlmaOzet ozet(HttpServletRequest request,
                             @RequestParam(required = false) String durum,
                             @RequestParam(required = false) String birim) {
        Kullanici kullanici = kullanici(request);
        kuyrukYetkisi(kullanici);
        return talepServisi.satinAlmaOzet(durum, birim);
    }

    @GetMapping("/dashboard")
    public SatinAlmaDashboardYaniti dashboard(HttpServletRequest request,
                                              @RequestParam(required = false, defaultValue = "tumu") String donem) {
        Kullanici kullanici = kullanici(request);
        kuyrukYetkisi(kullanici);
        return talepServisi.satinAlmaDashboard(donem);
    }
}
