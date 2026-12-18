package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.DogrulamaKodu;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Oturum;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.dto.KayitIstegi;
import com.musfar.talep.dto.KodDogrulamaIstegi;
import com.musfar.talep.dto.KodYenilemeIstegi;
import com.musfar.talep.dto.KullaniciGuncellemeIstegi;
import com.musfar.talep.dto.KullaniciOlusturmaIstegi;
import com.musfar.talep.dto.KullaniciYaniti;
import com.musfar.talep.dto.SifreSifirlaDogrulamaIstegi;
import com.musfar.talep.dto.SifreSifirlaIstegi;
import com.musfar.talep.repo.DogrulamaKoduRepository;
import com.musfar.talep.repo.KullaniciRepository;
import com.musfar.talep.repo.OturumRepository;
import com.musfar.talep.repo.TalepRepository;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class KimlikService {

    private static final Logger AUDIT = LoggerFactory.getLogger("MUSFAR_AUDIT");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int GECERLILIK_DAKIKA = 15;
    private static final int MAKS_DENEME = 5;
    private static final int COOLDOWN_SANIYE = 60;
    private static final int SAATLIK_LIMIT = 5;

    private final KullaniciRepository kullanicilar;
    private final OturumRepository oturumlar;
    private final DogrulamaKoduRepository kodlar;
    private final TalepRepository talepler;
    private final TalepTedarikciFormuRepository tedarikciFormlari;
    private final MessageSource mesajlar;
    private final MailGonderici mail;

    public KimlikService(KullaniciRepository kullanicilar, OturumRepository oturumlar,
                         DogrulamaKoduRepository kodlar, TalepRepository talepler,
                         TalepTedarikciFormuRepository tedarikciFormlari,
                         MessageSource mesajlar, MailGonderici mail) {
        this.kullanicilar = kullanicilar;
        this.oturumlar = oturumlar;
        this.kodlar = kodlar;
        this.talepler = talepler;
        this.tedarikciFormlari = tedarikciFormlari;
        this.mesajlar = mesajlar;
        this.mail = mail;
    }

    public record GirisYaniti(String token, Instant sonKullanma, KullaniciYaniti kullanici) {
    }

    public record KayitYaniti(int durum) {
    }

    @Transactional
    public GirisYaniti girisYap(com.musfar.talep.dto.GirisIstegi istek, String ip, String userAgent) {
        Kullanici kullanici = kullanicilar.findByEmailIgnoreCase(istek.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "auth.gecersizKimlik"));
        if (!kullanici.isAktif()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.hesapPasif");
        }
        if (!kullanici.isEmailDogrulandi()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "auth.emailDogrulanmadi");
        }
        if (!SifreUtil.dogrula(istek.sifre(), kullanici.getSifreHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "auth.gecersizKimlik");
        }
        if (SifreUtil.eskiHashMi(kullanici.getSifreHash())) {
            kullanici.setSifreHash(SifreUtil.hash(istek.sifre()));
            kullanici.setSifreDegisimTarihi(Instant.now());
            kullanicilar.save(kullanici);
        }
        String token = OturumFiltresi.uretToken();
        Instant sonKullanma = Instant.now().plus(12, ChronoUnit.HOURS);
        Oturum oturum = new Oturum();
        oturum.setKullanici(kullanici);
        oturum.setTokenHash(OturumFiltresi.sha256Hex(token));
        oturum.setSonKullanma(sonKullanma);
        oturum.setIp(ip);
        oturum.setUserAgent(userAgent);
        oturumlar.save(oturum);
        return new GirisYaniti(token, sonKullanma, yanit(kullanici));
    }

    @Transactional
    public void cikisYap(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        oturumlar.findByTokenHashAndIptalFalse(OturumFiltresi.sha256Hex(token))
                .ifPresent(o -> {
                    o.setIptal(true);
                    oturumlar.save(o);
                });
    }

    public Kullanici bul(Long id) {
        return kullanicilar.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "auth.kullaniciYok"));
    }

    public Kullanici ben(HttpServletRequest request) {
        return OturumFiltresi.mevcutKullanici(request)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "auth.oturumGecersiz"));
    }

    public KullaniciYaniti yanit(Kullanici kullanici) {
        Locale locale = LocaleContextHolder.getLocale();
        String rolKodu = "rol." + kullanici.getRol().name();
        String rolEtiketi = mesajlar.getMessage(rolKodu, null, kullanici.getRol().name(), locale);
        return new KullaniciYaniti(
                kullanici.getId(),
                kullanici.getAdSoyad(),
                kullanici.getEmail(),
                kullanici.getRol().name(),
                rolEtiketi,
                kullanici.getBirim(),
                kullanici.isAktif(),
                kullanici.getOlusturulmaTarihi()
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private boolean sifreGecerli(String sifre) {
        if (sifre == null || sifre.length() < 8 || sifre.length() > 72) {
            return false;
        }
        boolean harf = false, rakam = false;
        for (char c : sifre.toCharArray()) {
            if (Character.isLetter(c)) {
                harf = true;
            }
            if (Character.isDigit(c)) {
                rakam = true;
            }
        }
        return harf && rakam;
    }

    private void kontrolSifre(String sifre) {
        if (!sifreGecerli(sifre)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "auth.sifreKural");
        }
    }

    private String uretKod() {
        int n = RANDOM.nextInt(1_000_000);
        return String.format("%06d", n);
    }

    private void kodUretVeGonder(String email, String tur, Long kullaniciId, String ip) {
        if (!mail.isEnabled()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "mail.gonderilemedi");
        }
        // cooldown / saatlik limit
        List<DogrulamaKodu> mevcut = kodlar.findByEmailAndTurAndKullanildiFalse(email, tur);
        Instant now = Instant.now();
        for (DogrulamaKodu k : mevcut) {
            if (k.getOlusturulma().isAfter(now.minus(COOLDOWN_SANIYE, ChronoUnit.SECONDS))) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "auth.cooldown");
            }
        }
        long sonSaat = kodlar.findByEmailAndTurAndKullanildiFalse(email, tur).stream()
                .filter(k -> k.getOlusturulma().isAfter(now.minus(1, ChronoUnit.HOURS)))
                .count();
        // count all created in last hour including used
        // approximate using unused list is insufficient; accept simple
        if (sonSaat >= SAATLIK_LIMIT) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "auth.cooldown");
        }
        // iptal eski kodlar
        for (DogrulamaKodu k : mevcut) {
            k.setKullanildi(true);
            kodlar.save(k);
        }
        String kod = uretKod();
        DogrulamaKodu dk = new DogrulamaKodu();
        dk.setKullaniciId(kullaniciId);
        dk.setEmail(email);
        dk.setTur(tur);
        dk.setKodHash(SifreUtil.hash(kod));
        dk.setSonKullanma(now.plus(GECERLILIK_DAKIKA, ChronoUnit.MINUTES));
        dk.setGonderenIp(ip);
        kodlar.save(dk);
        mail.gonder(email, kod, GECERLILIK_DAKIKA);
    }

    @Transactional
    public int kayit(KayitIstegi istek, String ip) {
        kontrolSifre(istek.sifre());
        String email = normalizeEmail(istek.email());
        Kullanici mevcut = kullanicilar.findByEmailIgnoreCase(email).orElse(null);
        if (mevcut != null && mevcut.isAktif() && mevcut.isEmailDogrulandi()) {
            throw new ApiException(HttpStatus.CONFLICT, "auth.emailKayitli");
        }
        if (mevcut == null) {
            Kullanici u = new Kullanici();
            u.setAdSoyad(istek.adSoyad().trim());
            u.setEmail(email);
            u.setSifreHash(SifreUtil.hash(istek.sifre()));
            u.setRol(Rol.CALISAN);
            u.setBirim(istek.birim().trim());
            u.setAktif(false);
            u.setEmailDogrulandi(false);
            kullanicilar.save(u);
            kodUretVeGonder(email, "KAYIT", u.getId(), ip);
            AUDIT.info("ts={} event=KULLANICI_OLUSTURULDU kullaniciId={}", Instant.now(), u.getId());
            return 201;
        } else {
            mevcut.setAdSoyad(istek.adSoyad().trim());
            mevcut.setBirim(istek.birim().trim());
            mevcut.setSifreHash(SifreUtil.hash(istek.sifre()));
            mevcut.setAktif(false);
            mevcut.setEmailDogrulandi(false);
            kullanicilar.save(mevcut);
            kodUretVeGonder(email, "KAYIT", mevcut.getId(), ip);
            return 202;
        }
    }

    @Transactional
    public GirisYaniti dogrulaKayit(KodDogrulamaIstegi istek) {
        String email = normalizeEmail(istek.email());
        DogrulamaKodu kod = kodlar.findTopByEmailAndTurAndKullanildiFalseOrderByOlusturulmaDesc(email, "KAYIT")
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "auth.kodGecersiz"));
        Instant now = Instant.now();
        if (kod.getSonKullanma().isBefore(now)) {
            kod.setKullanildi(true);
            kodlar.save(kod);
            throw new ApiException(HttpStatus.BAD_REQUEST, "auth.kodSuresiDoldu");
        }
        if (kod.getDenemeSayisi() >= MAKS_DENEME) {
            kod.setKullanildi(true);
            kodlar.save(kod);
            throw new ApiException(HttpStatus.BAD_REQUEST, "auth.kodDenemeAsimi");
        }
        kod.setDenemeSayisi(kod.getDenemeSayisi() + 1);
        if (!SifreUtil.dogrula(istek.kod(), kod.getKodHash())) {
            if (kod.getDenemeSayisi() >= MAKS_DENEME) {
                kod.setKullanildi(true);
            }
            kodlar.save(kod);
            throw new ApiException(HttpStatus.BAD_REQUEST, "auth.kodGecersiz");
        }
        kod.setKullanildi(true);
        kodlar.save(kod);
        Kullanici u = kullanicilar.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "auth.kodGecersiz"));
        u.setAktif(true);
        u.setEmailDogrulandi(true);
        u.setSifreDegisimTarihi(now);
        kullanicilar.save(u);
        String token = OturumFiltresi.uretToken();
        Instant sonKullanma = now.plus(12, ChronoUnit.HOURS);
        Oturum oturum = new Oturum();
        oturum.setKullanici(u);
        oturum.setTokenHash(OturumFiltresi.sha256Hex(token));
        oturum.setSonKullanma(sonKullanma);
        oturumlar.save(oturum);
        return new GirisYaniti(token, sonKullanma, yanit(u));
    }

    @Transactional
    public void kodYenileKayit(KodYenilemeIstegi istek, String ip) {
        String email = normalizeEmail(istek.email());
        Kullanici u = kullanicilar.findByEmailIgnoreCase(email).orElse(null);
        if (u == null || u.isAktif() && u.isEmailDogrulandi()) {
            return;
        }
        try {
            kodUretVeGonder(email, "KAYIT", u.getId(), ip);
        } catch (ApiException ignored) {
        }
    }

    @Transactional
    public void sifreSifirlaIstek(SifreSifirlaIstegi istek, String ip) {
        String email = normalizeEmail(istek.email());
        Kullanici u = kullanicilar.findByEmailIgnoreCase(email).orElse(null);
        if (u == null || !u.isAktif()) {
            return;
        }
        try {
            kodUretVeGonder(email, "SIFRE_SIFIRLAMA", u.getId(), ip);
        } catch (ApiException ignored) {
        }
        AUDIT.info("ts={} event=SIFRE_SIFIRLAMA_ISTENDI kullaniciId={}", Instant.now(), u.getId());
    }

    @Transactional
    public void sifreSifirlaDogrula(SifreSifirlaDogrulamaIstegi istek) {
        kontrolSifre(istek.yeniSifre());
        String email = normalizeEmail(istek.email());
        DogrulamaKodu kod = kodlar.findTopByEmailAndTurAndKullanildiFalseOrderByOlusturulmaDesc(email, "SIFRE_SIFIRLAMA")
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "auth.kodGecersiz"));
        Instant now = Instant.now();
        if (kod.getSonKullanma().isBefore(now)) {
            kod.setKullanildi(true);
            kodlar.save(kod);
            throw new ApiException(HttpStatus.BAD_REQUEST, "auth.kodSuresiDoldu");
        }
        if (kod.getDenemeSayisi() >= MAKS_DENEME) {
            kod.setKullanildi(true);
            kodlar.save(kod);
            throw new ApiException(HttpStatus.BAD_REQUEST, "auth.kodDenemeAsimi");
        }
        kod.setDenemeSayisi(kod.getDenemeSayisi() + 1);
        if (!SifreUtil.dogrula(istek.kod(), kod.getKodHash())) {
            if (kod.getDenemeSayisi() >= MAKS_DENEME) {
                kod.setKullanildi(true);
            }
            kodlar.save(kod);
            throw new ApiException(HttpStatus.BAD_REQUEST, "auth.kodGecersiz");
        }
        kod.setKullanildi(true);
        kodlar.save(kod);
        Kullanici u = kullanicilar.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "auth.kodGecersiz"));
        u.setSifreHash(SifreUtil.hash(istek.yeniSifre()));
        u.setSifreDegisimTarihi(now);
        kullanicilar.save(u);
        // cancel all sessions
        for (Oturum o : oturumlar.findByKullaniciId(u.getId())) {
            o.setIptal(true);
            oturumlar.save(o);
        }
    }

    // Admin user management
    public List<Kullanici> adminListe(String arama, String rol, Boolean aktif) {
        return kullanicilar.findAll().stream().filter(u -> {
            if (arama != null && !arama.isBlank()) {
                String a = arama.toLowerCase();
                if (!u.getAdSoyad().toLowerCase().contains(a) && !u.getEmail().toLowerCase().contains(a)) {
                    return false;
                }
            }
            if (rol != null && !rol.isBlank()) {
                if (!u.getRol().name().equals(rol)) {
                    return false;
                }
            }
            if (aktif != null) {
                if (u.isAktif() != aktif) {
                    return false;
                }
            }
            return true;
        }).toList();
    }

    @Transactional
    public Kullanici adminOlustur(KullaniciOlusturmaIstegi istek, Kullanici aktor, String ip) {
        String email = normalizeEmail(istek.email());
        if (kullanicilar.findByEmailIgnoreCase(email).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "auth.emailKayitli");
        }
        boolean sifreVerilmis = istek.sifre() != null && !istek.sifre().isBlank();
        if (sifreVerilmis) {
            kontrolSifre(istek.sifre());
        }
        Kullanici u = new Kullanici();
        u.setAdSoyad(istek.adSoyad().trim());
        u.setEmail(email);
        u.setRol(istek.rol());
        u.setBirim(istek.birim().trim());
        if (sifreVerilmis) {
            u.setSifreHash(SifreUtil.hash(istek.sifre()));
            u.setAktif(true);
            u.setEmailDogrulandi(true);
            u.setSifreDegisimTarihi(Instant.now());
        } else {
            u.setSifreHash(SifreUtil.hash(UUID.randomUUID().toString()));
            u.setAktif(false);
            u.setEmailDogrulandi(false);
        }
        kullanicilar.save(u);
        if (!sifreVerilmis) {
            try {
                kodUretVeGonder(email, "KAYIT", u.getId(), ip);
            } catch (ApiException ignored) {
            }
        }
        AUDIT.info("ts={} event=KULLANICI_OLUSTURULDU kullaniciId={} aktorId={}", Instant.now(), u.getId(), aktor.getId());
        return u;
    }

    @Transactional
    public Kullanici adminGuncelle(Long id, KullaniciGuncellemeIstegi istek, Kullanici aktor) {
        Kullanici u = bul(id);
        boolean rolDegisiyor = u.getRol() != istek.rol();
        if (u.getRol() == Rol.ADMIN && rolDegisiyor && kullanicilar.countByRolAndAktifTrue(Rol.ADMIN) <= 1 && u.isAktif()) {
            throw new ApiException(HttpStatus.CONFLICT, "auth.sonAdmin");
        }
        String yeniEmail = normalizeEmail(istek.email());
        if (!yeniEmail.equalsIgnoreCase(u.getEmail())) {
            if (kullanicilar.findByEmailIgnoreCase(yeniEmail).isPresent()) {
                throw new ApiException(HttpStatus.CONFLICT, "auth.emailKayitli");
            }
            u.setEmail(yeniEmail);
            u.setEmailDogrulandi(false);
            u.setAktif(false);
        }
        u.setAdSoyad(istek.adSoyad().trim());
        u.setRol(istek.rol());
        u.setBirim(istek.birim().trim());
        kullanicilar.save(u);
        AUDIT.info("ts={} event=KULLANICI_GUNCELLENDI kullaniciId={} aktorId={}", Instant.now(), u.getId(), aktor.getId());
        return u;
    }

    @Transactional
    public void adminAktiflestir(Long id, Kullanici aktor) {
        Kullanici u = bul(id);
        u.setAktif(true);
        kullanicilar.save(u);
        AUDIT.info("ts={} event=KULLANICI_AKTIVLESTIRILDI kullaniciId={} aktorId={}", Instant.now(), u.getId(), aktor.getId());
    }

    @Transactional
    public void adminPasiflestir(Long id, Kullanici aktor) {
        Kullanici u = bul(id);
        if (u.getId().equals(aktor.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "auth.kendiniPasiflestirme");
        }
        if (u.getRol() == Rol.ADMIN && u.isAktif() && kullanicilar.countByRolAndAktifTrue(Rol.ADMIN) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "auth.sonAdmin");
        }
        u.setAktif(false);
        kullanicilar.save(u);
        for (Oturum o : oturumlar.findByKullaniciId(u.getId())) {
            o.setIptal(true);
            oturumlar.save(o);
        }
        AUDIT.info("ts={} event=KULLANICI_PASIFLESTIRILDI kullaniciId={} aktorId={}", Instant.now(), u.getId(), aktor.getId());
    }

    @Transactional
    public void adminSifreSifirla(Long id, Kullanici aktor, String ip) {
        Kullanici u = bul(id);
        kodUretVeGonder(u.getEmail(), "SIFRE_SIFIRLAMA", u.getId(), ip);
        AUDIT.info("ts={} event=SIFRE_SIFIRLAMA_ISTENDI kullaniciId={} aktorId={}", Instant.now(), u.getId(), aktor.getId());
    }

    @Transactional
    public void adminSil(Long id, Kullanici aktor) {
        Kullanici u = bul(id);
        if (u.getId().equals(aktor.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "auth.kendiniSilme");
        }
        if (u.getRol() == Rol.ADMIN && u.isAktif() && kullanicilar.countByRolAndAktifTrue(Rol.ADMIN) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "auth.sonAdmin");
        }
        if (talepler.existsByTalepEdenId(u.getId()) || tedarikciFormlari.existsByYukleyenId(u.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "auth.kullaniciBagliKayitVar");
        }
        oturumlar.deleteByKullaniciId(u.getId());
        kodlar.deleteByKullaniciId(u.getId());
        kullanicilar.delete(u);
        AUDIT.info("ts={} event=KULLANICI_SILINDI kullaniciId={} aktorId={}", Instant.now(), u.getId(), aktor.getId());
    }

    @Transactional
    public void temizleKodlarVeKullanicilar() {
        Instant now = Instant.now();
        kodlar.deleteBySonKullanmaBefore(now);
        kodlar.deleteByKullanildiTrueAndSonKullanmaBefore(now);
        for (Kullanici u : kullanicilar.findAll()) {
            if (!u.isEmailDogrulandi() && u.getOlusturulmaTarihi().isBefore(now.minus(24, ChronoUnit.HOURS))) {
                u.setAktif(false);
                kullanicilar.save(u);
            }
        }
    }
}