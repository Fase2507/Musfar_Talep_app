package com.musfar.talep.web;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.dto.KullaniciGuncellemeIstegi;
import com.musfar.talep.dto.KullaniciOlusturmaIstegi;
import com.musfar.talep.dto.KullaniciYaniti;
import com.musfar.talep.service.KimlikService;
import com.musfar.talep.service.OturumFiltresi;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/kullanicilar")
public class AdminKullaniciController {

    private final KimlikService kimlikServisi;

    public AdminKullaniciController(KimlikService kimlikServisi) {
        this.kimlikServisi = kimlikServisi;
    }

    private Kullanici aktor(HttpServletRequest request) {
        Kullanici k = OturumFiltresi.mevcutKullanici(request)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "auth.oturumGecersiz"));
        if (k.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.yetkisiz");
        }
        return k;
    }

    @GetMapping
    public List<KullaniciYaniti> liste(HttpServletRequest request,
                                       @RequestParam(required = false) String arama,
                                       @RequestParam(required = false) String rol,
                                       @RequestParam(required = false) Boolean aktif) {
        aktor(request);
        return kimlikServisi.adminListe(arama, rol, aktif).stream()
                .map(kimlikServisi::yanit).toList();
    }

    @PostMapping
    public KullaniciYaniti olustur(@Valid @RequestBody KullaniciOlusturmaIstegi istek,
                                    HttpServletRequest request) {
        Kullanici aktor = aktor(request);
        String ip = request.getRemoteAddr();
        Kullanici u = kimlikServisi.adminOlustur(istek, aktor, ip);
        return kimlikServisi.yanit(u);
    }

    @PutMapping("/{id}")
    public KullaniciYaniti guncelle(@PathVariable Long id,
                                     @Valid @RequestBody KullaniciGuncellemeIstegi istek,
                                     HttpServletRequest request) {
        Kullanici aktor = aktor(request);
        Kullanici u = kimlikServisi.adminGuncelle(id, istek, aktor);
        return kimlikServisi.yanit(u);
    }

    @PostMapping("/{id}/aktiflestir")
    public ResponseEntity<Void> aktiflestir(@PathVariable Long id, HttpServletRequest request) {
        Kullanici aktor = aktor(request);
        kimlikServisi.adminAktiflestir(id, aktor);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/pasiflestir")
    public ResponseEntity<Void> pasiflestir(@PathVariable Long id, HttpServletRequest request) {
        Kullanici aktor = aktor(request);
        kimlikServisi.adminPasiflestir(id, aktor);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/sifre-sifirla")
    public ResponseEntity<Void> sifreSifirla(@PathVariable Long id, HttpServletRequest request) {
        Kullanici aktor = aktor(request);
        String ip = request.getRemoteAddr();
        kimlikServisi.adminSifreSifirla(id, aktor, ip);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> sil(@PathVariable Long id, HttpServletRequest request) {
        Kullanici aktor = aktor(request);
        kimlikServisi.adminSil(id, aktor);
        return ResponseEntity.noContent().build();
    }
}