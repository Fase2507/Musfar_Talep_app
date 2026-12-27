package com.musfar.talep.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;
import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.dto.TalepYaniti;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class TalepPdfServisi {

    private static final Logger log = LoggerFactory.getLogger(TalepPdfServisi.class);

    private static final String FONT_NORMAL_YOL = "liberation/LiberationSans-Regular.ttf";
    private static final String FONT_KALIN_YOL = "liberation/LiberationSans-Bold.ttf";
    private static final String FONT_ITALIK_YOL = "liberation/LiberationSans-Italic.ttf";

    private static final Color RENK_ANA = new Color(30, 58, 95);
    private static final Color RENK_VURGU_ARKA = new Color(241, 245, 249);
    private static final Color RENK_KENARLIK = new Color(203, 213, 225);
    private static final Color RENK_METIN = new Color(15, 23, 42);
    private static final Color RENK_SOLUK = new Color(100, 116, 139);
    private static final Color RENK_ROZET_ARKA = new Color(226, 232, 240);

    private static final float KENAR_YATAY = 42f;
    private static final float KENAR_UST = 40f;
    private static final float KENAR_ALT = 48f;
    private static final float GORSEL_MAKS_GENISLIK = 490f;
    private static final float GORSEL_MAKS_YUKSEKLIK = 300f;

    private static final DateTimeFormatter TARIH_FORMATI_TR = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter TARIH_FORMATI_EN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final TalepYetkiYardimcisi yardimci;
    private final TalepMapper mapper;
    private final DosyaDeposu dosyaDeposu;
    private final KimlikService kimlik;
    private final MessageSource mesajlar;

    private final byte[] normalFontVerisi;
    private final byte[] kalinFontVerisi;
    private final byte[] italikFontVerisi;

    public TalepPdfServisi(TalepYetkiYardimcisi yardimci,
                           TalepMapper mapper,
                           DosyaDeposu dosyaDeposu,
                           KimlikService kimlik,
                           MessageSource mesajlar) {
        this.yardimci = yardimci;
        this.mapper = mapper;
        this.dosyaDeposu = dosyaDeposu;
        this.kimlik = kimlik;
        this.mesajlar = mesajlar;
        this.normalFontVerisi = fontKaynaginiOku(FONT_NORMAL_YOL);
        this.kalinFontVerisi = fontKaynaginiOku(FONT_KALIN_YOL);
        this.italikFontVerisi = fontKaynaginiOku(FONT_ITALIK_YOL);
    }

    public byte[] pdfOlustur(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlik.bul(kullaniciId);
        Talep talep = yardimci.bul(id);
        yardimci.goruntulemeYetkisi(kullanici, talep);
        TalepYaniti veri = mapper.yanit(talep, false);
        Locale locale = LocaleContextHolder.getLocale();

        try (ByteArrayOutputStream cikti = new ByteArrayOutputStream()) {
            PdfFontSeti fontlar = fontSetiOlustur();
            Document belge = new Document(PageSize.A4, KENAR_YATAY, KENAR_YATAY, KENAR_UST, KENAR_ALT);
            PdfWriter yazici = PdfWriter.getInstance(belge, cikti);

            String indirilmeMetni = mesaj(locale, "talep.pdf.indirilmeTarihi", tarihBicimle(LocalDateTime.now(), locale));
            yazici.setPageEvent(new AltBilgiOlayi(fontlar.altBilgi, indirilmeMetni, locale));

            belge.open();

            ustBaslikEkle(belge, veri, fontlar, locale);
            temelBilgilerEkle(belge, veri, fontlar, locale);
            aciklamaEkle(belge, veri, fontlar, locale);
            gorselEkle(belge, talep, veri, fontlar, locale);
            kararVeGecmisEkle(belge, veri, fontlar, locale);

            belge.close();
            return cikti.toByteArray();
        } catch (DocumentException | IOException e) {
            throw new IllegalStateException("Talep PDF oluşturulamadı: #" + id, e);
        }
    }

    private void ustBaslikEkle(Document belge, TalepYaniti veri, PdfFontSeti fontlar, Locale locale)
            throws DocumentException {
        PdfPTable banner = new PdfPTable(1);
        banner.setWidthPercentage(100);
        banner.setSpacingAfter(14f);

        PdfPCell ustHucre = new PdfPCell();
        ustHucre.setBackgroundColor(RENK_ANA);
        ustHucre.setBorder(Rectangle.NO_BORDER);
        ustHucre.setPadding(14f);

        Paragraph kurum = new Paragraph(mesaj(locale, "talep.pdf.ustBaslik"), fontlar.ustBaslik);
        kurum.setSpacingAfter(4f);
        ustHucre.addElement(kurum);

        String talepNo = "#" + veri.id();
        Paragraph baslik = new Paragraph(talepNo + " — " + boslukluDeger(veri.baslik(), locale), fontlar.belgeBaslik);
        baslik.setSpacingAfter(6f);
        ustHucre.addElement(baslik);

        Paragraph rozetler = new Paragraph(
                mesaj(locale, "talep.pdf.kategori") + ": " + boslukluDeger(veri.kategoriEtiketi(), locale)
                        + "    |    "
                        + mesaj(locale, "talep.pdf.durum") + ": " + boslukluDeger(veri.durumEtiketi(), locale),
                fontlar.ustAltBaslik
        );
        ustHucre.addElement(rozetler);

        banner.addCell(ustHucre);
        belge.add(banner);
    }

    private void temelBilgilerEkle(Document belge, TalepYaniti veri, PdfFontSeti fontlar, Locale locale)
            throws DocumentException {
        belge.add(bolumBasligi(mesaj(locale, "talep.pdf.temelBilgiler"), fontlar));

        PdfPTable tablo = new PdfPTable(new float[]{22f, 28f, 22f, 28f});
        tablo.setWidthPercentage(100);
        tablo.setSpacingAfter(14f);

        ciftSatirEkle(tablo,
                mesaj(locale, "talep.pdf.talepNo"), "#" + veri.id(),
                mesaj(locale, "talep.pdf.durum"), boslukluDeger(veri.durumEtiketi(), locale),
                fontlar);
        ciftSatirEkle(tablo,
                mesaj(locale, "talep.pdf.talepEden"), boslukluDeger(veri.talepEdenAd(), locale),
                mesaj(locale, "talep.pdf.birim"), boslukluDeger(veri.birim(), locale),
                fontlar);
        ciftSatirEkle(tablo,
                mesaj(locale, "talep.pdf.kategori"), boslukluDeger(veri.kategoriEtiketi(), locale),
                mesaj(locale, "talep.pdf.miktar"), veri.miktar() == null ? bosDeger(locale) : String.valueOf(veri.miktar()),
                fontlar);
        ciftSatirEkle(tablo,
                mesaj(locale, "talep.pdf.aciliyet"), aciliyetEtiketi(veri.aciliyet(), locale),
                mesaj(locale, "talep.pdf.olusturulma"), tarihBicimle(veri.createdAt(), locale),
                fontlar);

        if (veri.tutarTahmini() != null) {
            ciftSatirEkle(tablo,
                    mesaj(locale, "talep.pdf.sonGuncelleme"), tarihBicimle(veri.updatedAt(), locale),
                    mesaj(locale, "talep.pdf.tahminiTutar"), tutarBicimle(veri.tutarTahmini(), locale),
                    fontlar);
        } else {
            tekSatirEkle(tablo,
                    mesaj(locale, "talep.pdf.sonGuncelleme"), tarihBicimle(veri.updatedAt(), locale),
                    fontlar);
        }

        belge.add(tablo);
    }

    private void aciklamaEkle(Document belge, TalepYaniti veri, PdfFontSeti fontlar, Locale locale)
            throws DocumentException {
        belge.add(bolumBasligi(mesaj(locale, "talep.pdf.aciklama"), fontlar));

        PdfPTable kutu = new PdfPTable(1);
        kutu.setWidthPercentage(100);
        kutu.setSpacingAfter(14f);

        PdfPCell hucre = new PdfPCell();
        hucre.setBorderColor(RENK_KENARLIK);
        hucre.setBorderWidth(0.75f);
        hucre.setPadding(10f);

        String metin = veri.aciklama() == null || veri.aciklama().isBlank()
                ? bosDeger(locale)
                : veri.aciklama();
        Paragraph paragraf = new Paragraph(metin, fontlar.normal);
        paragraf.setLeading(15f);
        hucre.addElement(paragraf);

        kutu.addCell(hucre);
        belge.add(kutu);
    }

    private void gorselEkle(Document belge, Talep talep, TalepYaniti veri, PdfFontSeti fontlar, Locale locale)
            throws DocumentException {
        belge.add(bolumBasligi(mesaj(locale, "talep.pdf.gorsel"), fontlar));

        PdfPTable kutu = new PdfPTable(1);
        kutu.setWidthPercentage(100);
        kutu.setSpacingAfter(14f);
        kutu.setSplitLate(false);
        kutu.setKeepTogether(true);

        PdfPCell hucre = new PdfPCell();
        hucre.setBorderColor(RENK_KENARLIK);
        hucre.setBorderWidth(0.75f);
        hucre.setPadding(10f);
        hucre.setHorizontalAlignment(Element.ALIGN_CENTER);

        String fotoYolu = talep.getFotoYolu();
        if (fotoYolu == null || fotoYolu.isBlank()) {
            Paragraph yok = new Paragraph(mesaj(locale, "talep.pdf.fotoYok"), fontlar.italikSoluk);
            yok.setAlignment(Element.ALIGN_CENTER);
            hucre.addElement(yok);
        } else {
            Image gorsel = gorselYukle(fotoYolu, talep.getId());
            if (gorsel == null) {
                Paragraph hata = new Paragraph(mesaj(locale, "talep.pdf.fotoOkunamadi"), fontlar.italikSoluk);
                hata.setAlignment(Element.ALIGN_CENTER);
                hucre.addElement(hata);
            } else {
                gorsel.scaleToFit(GORSEL_MAKS_GENISLIK, GORSEL_MAKS_YUKSEKLIK);
                gorsel.setAlignment(Element.ALIGN_CENTER);
                hucre.addElement(gorsel);

                if (veri.fotoAdi() != null && !veri.fotoAdi().isBlank()) {
                    Paragraph altYazi = new Paragraph(veri.fotoAdi(), fontlar.italikSoluk);
                    altYazi.setAlignment(Element.ALIGN_CENTER);
                    altYazi.setSpacingBefore(6f);
                    hucre.addElement(altYazi);
                }
            }
        }

        kutu.addCell(hucre);
        belge.add(kutu);
    }

    private Image gorselYukle(String fotoYolu, Long talepId) {
        try {
            Resource kaynak = dosyaDeposu.yukle(fotoYolu);
            byte[] hamBytes;
            try (InputStream girdi = kaynak.getInputStream()) {
                hamBytes = girdi.readAllBytes();
            }
            if (hamBytes.length == 0) {
                return null;
            }
            boolean webpMi = fotoYolu.toLowerCase(Locale.ROOT).endsWith(".webp");
            if (webpMi) {
                byte[] pngBytes = gorseliPngyeCevir(hamBytes);
                return pngBytes == null ? null : Image.getInstance(pngBytes);
            }
            try {
                return Image.getInstance(hamBytes);
            } catch (Exception ilkHata) {
                byte[] pngBytes = gorseliPngyeCevir(hamBytes);
                return pngBytes == null ? null : Image.getInstance(pngBytes);
            }
        } catch (Exception e) {
            log.warn("Talep #{} fotoğrafı PDF'e gömülemedi ({}): {}", talepId, fotoYolu, e.getMessage());
            return null;
        }
    }

    private byte[] gorseliPngyeCevir(byte[] hamBytes) throws IOException {
        BufferedImage resim = ImageIO.read(new ByteArrayInputStream(hamBytes));
        if (resim == null) {
            return null;
        }
        try (ByteArrayOutputStream cikti = new ByteArrayOutputStream()) {
            boolean yazildi = ImageIO.write(resim, "png", cikti);
            return yazildi ? cikti.toByteArray() : null;
        }
    }

    private void kararVeGecmisEkle(Document belge, TalepYaniti veri, PdfFontSeti fontlar, Locale locale)
            throws DocumentException {
        boolean kararVar = veri.kararVerenAd() != null || veri.kararTarihi() != null
                || doluMu(veri.kararNotu()) || doluMu(veri.redGerekcesi());
        boolean ikinciOnayVar = veri.onay2Id() != null;
        LocalDateTime amirOnayTarihi = veri.etkinAmirOnayTarihi() != null
                ? veri.etkinAmirOnayTarihi() : veri.amirOnayTarihi();
        String amirOnayNotu = doluMu(veri.etkinAmirOnayNotu())
                ? veri.etkinAmirOnayNotu() : veri.amirOnayNotu();
        boolean yoneticiOnayiVar = amirOnayTarihi != null
                || doluMu(amirOnayNotu)
                || doluMu(veri.etkinAmirOnayVerenAd());
        boolean satinAlmaVar = veri.satinAlmaTarihi() != null || doluMu(veri.satinAlanAd());
        boolean teslimVar = veri.teslimTarihi() != null || doluMu(veri.teslimEdenAd());

        if (!kararVar && !ikinciOnayVar && !yoneticiOnayiVar && !satinAlmaVar && !teslimVar) {
            return;
        }

        belge.add(bolumBasligi(mesaj(locale, "talep.pdf.kararVeGecmis"), fontlar));

        PdfPTable tablo = new PdfPTable(new float[]{32f, 68f});
        tablo.setWidthPercentage(100);
        tablo.setSpacingAfter(10f);

        if (kararVar) {
            String kararVerenEtiket = "REDDEDILDI".equals(veri.durum())
                    ? mesaj(locale, "talep.pdf.reddeden")
                    : mesaj(locale, "talep.pdf.onaylayan");
            gecmisSatirEkle(tablo, kararVerenEtiket, boslukluDeger(veri.kararVerenAd(), locale), fontlar);
            gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.kararTarihi"), tarihBicimle(veri.kararTarihi(), locale), fontlar);
            if (doluMu(veri.kararNotu())) {
                gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.kararNotu"), veri.kararNotu(), fontlar);
            }
            if (doluMu(veri.redGerekcesi())) {
                gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.redGerekcesi"), veri.redGerekcesi(), fontlar);
            }
        }

        if (ikinciOnayVar) {
            gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.ikinciOnayVeren"), boslukluDeger(veri.onay2Ad(), locale), fontlar);
            gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.ikinciOnayTarihi"), tarihBicimle(veri.onay2Tarihi(), locale), fontlar);
            if (doluMu(veri.onay2Notu())) {
                gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.ikinciOnayNotu"), veri.onay2Notu(), fontlar);
            }
        }

        if (yoneticiOnayiVar) {
            if (doluMu(veri.etkinAmirOnayVerenAd())) {
                gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.yoneticiOnayVeren"), veri.etkinAmirOnayVerenAd(), fontlar);
            }
            gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.yoneticiOnayTarihi"), tarihBicimle(amirOnayTarihi, locale), fontlar);
            if (doluMu(amirOnayNotu)) {
                gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.yoneticiOnayNotu"), amirOnayNotu, fontlar);
            }
        }

        if (satinAlmaVar) {
            if (doluMu(veri.satinAlanAd())) {
                gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.satinAlan"), veri.satinAlanAd(), fontlar);
            }
            gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.satinAlmaTarihi"), tarihBicimle(veri.satinAlmaTarihi(), locale), fontlar);
        }

        if (teslimVar) {
            if (doluMu(veri.teslimEdenAd())) {
                gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.teslimEden"), veri.teslimEdenAd(), fontlar);
            }
            gecmisSatirEkle(tablo, mesaj(locale, "talep.pdf.teslimTarihi"), tarihBicimle(veri.teslimTarihi(), locale), fontlar);
        }

        belge.add(tablo);
    }

    private Paragraph bolumBasligi(String metin, PdfFontSeti fontlar) {
        Paragraph p = new Paragraph(metin, fontlar.bolumBaslik);
        p.setSpacingBefore(4f);
        p.setSpacingAfter(6f);
        p.setKeepTogether(true);
        return p;
    }

    private void ciftSatirEkle(PdfPTable tablo,
                               String etiket1, String deger1,
                               String etiket2, String deger2,
                               PdfFontSeti fontlar) {
        tablo.addCell(etiketHucresi(etiket1, fontlar));
        tablo.addCell(degerHucresi(deger1, fontlar));
        tablo.addCell(etiketHucresi(etiket2, fontlar));
        tablo.addCell(degerHucresi(deger2, fontlar));
    }

    private void tekSatirEkle(PdfPTable tablo, String etiket, String deger, PdfFontSeti fontlar) {
        tablo.addCell(etiketHucresi(etiket, fontlar));
        PdfPCell degerHucre = degerHucresi(deger, fontlar);
        degerHucre.setColspan(3);
        tablo.addCell(degerHucre);
    }

    private void gecmisSatirEkle(PdfPTable tablo, String etiket, String deger, PdfFontSeti fontlar) {
        tablo.addCell(etiketHucresi(etiket, fontlar));
        tablo.addCell(degerHucresi(deger, fontlar));
    }

    private PdfPCell etiketHucresi(String metin, PdfFontSeti fontlar) {
        PdfPCell hucre = new PdfPCell(new Phrase(metin, fontlar.etiket));
        hucre.setBackgroundColor(RENK_VURGU_ARKA);
        hucre.setBorderColor(RENK_KENARLIK);
        hucre.setBorderWidth(0.5f);
        hucre.setPadding(6f);
        return hucre;
    }

    private PdfPCell degerHucresi(String metin, PdfFontSeti fontlar) {
        PdfPCell hucre = new PdfPCell(new Phrase(metin, fontlar.normal));
        hucre.setBorderColor(RENK_KENARLIK);
        hucre.setBorderWidth(0.5f);
        hucre.setPadding(6f);
        return hucre;
    }

    private String aciliyetEtiketi(String kod, Locale locale) {
        if (!doluMu(kod)) {
            return bosDeger(locale);
        }
        return mesaj(locale, "aciliyet." + kod.trim());
    }

    private String tarihBicimle(LocalDateTime tarih, Locale locale) {
        if (tarih == null) {
            return bosDeger(locale);
        }
        DateTimeFormatter format = "en".equalsIgnoreCase(locale.getLanguage())
                ? TARIH_FORMATI_EN : TARIH_FORMATI_TR;
        return tarih.format(format);
    }

    private String tutarBicimle(BigDecimal tutar, Locale locale) {
        if (tutar == null) {
            return bosDeger(locale);
        }
        boolean ingilizce = "en".equalsIgnoreCase(locale.getLanguage());
        DecimalFormatSymbols semboller = DecimalFormatSymbols.getInstance(
                ingilizce ? Locale.US : Locale.forLanguageTag("tr-TR"));
        DecimalFormat format = new DecimalFormat("#,##0.00", semboller);
        return format.format(tutar) + (ingilizce ? " TRY" : " TL");
    }

    private String boslukluDeger(String deger, Locale locale) {
        return doluMu(deger) ? deger : bosDeger(locale);
    }

    private String bosDeger(Locale locale) {
        return mesaj(locale, "talep.pdf.bosDeger");
    }

    private boolean doluMu(String deger) {
        return deger != null && !deger.isBlank();
    }

    private String mesaj(Locale locale, String kod, Object... argumanlar) {
        String sonuc = mesajlar.getMessage(kod, argumanlar, kod, locale);
        return sonuc != null ? sonuc : kod;
    }

    private PdfFontSeti fontSetiOlustur() throws DocumentException, IOException {
        BaseFont normalBase = BaseFont.createFont(
                "LiberationSans-Regular.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, normalFontVerisi, null);
        BaseFont kalinBase = BaseFont.createFont(
                "LiberationSans-Bold.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, kalinFontVerisi, null);
        BaseFont italikBase = BaseFont.createFont(
                "LiberationSans-Italic.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, italikFontVerisi, null);

        return new PdfFontSeti(
                new Font(kalinBase, 10f, Font.NORMAL, RENK_ROZET_ARKA),
                new Font(kalinBase, 15f, Font.NORMAL, Color.WHITE),
                new Font(normalBase, 9.5f, Font.NORMAL, RENK_ROZET_ARKA),
                new Font(kalinBase, 11f, Font.NORMAL, RENK_ANA),
                new Font(kalinBase, 9f, Font.NORMAL, RENK_METIN),
                new Font(normalBase, 9.5f, Font.NORMAL, RENK_METIN),
                new Font(italikBase, 9f, Font.NORMAL, RENK_SOLUK),
                new Font(normalBase, 8f, Font.NORMAL, RENK_SOLUK)
        );
    }

    private byte[] fontKaynaginiOku(String kaynakYolu) {
        ClassLoader yukleyici = TalepPdfServisi.class.getClassLoader();
        try (InputStream girdi = yukleyici.getResourceAsStream(kaynakYolu)) {
            if (girdi == null) {
                throw new IllegalStateException("PDF font kaynağı bulunamadı: " + kaynakYolu);
            }
            return girdi.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("PDF font kaynağı okunamadı: " + kaynakYolu, e);
        }
    }

    private record PdfFontSeti(
            Font ustBaslik,
            Font belgeBaslik,
            Font ustAltBaslik,
            Font bolumBaslik,
            Font etiket,
            Font normal,
            Font italikSoluk,
            Font altBilgi
    ) {
    }

    private final class AltBilgiOlayi extends PdfPageEventHelper {
        private final Font font;
        private final String indirilmeMetni;
        private final Locale locale;
        private PdfTemplate toplamSayfaSablonu;
        private int toplamSayfa;

        private AltBilgiOlayi(Font font, String indirilmeMetni, Locale locale) {
            this.font = font;
            this.indirilmeMetni = indirilmeMetni;
            this.locale = locale;
        }

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            toplamSayfaSablonu = writer.getDirectContent().createTemplate(30f, 12f);
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            toplamSayfa = writer.getPageNumber();
            PdfContentByte tuval = writer.getDirectContent();
            float altY = document.bottom() - 18f;
            float solX = document.left();
            float sagX = document.right();

            tuval.setColorStroke(RENK_KENARLIK);
            tuval.setLineWidth(0.5f);
            tuval.moveTo(solX, altY + 11f);
            tuval.lineTo(sagX, altY + 11f);
            tuval.stroke();

            ColumnText.showTextAligned(tuval, Element.ALIGN_LEFT,
                    new Phrase(indirilmeMetni, font), solX, altY, 0f);

            String sayfaOnEki = mesaj(locale, "talep.pdf.sayfa", writer.getPageNumber(), "").trim();
            if (sayfaOnEki.endsWith("/")) {
                sayfaOnEki = sayfaOnEki + " ";
            }
            float onEkGenislik = font.getBaseFont().getWidthPoint(sayfaOnEki, font.getSize());
            float sablonGenislik = 14f;
            ColumnText.showTextAligned(tuval, Element.ALIGN_LEFT,
                    new Phrase(sayfaOnEki, font), sagX - onEkGenislik - sablonGenislik, altY, 0f);
            tuval.addTemplate(toplamSayfaSablonu, sagX - sablonGenislik, altY);
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            ColumnText.showTextAligned(toplamSayfaSablonu, Element.ALIGN_LEFT,
                    new Phrase(String.valueOf(Math.max(1, toplamSayfa)), font), 0f, 0f, 0f);
        }
    }
}
