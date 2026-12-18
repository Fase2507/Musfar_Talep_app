package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.DogrulamaKodu;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Oturum;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.dto.GirisIstegi;
import com.musfar.talep.dto.KayitIstegi;
import com.musfar.talep.dto.KodDogrulamaIstegi;
import com.musfar.talep.dto.KullaniciOlusturmaIstegi;
import com.musfar.talep.dto.SifreSifirlaDogrulamaIstegi;
import com.musfar.talep.dto.SifreSifirlaIstegi;
import com.musfar.talep.repo.DogrulamaKoduRepository;
import com.musfar.talep.repo.KullaniciRepository;
import com.musfar.talep.repo.OturumRepository;
import com.musfar.talep.repo.TalepRepository;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KimlikKayitTest {

    private static final String EPOSTA = "test-kayit@musfar.local";
    private static final String SIFRE = "Deneme1234";
    private static final String YENI_SIFRE = "YeniParola9x";
    private static final Session MAIL_OTURUMU = Session.getInstance(new Properties());
    private static final Pattern KOD_KALIBI = Pattern.compile("\\d{6}");

    @Mock
    private KullaniciRepository kullanicilar;
    @Mock
    private OturumRepository oturumlar;
    @Mock
    private DogrulamaKoduRepository kodlar;
    @Mock
    private TalepRepository talepler;
    @Mock
    private TalepTedarikciFormuRepository tedarikciFormlari;
    @Mock
    private MessageSource mesajlar;
    @Mock
    private JavaMailSender mailSender;

    private KimlikService kimlik;

    @BeforeEach
    void kur() {
        lenient().when(mesajlar.getMessage(anyString(), any(), any(), any()))
                .thenAnswer(cagri -> cagri.getArgument(2));
        MailGonderici mail = new MailGonderici(mailSender, mesajlar, "test@musfar.local", true);
        kimlik = new KimlikService(kullanicilar, oturumlar, kodlar, talepler, tedarikciFormlari, mesajlar, mail);
    }

    private void mailVeKodAltyapisi() {
        when(kodlar.findByEmailAndTurAndKullanildiFalse(anyString(), anyString()))
                .thenReturn(List.of());
        when(kodlar.save(any(DogrulamaKodu.class)))
                .thenAnswer(cagri -> cagri.getArgument(0));
        when(mailSender.createMimeMessage())
                .thenReturn(new MimeMessage(MAIL_OTURUMU));
    }

    private String mailGovdesindekiKod() throws Exception {
        ArgumentCaptor<MimeMessage> mesajCaptor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(mesajCaptor.capture());
        Object icerik = mesajCaptor.getValue().getContent();
        String metin;
        if (icerik instanceof MimeMultipart coklu) {
            StringBuilder birlesik = new StringBuilder();
            for (int i = 0; i < coklu.getCount(); i++) {
                birlesik.append(coklu.getBodyPart(i).getContent().toString());
            }
            metin = birlesik.toString();
        } else {
            metin = icerik == null ? "" : icerik.toString();
        }
        Matcher eslesen = KOD_KALIBI.matcher(metin);
        assertTrue(eslesen.find(), "Mail gövdesinde 6 haneli kod yok");
        return eslesen.group();
    }

    private void kullaniciKaydiStubla() {
        when(kullanicilar.save(any(Kullanici.class))).thenAnswer(cagri -> {
            Kullanici u = cagri.getArgument(0);
            u.setId(42L);
            return u;
        });
    }

    private DogrulamaKodu kaydedilenKoduAl() {
        ArgumentCaptor<DogrulamaKodu> kodCaptor = ArgumentCaptor.forClass(DogrulamaKodu.class);
        verify(kodlar).save(kodCaptor.capture());
        return kodCaptor.getValue();
    }

    @Test
    void kayitKodDogrulamaOtomatikGiris() throws Exception {
        kullaniciKaydiStubla();
        mailVeKodAltyapisi();
        assertEquals(201, kimlik.kayit(new KayitIstegi("Test Kullanici", EPOSTA, SIFRE, "IT"), "127.0.0.1"));

        String kod = mailGovdesindekiKod();
        DogrulamaKodu kaydedilenKod = kaydedilenKoduAl();
        assertEquals("KAYIT", kaydedilenKod.getTur());
        assertTrue(SifreUtil.dogrula(kod, kaydedilenKod.getKodHash()));
        kaydedilenKod.setSonKullanma(Instant.now().plus(5, ChronoUnit.MINUTES));
        when(kodlar.findTopByEmailAndTurAndKullanildiFalseOrderByOlusturulmaDesc(EPOSTA, "KAYIT"))
                .thenReturn(Optional.of(kaydedilenKod));

        Kullanici yeniKullanici = new Kullanici();
        yeniKullanici.setId(42L);
        yeniKullanici.setAdSoyad("Test Kullanici");
        yeniKullanici.setEmail(EPOSTA);
        yeniKullanici.setSifreHash(SifreUtil.hash(SIFRE));
        yeniKullanici.setRol(Rol.CALISAN);
        yeniKullanici.setBirim("IT");
        yeniKullanici.setAktif(false);
        yeniKullanici.setEmailDogrulandi(false);
        when(kullanicilar.findByEmailIgnoreCase(EPOSTA)).thenReturn(Optional.of(yeniKullanici));

        KimlikService.GirisYaniti yanit = kimlik.dogrulaKayit(new KodDogrulamaIstegi(EPOSTA, kod));

        assertNotNull(yanit.token());
        assertNotNull(yanit.sonKullanma());
        assertEquals(EPOSTA, yanit.kullanici().email());
        assertTrue(yeniKullanici.isAktif());
        assertTrue(yeniKullanici.isEmailDogrulandi());
        assertNotNull(yeniKullanici.getSifreDegisimTarihi());
        assertTrue(kaydedilenKod.isKullanildi());
    }

    @Test
    void aktifKullaniciIleKayitCakisma409Doner() {
        Kullanici mevcut = new Kullanici();
        mevcut.setId(1L);
        mevcut.setEmail(EPOSTA);
        mevcut.setAktif(true);
        mevcut.setEmailDogrulandi(true);
        when(kullanicilar.findByEmailIgnoreCase(EPOSTA)).thenReturn(Optional.of(mevcut));

        ApiException hata = assertThrows(ApiException.class, () -> kimlik.kayit(
                new KayitIstegi("Test Kullanici", EPOSTA, SIFRE, "IT"), "127.0.0.1"));
        assertEquals(HttpStatus.CONFLICT, hata.getDurum());
        assertEquals("auth.emailKayitli", hata.getHataKodu());
        verifyNoInteractions(mailSender);
    }

    @Test
    void yanlisKod400VeDenemeSayisiArtar() throws Exception {
        kullaniciKaydiStubla();
        mailVeKodAltyapisi();
        kimlik.kayit(new KayitIstegi("Test Kullanici", EPOSTA, SIFRE, "IT"), "127.0.0.1");
        String kod = mailGovdesindekiKod();
        DogrulamaKodu kaydedilenKod = kaydedilenKoduAl();
        kaydedilenKod.setSonKullanma(Instant.now().plus(5, ChronoUnit.MINUTES));
        when(kodlar.findTopByEmailAndTurAndKullanildiFalseOrderByOlusturulmaDesc(EPOSTA, "KAYIT"))
                .thenReturn(Optional.of(kaydedilenKod));

        String yanlisKod = "000000".equals(kod) ? "999999" : "000000";
        ApiException hata = assertThrows(ApiException.class, () -> kimlik.dogrulaKayit(
                new KodDogrulamaIstegi(EPOSTA, yanlisKod)));
        assertEquals(HttpStatus.BAD_REQUEST, hata.getDurum());
        assertEquals("auth.kodGecersiz", hata.getHataKodu());
        assertEquals(1, kaydedilenKod.getDenemeSayisi());
        assertFalse(kaydedilenKod.isKullanildi());
    }

    @Test
    void mailKapaliKayit502Doner() {
        MailGonderici kapaliMail = new MailGonderici(mailSender, mesajlar, "test@musfar.local", false);
        KimlikService kapaliServis = new KimlikService(
                kullanicilar, oturumlar, kodlar, talepler, tedarikciFormlari, mesajlar, kapaliMail);
        when(kullanicilar.findByEmailIgnoreCase(EPOSTA)).thenReturn(Optional.empty());

        ApiException hata = assertThrows(ApiException.class, () -> kapaliServis.kayit(
                new KayitIstegi("Test Kullanici", EPOSTA, SIFRE, "IT"), "127.0.0.1"));
        assertEquals(HttpStatus.BAD_GATEWAY, hata.getDurum());
        assertEquals("mail.gonderilemedi", hata.getHataKodu());
    }

    @Test
    void pasifKullaniciGirisYapamaz() {
        Kullanici pasif = new Kullanici();
        pasif.setId(9L);
        pasif.setEmail(EPOSTA);
        pasif.setSifreHash(SifreUtil.hash(SIFRE));
        pasif.setAktif(false);
        pasif.setEmailDogrulandi(true);
        when(kullanicilar.findByEmailIgnoreCase(EPOSTA)).thenReturn(Optional.of(pasif));

        ApiException hata = assertThrows(ApiException.class, () -> kimlik.girisYap(
                new GirisIstegi(EPOSTA, SIFRE), "127.0.0.1", "test-agent"));
        assertEquals(HttpStatus.FORBIDDEN, hata.getDurum());
        assertEquals("auth.hesapPasif", hata.getHataKodu());
    }

    @Test
    void sifreSifirlamadaKodYeniSifreVeGiris() throws Exception {
        Kullanici u = new Kullanici();
        u.setId(7L);
        u.setEmail(EPOSTA);
        u.setAdSoyad("Test Kullanici");
        u.setSifreHash(SifreUtil.hash(SIFRE));
        u.setRol(Rol.CALISAN);
        u.setBirim("IT");
        u.setAktif(true);
        u.setEmailDogrulandi(true);
        when(kullanicilar.findByEmailIgnoreCase(EPOSTA)).thenReturn(Optional.of(u));
        mailVeKodAltyapisi();

        kimlik.sifreSifirlaIstek(new SifreSifirlaIstegi(EPOSTA), "127.0.0.1");
        String kod = mailGovdesindekiKod();
        DogrulamaKodu kaydedilenKod = kaydedilenKoduAl();
        assertEquals("SIFRE_SIFIRLAMA", kaydedilenKod.getTur());
        assertTrue(SifreUtil.dogrula(kod, kaydedilenKod.getKodHash()));
        when(kodlar.findTopByEmailAndTurAndKullanildiFalseOrderByOlusturulmaDesc(EPOSTA, "SIFRE_SIFIRLAMA"))
                .thenReturn(Optional.of(kaydedilenKod));

        Oturum aktifOturum = new Oturum();
        aktifOturum.setId(3L);
        aktifOturum.setKullanici(u);
        when(oturumlar.findByKullaniciId(7L)).thenReturn(List.of(aktifOturum));
        when(oturumlar.save(any(Oturum.class))).thenAnswer(cagri -> cagri.getArgument(0));

        kimlik.sifreSifirlaDogrula(new SifreSifirlaDogrulamaIstegi(EPOSTA, kod, YENI_SIFRE));
        assertTrue(aktifOturum.isIptal());
        assertNotEquals(SifreUtil.hash(SIFRE), u.getSifreHash());
        assertTrue(SifreUtil.dogrula(YENI_SIFRE, u.getSifreHash()));

        KimlikService.GirisYaniti yanit = kimlik.girisYap(
                new GirisIstegi(EPOSTA, YENI_SIFRE), "127.0.0.1", "test-agent");
        assertNotNull(yanit.token());
        assertEquals(EPOSTA, yanit.kullanici().email());
    }

    @Test
    void adminSifreIleKullaniciOlustururHesapHazir() {
        when(kullanicilar.findByEmailIgnoreCase(EPOSTA)).thenReturn(Optional.empty());
        when(kullanicilar.save(any(Kullanici.class))).thenAnswer(cagri -> cagri.getArgument(0));
        Kullanici aktor = new Kullanici();
        aktor.setId(8L);
        aktor.setRol(Rol.ADMIN);

        Kullanici u = kimlik.adminOlustur(new KullaniciOlusturmaIstegi(
                "Davetli", EPOSTA, Rol.CALISAN, "IT", SIFRE), aktor, "127.0.0.1");

        assertTrue(u.isAktif());
        assertTrue(u.isEmailDogrulandi());
        assertTrue(SifreUtil.dogrula(SIFRE, u.getSifreHash()));
        assertNotNull(u.getSifreDegisimTarihi());
        verifyNoInteractions(mailSender);
    }

    @Test
    void adminSifresizKullaniciDavetKoduGonderir() throws Exception {
        when(kullanicilar.findByEmailIgnoreCase(EPOSTA)).thenReturn(Optional.empty());
        when(kullanicilar.save(any(Kullanici.class))).thenAnswer(cagri -> cagri.getArgument(0));
        mailVeKodAltyapisi();
        Kullanici aktor = new Kullanici();
        aktor.setId(8L);
        aktor.setRol(Rol.ADMIN);

        Kullanici u = kimlik.adminOlustur(new KullaniciOlusturmaIstegi(
                "Davetli", EPOSTA, Rol.CALISAN, "IT", null), aktor, "127.0.0.1");

        assertFalse(u.isAktif());
        assertFalse(u.isEmailDogrulandi());
        DogrulamaKodu kaydedilenKod = kaydedilenKoduAl();
        assertEquals("KAYIT", kaydedilenKod.getTur());
        assertFalse(kaydedilenKod.getKodHash().isBlank());
        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void sureDolmusKod400VeIptal() throws Exception {
        kullaniciKaydiStubla();
        mailVeKodAltyapisi();
        kimlik.kayit(new KayitIstegi("Test Kullanici", EPOSTA, SIFRE, "IT"), "127.0.0.1");
        String kod = mailGovdesindekiKod();
        DogrulamaKodu kaydedilenKod = kaydedilenKoduAl();
        kaydedilenKod.setSonKullanma(Instant.now().minus(1, ChronoUnit.MINUTES));
        when(kodlar.findTopByEmailAndTurAndKullanildiFalseOrderByOlusturulmaDesc(EPOSTA, "KAYIT"))
                .thenReturn(Optional.of(kaydedilenKod));

        ApiException hata = assertThrows(ApiException.class, () -> kimlik.dogrulaKayit(
                new KodDogrulamaIstegi(EPOSTA, kod)));
        assertEquals(HttpStatus.BAD_REQUEST, hata.getDurum());
        assertEquals("auth.kodSuresiDoldu", hata.getHataKodu());
        assertTrue(kaydedilenKod.isKullanildi());
    }

    @Test
    void besYanlisDenemedeKodIptalEdilir() throws Exception {
        kullaniciKaydiStubla();
        mailVeKodAltyapisi();
        kimlik.kayit(new KayitIstegi("Test Kullanici", EPOSTA, SIFRE, "IT"), "127.0.0.1");
        String kod = mailGovdesindekiKod();
        DogrulamaKodu kaydedilenKod = kaydedilenKoduAl();
        kaydedilenKod.setSonKullanma(Instant.now().plus(5, ChronoUnit.MINUTES));
        when(kodlar.findTopByEmailAndTurAndKullanildiFalseOrderByOlusturulmaDesc(EPOSTA, "KAYIT"))
                .thenReturn(Optional.of(kaydedilenKod));
        String yanlisKod = "000000".equals(kod) ? "999999" : "000000";

        for (int i = 0; i < 5; i++) {
            ApiException hata = assertThrows(ApiException.class, () -> kimlik.dogrulaKayit(
                    new KodDogrulamaIstegi(EPOSTA, yanlisKod)));
            assertEquals(HttpStatus.BAD_REQUEST, hata.getDurum());
            assertEquals("auth.kodGecersiz", hata.getHataKodu());
        }
        assertTrue(kaydedilenKod.isKullanildi());

        ApiException asim = assertThrows(ApiException.class, () -> kimlik.dogrulaKayit(
                new KodDogrulamaIstegi(EPOSTA, kod)));
        assertEquals(HttpStatus.BAD_REQUEST, asim.getDurum());
        assertEquals("auth.kodDenemeAsimi", asim.getHataKodu());
    }

    @Test
    void ayniKodIkinciKullanilamaz() throws Exception {
        kullaniciKaydiStubla();
        mailVeKodAltyapisi();
        kimlik.kayit(new KayitIstegi("Test Kullanici", EPOSTA, SIFRE, "IT"), "127.0.0.1");
        String kod = mailGovdesindekiKod();
        DogrulamaKodu kaydedilenKod = kaydedilenKoduAl();
        kaydedilenKod.setSonKullanma(Instant.now().plus(5, ChronoUnit.MINUTES));
        when(kodlar.findTopByEmailAndTurAndKullanildiFalseOrderByOlusturulmaDesc(EPOSTA, "KAYIT"))
                .thenReturn(Optional.of(kaydedilenKod));

        Kullanici yeniKullanici = new Kullanici();
        yeniKullanici.setId(42L);
        yeniKullanici.setEmail(EPOSTA);
        yeniKullanici.setSifreHash(SifreUtil.hash(SIFRE));
        yeniKullanici.setRol(Rol.CALISAN);
        yeniKullanici.setAktif(false);
        yeniKullanici.setEmailDogrulandi(false);
        when(kullanicilar.findByEmailIgnoreCase(EPOSTA)).thenReturn(Optional.of(yeniKullanici));

        kimlik.dogrulaKayit(new KodDogrulamaIstegi(EPOSTA, kod));
        assertTrue(kaydedilenKod.isKullanildi());
        assertTrue(yeniKullanici.isAktif());

        when(kodlar.findTopByEmailAndTurAndKullanildiFalseOrderByOlusturulmaDesc(EPOSTA, "KAYIT"))
                .thenReturn(Optional.empty());
        ApiException hata = assertThrows(ApiException.class, () -> kimlik.dogrulaKayit(
                new KodDogrulamaIstegi(EPOSTA, kod)));
        assertEquals(HttpStatus.BAD_REQUEST, hata.getDurum());
        assertEquals("auth.kodGecersiz", hata.getHataKodu());
    }

    @Test
    void kodYenilemeCooldown429() throws Exception {
        kullaniciKaydiStubla();
        mailVeKodAltyapisi();
        assertEquals(201, kimlik.kayit(new KayitIstegi("Test Kullanici", EPOSTA, SIFRE, "IT"), "127.0.0.1"));
        String kod = mailGovdesindekiKod();
        DogrulamaKodu onceki = kaydedilenKoduAl();
        onceki.setOlusturulma(Instant.now());
        when(kodlar.findByEmailAndTurAndKullanildiFalse(EPOSTA, "KAYIT")).thenReturn(List.of(onceki));

        Kullanici pasif = new Kullanici();
        pasif.setId(42L);
        pasif.setEmail(EPOSTA);
        pasif.setSifreHash(SifreUtil.hash(SIFRE));
        pasif.setRol(Rol.CALISAN);
        pasif.setAktif(false);
        pasif.setEmailDogrulandi(false);
        when(kullanicilar.findByEmailIgnoreCase(EPOSTA)).thenReturn(Optional.of(pasif));

        ApiException hata = assertThrows(ApiException.class, () -> kimlik.kayit(
                new KayitIstegi("Test Kullanici", EPOSTA, SIFRE, "IT"), "127.0.0.1"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, hata.getDurum());
        assertEquals("auth.cooldown", hata.getHataKodu());
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    @Test
    void adminZayifSifre400Doner() {
        when(kullanicilar.findByEmailIgnoreCase(EPOSTA)).thenReturn(Optional.empty());
        Kullanici aktor = new Kullanici();
        aktor.setId(8L);
        aktor.setRol(Rol.ADMIN);

        ApiException hata = assertThrows(ApiException.class, () -> kimlik.adminOlustur(
                new KullaniciOlusturmaIstegi("Davetli", EPOSTA, Rol.CALISAN, "IT", "123"),
                aktor, "127.0.0.1"));
        assertEquals(HttpStatus.BAD_REQUEST, hata.getDurum());
        assertEquals("auth.sifreKural", hata.getHataKodu());
        verifyNoInteractions(mailSender);
    }
}
