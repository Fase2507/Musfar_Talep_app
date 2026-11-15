package com.musfar.talep.web;

import com.musfar.talep.dto.GirisIstegi;
import com.musfar.talep.dto.KayitIstegi;
import com.musfar.talep.dto.KodDogrulamaIstegi;
import com.musfar.talep.dto.KodYenilemeIstegi;
import com.musfar.talep.dto.KullaniciYaniti;
import com.musfar.talep.dto.SifreSifirlaDogrulamaIstegi;
import com.musfar.talep.dto.SifreSifirlaIstegi;
import com.musfar.talep.service.KimlikService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class KimlikController {

    private final KimlikService kimlikServisi;

    public KimlikController(KimlikService kimlikServisi) {
        this.kimlikServisi = kimlikServisi;
    }

    @PostMapping("/login")
    public Map<String, Object> giris(@Valid @RequestBody GirisIstegi istek, HttpServletRequest request) {
        KimlikService.GirisYaniti yanit = kimlikServisi.girisYap(
                istek, request.getRemoteAddr(), request.getHeader("User-Agent"));
        return Map.of(
                "token", yanit.token(),
                "sonKullanma", yanit.sonKullanma(),
                "kullanici", yanit.kullanici()
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> cikis(@RequestHeader(value = "Authorization", required = false) String auth) {
        String token = null;
        if (auth != null && auth.startsWith("Bearer ")) {
            token = auth.substring(7).trim();
        }
        kimlikServisi.cikisYap(token);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/ben")
    public KullaniciYaniti ben(HttpServletRequest request) {
        return kimlikServisi.yanit(kimlikServisi.ben(request));
    }

    @PostMapping("/kayit")
    public ResponseEntity<Map<String, Object>> kayit(@Valid @RequestBody KayitIstegi istek, HttpServletRequest request) {
        int durum = kimlikServisi.kayit(istek, request.getRemoteAddr());
        return ResponseEntity.status(durum).build();
    }

    @PostMapping("/kayit/dogrula")
    public Map<String, Object> kayitDogrula(@Valid @RequestBody KodDogrulamaIstegi istek) {
        KimlikService.GirisYaniti y = kimlikServisi.dogrulaKayit(istek);
        return Map.of("token", y.token(), "sonKullanma", y.sonKullanma(), "kullanici", y.kullanici());
    }

    @PostMapping("/kayit/kod-yenile")
    public ResponseEntity<Void> kayitKodYenile(@Valid @RequestBody KodYenilemeIstegi istek, HttpServletRequest request) {
        kimlikServisi.kodYenileKayit(istek, request.getRemoteAddr());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/sifre-sifirla")
    public ResponseEntity<Void> sifreSifirla(@Valid @RequestBody SifreSifirlaIstegi istek, HttpServletRequest request) {
        kimlikServisi.sifreSifirlaIstek(istek, request.getRemoteAddr());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/sifre-sifirla/dogrula")
    public ResponseEntity<Void> sifreSifirlaDogrula(@Valid @RequestBody SifreSifirlaDogrulamaIstegi istek) {
        kimlikServisi.sifreSifirlaDogrula(istek);
        return ResponseEntity.ok().build();
    }
}
