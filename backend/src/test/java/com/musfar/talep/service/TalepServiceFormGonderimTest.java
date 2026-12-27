package com.musfar.talep.service;

import com.musfar.talep.audit.TalepOlayi;
import com.musfar.talep.audit.TalepOlayTuru;
import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.AmirFormDurumu;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import com.musfar.talep.domain.SatinAlmaFormuDurumu;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.domain.TalepTedarikci;
import com.musfar.talep.domain.TalepTedarikciFormu;
import com.musfar.talep.domain.Tedarikci;
import com.musfar.talep.dto.AmirFormKararIstegi;
import com.musfar.talep.dto.TedarikciFormGonderimDto;
import com.musfar.talep.repo.TalepFkfSofBelgesiRepository;
import com.musfar.talep.repo.TalepRepository;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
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
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TalepServiceFormGonderimTest {

    private static final Session MAIL_OTURUMU = Session.getInstance(new Properties());

    @Mock
    private TalepRepository talepler;
    @Mock
    private KimlikService kimlikServisi;
    @Mock
    private DosyaDeposu dosyaDeposu;
    @Mock
    private org.springframework.context.ApplicationEventPublisher olayYayinlayici;
    @Mock
    private MessageSource mesajlar;
    @Mock
    private TedarikciRepository tedarikciler;
    @Mock
    private TalepTedarikciRepository talepTedarikciler;
    @Mock
    private TalepTedarikciFormuRepository formKayitlari;
    @Mock
    private TalepFkfSofBelgesiRepository fkfSofBelgeleri;
    @Mock
    private JavaMailSender mailSender;

    private TedarikciSurecServisi talepServisi;
    private TalepYetkiYardimcisi yardimci;
    private TalepMapper mapper;

    private Kullanici satinAlma;
    private Talep talep;
    private TalepTedarikci iliski1;
    private TalepTedarikci iliski2;
    private Tedarikci tedarikci1;
    private Tedarikci tedarikci2;

    @BeforeEach
    void kur() {
        lenient().when(mesajlar.getMessage(anyString(), any(), any(), any()))
                .thenAnswer(cagri -> cagri.getArgument(2));
        lenient().when(talepTedarikciler.saveAndFlush(any(TalepTedarikci.class)))
                .thenAnswer(cagri -> cagri.getArgument(0));
        lenient().when(formKayitlari.saveAndFlush(any(TalepTedarikciFormu.class)))
                .thenAnswer(cagri -> cagri.getArgument(0));
        MailGonderici mail = new MailGonderici(mailSender, mesajlar, "form@musfar.local", true);
        yardimci = new TalepYetkiYardimcisi(talepler, mesajlar);
        mapper = new TalepMapper(tedarikciler, talepTedarikciler, formKayitlari, yardimci);
        talepServisi = new TedarikciSurecServisi(talepler, kimlikServisi, dosyaDeposu, olayYayinlayici,
                mesajlar, tedarikciler, talepTedarikciler, formKayitlari, fkfSofBelgeleri, mail,
                mock(FkfSofServisi.class), yardimci, mapper);

        satinAlma = kullanici(6L, Rol.SATIN_ALMA, "Zeynep Kaya", "Satın Alma");
        talep = new Talep();
        talep.setId(1L);
        talep.setBaslik("Ofis malzemesi");
        talep.setBirim("İdari İşler");
        talep.setDurum(Durum.ONAYLANDI);

        tedarikci1 = tedarikci(10L, "fthsvr2026", "fthsvr2026@gmail.com");
        tedarikci2 = tedarikci(11L, "fase2507", "fase2507@gmail.com");

        iliski1 = iliski(100L, 1L, 10L);
        iliski2 = iliski(101L, 1L, 11L);
    }

    @Test
    void herTedarikciyeAyriAyriEpostaPdfEkiyleGider() throws Exception {
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        when(tedarikciler.findById(10L)).thenReturn(Optional.of(tedarikci1));
        when(tedarikciler.findById(11L)).thenReturn(Optional.of(tedarikci2));
        when(talepTedarikciler.findByTalepIdAndTedarikciId(1L, 10L)).thenReturn(Optional.of(iliski1));
        when(talepTedarikciler.findByTalepIdAndTedarikciId(1L, 11L)).thenReturn(Optional.of(iliski2));
        when(mailSender.createMimeMessage()).thenAnswer(cagri -> new MimeMessage(MAIL_OTURUMU));

        List<TedarikciFormGonderimDto> sonuclar = List.of(
                talepServisi.satinalmaFormuGonder(1L, 6L, 10L, "Ofis malzemesi", "deneme-1", null),
                talepServisi.satinalmaFormuGonder(1L, 6L, 11L, "Ofis malzemesi", "deneme-2", null));

        ArgumentCaptor<MimeMessage> mesajYakala = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(2)).send(mesajYakala.capture());
        List<MimeMessage> gidenler = mesajYakala.getAllValues();
        assertEquals("fthsvr2026@gmail.com", gidenler.get(0).getAllRecipients()[0].toString());
        assertEquals("fase2507@gmail.com", gidenler.get(1).getAllRecipients()[0].toString());
        for (MimeMessage mesaj : gidenler) {
            assertTrue(mesaj.getSubject().contains("Ofis malzemesi"));
            assertTrue(mesaj.getContent() instanceof MimeMultipart);
            MimeMultipart parcalar = (MimeMultipart) mesaj.getContent();
            assertTrue(parcalar.getCount() >= 2);
            boolean ekVar = false;
            for (int i = 0; i < parcalar.getCount(); i++) {
                if ("attachment".equalsIgnoreCase(parcalar.getBodyPart(i).getDisposition())) {
                    ekVar = true;
                    assertEquals("Musfar-Fiyat-Teklif-Formu.xlsx", parcalar.getBodyPart(i).getFileName());
                }
            }
            assertTrue(ekVar);
        }

        assertTrue(sonuclar.get(0).gonderildiMi());
        assertTrue(sonuclar.get(1).gonderildiMi());
        assertNull(sonuclar.get(0).hataMesaji());
        assertTrue(iliski1.isFormGonderildiMi());
        assertNotNull(iliski1.getFormGonderimTarihi());
        assertNull(iliski1.getFormHataMesaji());
        assertTrue(iliski2.isFormGonderildiMi());

        ArgumentCaptor<TalepOlayi> olayYakala = ArgumentCaptor.forClass(TalepOlayi.class);
        verify(olayYayinlayici, times(2)).publishEvent(olayYakala.capture());
        List<TalepOlayi> olaylar = olayYakala.getAllValues();
        assertEquals(TalepOlayTuru.TEDARIKCI_FORMU_GONDERILDI, olaylar.get(0).tur());
        assertEquals("OK:10:sistem:fiyat-talep-formu.xlsx", olaylar.get(0).ayrinti());
        assertEquals(TalepOlayTuru.TEDARIKCI_FORMU_GONDERILDI, olaylar.get(1).tur());
        assertEquals("OK:11:sistem:fiyat-talep-formu.xlsx", olaylar.get(1).ayrinti());
    }

    @Test
    void mailKapaliykenGonderimSimulasyonOlarakIsaretlenir() {
        MailGonderici kapaliMail = new MailGonderici(mailSender, mesajlar, "form@musfar.local", false);
        TedarikciSurecServisi servisKapali = new TedarikciSurecServisi(talepler, kimlikServisi, dosyaDeposu, olayYayinlayici,
                mesajlar, tedarikciler, talepTedarikciler, formKayitlari, fkfSofBelgeleri, kapaliMail,
                mock(FkfSofServisi.class), yardimci, mapper);
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        when(tedarikciler.findById(10L)).thenReturn(Optional.of(tedarikci1));
        when(talepTedarikciler.findByTalepIdAndTedarikciId(1L, 10L)).thenReturn(Optional.of(iliski1));

        List<TedarikciFormGonderimDto> sonuclar = List.of(
                servisKapali.satinalmaFormuGonder(1L, 6L, 10L, "Ofis malzemesi", "deneme-1", null));

        assertTrue(sonuclar.get(0).gonderildiMi());
        assertTrue(sonuclar.get(0).simulasyon());
        assertNotNull(sonuclar.get(0).gonderimTarihi());
        assertNull(sonuclar.get(0).hataMesaji());
        assertTrue(iliski1.isFormGonderildiMi());
        assertNotNull(iliski1.getFormGonderimTarihi());
        assertNull(iliski1.getFormHataMesaji());
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void mailHatasiGonderimKaydinaYazilir() {
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        when(tedarikciler.findById(10L)).thenReturn(Optional.of(tedarikci1));
        when(talepTedarikciler.findByTalepIdAndTedarikciId(1L, 10L)).thenReturn(Optional.of(iliski1));
        when(mailSender.createMimeMessage()).thenAnswer(cagri -> new MimeMessage(MAIL_OTURUMU));
        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("smtp kapali"))
                .when(mailSender).send(any(MimeMessage.class));

        List<TedarikciFormGonderimDto> sonuclar = List.of(
                talepServisi.satinalmaFormuGonder(1L, 6L, 10L, "Ofis malzemesi", "deneme-1", null));

        assertFalse(sonuclar.get(0).gonderildiMi());
        assertNotNull(sonuclar.get(0).hataMesaji());
        assertFalse(iliski1.isFormGonderildiMi());
        assertNull(iliski1.getFormGonderimTarihi());
        assertNotNull(iliski1.getFormHataMesaji());

        ArgumentCaptor<TalepOlayi> olayYakala = ArgumentCaptor.forClass(TalepOlayi.class);
        verify(olayYayinlayici).publishEvent(olayYakala.capture());
        assertEquals(TalepOlayTuru.TEDARIKCI_FORMU_GONDERILDI, olayYakala.getValue().tur());
        assertEquals("HATA:10:sistem:fiyat-talep-formu.xlsx", olayYakala.getValue().ayrinti());
    }

    @Test
    void ePostasiOlmayanTedarikciyeGonderimHatayaDuser() {
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        Tedarikci ePostasiz = tedarikci(12L, "epostasiz", null);
        when(tedarikciler.findById(12L)).thenReturn(Optional.of(ePostasiz));
        when(talepTedarikciler.findByTalepIdAndTedarikciId(1L, 12L))
                .thenReturn(Optional.of(iliski(102L, 1L, 12L)));

        List<TedarikciFormGonderimDto> sonuclar = List.of(
                talepServisi.satinalmaFormuGonder(1L, 6L, 12L, "Ofis malzemesi", "deneme-1", null));

        assertFalse(sonuclar.get(0).gonderildiMi());
        assertNotNull(sonuclar.get(0).hataMesaji());
        assertFalse(sonuclar.get(0).hataMesaji().isBlank());
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void talebeBagliOlmayanTedarikciIse400Doner() {
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        when(tedarikciler.findById(10L)).thenReturn(Optional.of(tedarikci1));
        when(talepTedarikciler.findByTalepIdAndTedarikciId(1L, 10L)).thenReturn(Optional.empty());

        ApiException hata = assertThrows(ApiException.class,
                () -> talepServisi.satinalmaFormuGonder(1L, 6L, 10L, "Ofis malzemesi", "deneme-1", null));

        assertEquals(HttpStatus.BAD_REQUEST, hata.getDurum());
        assertEquals("talep.tedarikciTalebeBagliDegil", hata.getHataKodu());
    }

    @Test
    void gelenFormYuklemeKaydiOlusturur() {
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        when(talepTedarikciler.findByTalepIdAndTedarikciId(1L, 10L)).thenReturn(Optional.of(iliski1));
        when(dosyaDeposu.formKaydet(any())).thenReturn(new DosyaDeposu.KayitliDosya("ab12.pdf", "teklif-formu.pdf"));
        when(tedarikciler.findById(10L)).thenReturn(Optional.of(tedarikci1));

        MockMultipartFile dosya = new MockMultipartFile("dosya", "teklif-formu.pdf",
                "application/pdf", "%PDF-1.4 test".getBytes());
        talepServisi.tedarikciFormuYukle(1L, 6L, 10L, dosya, "Amire sunulur");

        ArgumentCaptor<TalepTedarikciFormu> formYakala = ArgumentCaptor.forClass(TalepTedarikciFormu.class);
        verify(formKayitlari).saveAndFlush(formYakala.capture());
        TalepTedarikciFormu form = formYakala.getValue();
        assertEquals(100L, form.getTalepTedarikciId());
        assertEquals("teklif-formu.pdf", form.getDosyaAdi());
        assertEquals("ab12.pdf", form.getDosyaYolu());
        assertEquals(AmirFormDurumu.BEKLIYOR, form.getAmirDurumu());
        assertEquals("Amire sunulur", form.getSatinAlmaNotu());
        assertNotNull(form.getYuklenmeTarihi());

        ArgumentCaptor<TalepOlayi> olayYakala = ArgumentCaptor.forClass(TalepOlayi.class);
        verify(olayYayinlayici).publishEvent(olayYakala.capture());
        assertEquals(TalepOlayTuru.TEDARIKCI_FORMU_YUKLENDI, olayYakala.getValue().tur());
        assertEquals("10:teklif-formu.pdf", olayYakala.getValue().ayrinti());
    }

    @Test
    void amirOnayiKararBilgileriniIsler() {
        Kullanici amir = kullanici(5L, Rol.ADMIN, "Murat Demir", "İdari İşler");
        when(kimlikServisi.bul(5L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        TalepTedarikciFormu form = new TalepTedarikciFormu();
        form.setId(200L);
        form.setTalepTedarikciId(100L);
        form.setAmirDurumu(AmirFormDurumu.BEKLIYOR);
        when(formKayitlari.findById(200L)).thenReturn(Optional.of(form));
        when(talepTedarikciler.findById(100L)).thenReturn(Optional.of(iliski1));
        when(tedarikciler.findById(10L)).thenReturn(Optional.of(tedarikci1));

        var yanit = talepServisi.tedarikciFormuAmirKarar(1L, 200L, 5L,
                new AmirFormKararIstegi(true, "Uygun"));

        assertEquals("ONAYLANDI", yanit.amirDurumu());
        assertNotNull(form.getAmirKararTarihi());
        assertEquals(5L, form.getAmirKararVerenId());
        assertEquals("Murat Demir", form.getAmirKararVerenAd());

        ArgumentCaptor<TalepOlayi> olayYakala = ArgumentCaptor.forClass(TalepOlayi.class);
        verify(olayYayinlayici).publishEvent(olayYakala.capture());
        assertEquals(TalepOlayTuru.TEDARIKCI_FORMU_AMIR_KARARI, olayYakala.getValue().tur());
        assertEquals("ONAY:200:Uygun", olayYakala.getValue().ayrinti());
    }

    @Test
    void amirReddiNotsuzKabulEdilmez() {
        Kullanici amir = kullanici(5L, Rol.ADMIN, "Murat Demir", "İdari İşler");
        when(kimlikServisi.bul(5L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        TalepTedarikciFormu form = new TalepTedarikciFormu();
        form.setId(200L);
        form.setTalepTedarikciId(100L);
        form.setAmirDurumu(AmirFormDurumu.BEKLIYOR);
        when(formKayitlari.findById(200L)).thenReturn(Optional.of(form));
        when(talepTedarikciler.findById(100L)).thenReturn(Optional.of(iliski1));

        ApiException hata = assertThrows(ApiException.class,
                () -> talepServisi.tedarikciFormuAmirKarar(1L, 200L, 5L, new AmirFormKararIstegi(false, "  ")));

        assertEquals(HttpStatus.BAD_REQUEST, hata.getDurum());
        assertEquals("talep.redGerekcesi", hata.getHataKodu());
    }

    @Test
    void birimAmiriYazismalariGoremez() {
        Kullanici amir = kullanici(5L, Rol.BIRIM_AMIRI, "Murat Demir", "İdari İşler");
        when(kimlikServisi.bul(5L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class,
                () -> talepServisi.tedarikciFormlari(1L, 5L));

        assertEquals(HttpStatus.FORBIDDEN, hata.getDurum());
        assertEquals("talep.yazismaYetkisiz", hata.getHataKodu());
    }

    @Test
    void baskaBiriminAmiriYazismalariGoremez() {
        Kullanici amir = kullanici(7L, Rol.BIRIM_AMIRI, "Hakan Arslan", "Servis");
        when(kimlikServisi.bul(7L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class,
                () -> talepServisi.tedarikciFormlari(1L, 7L));

        assertEquals(HttpStatus.FORBIDDEN, hata.getDurum());
        assertEquals("talep.yazismaYetkisiz", hata.getHataKodu());
    }

    @Test
    void baskaBiriminAmiriKararVeremez() {
        Kullanici amir = kullanici(7L, Rol.BIRIM_AMIRI, "Hakan Arslan", "Servis");
        when(kimlikServisi.bul(7L)).thenReturn(amir);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class,
                () -> talepServisi.tedarikciFormuAmirKarar(1L, 200L, 7L, new AmirFormKararIstegi(true, "Uygun")));

        assertEquals(HttpStatus.FORBIDDEN, hata.getDurum());
        assertEquals("talep.yetkisiz", hata.getHataKodu());
    }

    @Test
    void calisanYazismalariGoremez() {
        Kullanici calisan = kullanici(1L, Rol.CALISAN, "Elif Yılmaz", "İdari İşler");
        when(kimlikServisi.bul(1L)).thenReturn(calisan);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));

        ApiException hata = assertThrows(ApiException.class,
                () -> talepServisi.tedarikciFormlari(1L, 1L));

        assertEquals(HttpStatus.FORBIDDEN, hata.getDurum());
        assertEquals("talep.yazismaYetkisiz", hata.getHataKodu());
    }

    @Test
    void reddedilenFormaYeniFormYukleninceAmirOnayinaDoner() {
        when(kimlikServisi.bul(6L)).thenReturn(satinAlma);
        talep.setSatinAlmaFormuDurumu(SatinAlmaFormuDurumu.REDDEDILDI);
        when(talepler.findByIdAndSilindiFalse(1L)).thenReturn(Optional.of(talep));
        when(talepTedarikciler.findByTalepIdAndTedarikciId(1L, 10L)).thenReturn(Optional.of(iliski1));
        when(dosyaDeposu.formKaydet(any())).thenReturn(new DosyaDeposu.KayitliDosya("cd34.pdf", "duzeltilmis-form.pdf"));
        when(talepler.saveAndFlush(any(Talep.class))).thenAnswer(cagri -> cagri.getArgument(0));
        when(tedarikciler.findById(10L)).thenReturn(Optional.of(tedarikci1));

        MockMultipartFile dosya = new MockMultipartFile("dosya", "duzeltilmis-form.pdf",
                "application/pdf", "%PDF-1.4 duzeltme".getBytes());
        talepServisi.tedarikciFormuYukle(1L, 6L, 10L, dosya, "Gerekçe giderildi");

        ArgumentCaptor<Talep> talepYakala = ArgumentCaptor.forClass(Talep.class);
        verify(talepler).saveAndFlush(talepYakala.capture());
        assertEquals(SatinAlmaFormuDurumu.AMIR_ONAYI_BEKLIYOR, talepYakala.getValue().getSatinAlmaFormuDurumu());
    }

    private Kullanici kullanici(long id, Rol rol, String ad, String birim) {
        Kullanici k = new Kullanici();
        k.setId(id);
        k.setRol(rol);
        k.setAdSoyad(ad);
        k.setBirim(birim);
        k.setAktif(true);
        k.setEmailDogrulandi(true);
        return k;
    }

    private Tedarikci tedarikci(long id, String ad, String ePosta) {
        Tedarikci t = new Tedarikci();
        t.setId(id);
        t.setAd(ad);
        t.setSektor("Kırtasiye");
        t.setIletisimBilgisi(ePosta == null ? "0555 000 00 00" : ePosta);
        t.setEPosta(ePosta);
        t.setAktif(true);
        return t;
    }

    private TalepTedarikci iliski(long id, long talepId, long tedarikciId) {
        TalepTedarikci tt = new TalepTedarikci();
        tt.setId(id);
        tt.setTalepId(talepId);
        tt.setTedarikciId(tedarikciId);
        return tt;
    }
}
