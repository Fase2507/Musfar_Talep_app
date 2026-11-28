package com.musfar.talep.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.domain.TalepTedarikci;
import com.musfar.talep.domain.Tedarikci;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class TedarikciFormuPdfServisi {

    public record OnayBilgisi(String durumEtiketi, String verenAd, LocalDateTime tarihi) {
    }

    public byte[] olustur(Talep talep, Tedarikci tedarikci, TalepTedarikci iliski,
                          OnayBilgisi onay, LocalDateTime belgeTarihi) {
        try (ByteArrayOutputStream cikti = new ByteArrayOutputStream()) {
            Document belge = new Document(PageSize.A4, 36, 36, 40, 36);
            PdfWriter.getInstance(belge, cikti);
            belge.open();

            Font baslikFont = pdfFont(16, Font.BOLD);
            Font etiketFont = pdfFont(9, Font.BOLD);
            Font degerFont = pdfFont(9, Font.NORMAL);
            Font bolumFont = pdfFont(10, Font.BOLD);
            Font kucukFont = pdfFont(8, Font.NORMAL);

            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
            DateTimeFormatter df = DateTimeFormatter.ofPattern("dd.MM.yyyy");
            LocalDateTime tarih = belgeTarihi != null ? belgeTarihi
                    : (talep.getCreatedAt() != null ? talep.getCreatedAt()
                    : LocalDateTime.of(2000, 1, 1, 0, 0));
            String belgeNo = "TF-" + talep.getId() + "-" + tarih.format(DateTimeFormatter.ofPattern("yyyyMMdd"));

            PdfPTable ust = new PdfPTable(2);
            ust.setWidthPercentage(100f);
            ust.setWidths(new float[]{68f, 32f});

            PdfPCell sol = new PdfPCell();
            sol.setBorder(Rectangle.BOX);
            sol.setPadding(10f);
            sol.setVerticalAlignment(Element.ALIGN_MIDDLE);
            sol.addElement(new Paragraph("MUSFAR", baslikFont));
            sol.addElement(new Paragraph("SATIN ALMA / TEKLİF FORMU", bolumFont));
            sol.addElement(new Paragraph("Tedarikçi firmamızdan doldurularak imzalı geri gönderilmesini rica ederiz", kucukFont));

            PdfPCell sag = new PdfPCell();
            sag.setBorder(Rectangle.BOX);
            sag.setPadding(10f);
            sag.addElement(new Paragraph("Belge No: " + belgeNo, degerFont));
            sag.addElement(new Paragraph("Belge Tarihi: " + tarih.format(df), degerFont));
            sag.addElement(new Paragraph("Talep No: " + talep.getId(), degerFont));

            ust.addCell(sol);
            ust.addCell(sag);
            ust.setSpacingAfter(12f);
            belge.add(ust);

            belge.add(bolumBaslikTablo("TALEP BİLGİLERİ", bolumFont));
            PdfPTable talepTablo = bilgiTablosu();
            bilgiSatiri(talepTablo, "Talep No", String.valueOf(talep.getId()), "Oluşturma Tarihi",
                    talep.getCreatedAt() == null ? "-" : talep.getCreatedAt().format(dtf), etiketFont, degerFont);
            bilgiSatiri(talepTablo, "Başlık", duz(talep.getBaslik()), "Birim", duz(talep.getBirim()), etiketFont, degerFont);
            bilgiSatiri(talepTablo, "Miktar", duz(talep.getMiktar()), "Tahmini Tutar",
                    talep.getTutarTahmini() == null ? "-" : tutarPdf(talep.getTutarTahmini()), etiketFont, degerFont);
            aciklamaSatiri(talepTablo, "Açıklama", duz(talep.getAciklama()), etiketFont, degerFont);
            talepTablo.setSpacingAfter(10f);
            belge.add(talepTablo);

            belge.add(bolumBaslikTablo("FİRMA BİLGİLERİ (MUSFAR KAYDI)", bolumFont));
            PdfPTable firmaTablo = bilgiTablosu();
            bilgiSatiri(firmaTablo, "Firma Adı", duz(tedarikci.getAd()), "Yetkili", duz(tedarikci.getYetkiliKisi()), etiketFont, degerFont);
            aciklamaSatiri(firmaTablo, "İletişim", duz(tedarikci.getIletisimBilgisi()), etiketFont, degerFont);
            firmaTablo.setSpacingAfter(10f);
            belge.add(firmaTablo);

            belge.add(bolumBaslikTablo("TEKLİF BİLGİLERİ (FİRMA TARAFINDAN DOLDURULACAKTIR)", bolumFont));
            PdfPTable teklifTablo = bilgiTablosu();
            String fiyat = iliski == null ? " " : (iliski.getTeklifFiyati() == null ? "-" : tutarPdf(iliski.getTeklifFiyati()));
            String sure = iliski == null ? " " : kayitli(iliski.getTeslimSuresi());
            String not = iliski == null ? " " : kayitli(iliski.getTeklifNotu());
            bilgiSatiri(teklifTablo, "Teklif Fiyatı (TL)", fiyat, "Teslim Süresi", sure, etiketFont, degerFont);
            bilgiSatiri(teklifTablo, "Teklif Geçerlilik Süresi", " ", "Ödeme Koşulu", " ", etiketFont, degerFont);
            aciklamaSatiri(teklifTablo, "Teklif Notu / Hariç Kalemler", not, etiketFont, degerFont);
            teklifTablo.setSpacingAfter(10f);
            belge.add(teklifTablo);

            belge.add(bolumBaslikTablo("ONAY BİLGİLERİ (MUSFAR KAYDI)", bolumFont));
            PdfPTable onayTablo = bilgiTablosu();
            bilgiSatiri(onayTablo, "Amir Onayı", onay == null ? "Amir onayı bekleniyor" : duz(onay.durumEtiketi()),
                    "Onaylayan", onay == null ? "-" : duz(onay.verenAd()), etiketFont, degerFont);
            bilgiSatiri(onayTablo, "Onay Tarihi",
                    onay == null || onay.tarihi() == null ? "-" : onay.tarihi().format(dtf),
                    "Talep No", String.valueOf(talep.getId()), etiketFont, degerFont);
            onayTablo.setSpacingAfter(10f);
            belge.add(onayTablo);

            belge.add(bolumBaslikTablo("FİRMA YETKİLİSİ BİLGİLERİ", bolumFont));
            PdfPTable yetkiliTablo = bilgiTablosu();
            bilgiSatiri(yetkiliTablo, "Ad Soyad / Ünvan", " ", "Telefon", " ", etiketFont, degerFont);
            aciklamaSatiri(yetkiliTablo, "E-posta", " ", etiketFont, degerFont);
            yetkiliTablo.setSpacingAfter(10f);
            belge.add(yetkiliTablo);

            belge.add(bolumBaslikTablo("İMZA / KAŞE", bolumFont));
            PdfPTable imza = new PdfPTable(2);
            imza.setWidthPercentage(100f);
            imza.setWidths(new float[]{50f, 50f});
            imzaHucre(imza, "Firma Yetkilisi\n\nAd Soyad / Ünvan:\n\nİmza / Kaşe:\n\nTarih:", degerFont);
            imzaHucre(imza, "Musfar Satın Alma\n\nAd Soyad / Ünvan:\n\nİmza:\n\nTarih:", degerFont);
            imza.setSpacingAfter(10f);
            belge.add(imza);

            Paragraph alt = new Paragraph("Bu form " + talep.getId() + " numaralı talep için sistem üzerinden "
                    + tarih.format(dtf) + " tarihinde hazırlanmıştır.", kucukFont);
            alt.setAlignment(Element.ALIGN_CENTER);
            belge.add(alt);

            belge.close();
            return cikti.toByteArray();
        } catch (Exception e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
    }

    private PdfPTable bolumBaslikTablo(String baslik, Font font) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100f);
        PdfPCell c = new PdfPCell(new Phrase(baslik, font));
        c.setBackgroundColor(new Color(242, 244, 247));
        c.setPadding(6f);
        c.setBorder(Rectangle.BOX);
        t.addCell(c);
        t.setSpacingAfter(4f);
        return t;
    }

    private PdfPTable bilgiTablosu() {
        PdfPTable t = new PdfPTable(4);
        t.setWidthPercentage(100f);
        try {
            t.setWidths(new float[]{22f, 28f, 22f, 28f});
        } catch (Exception ignored) {
        }
        return t;
    }

    private void bilgiSatiri(PdfPTable tablo, String e1, String d1, String e2, String d2, Font etiket, Font deger) {
        hucre(tablo, e1, etiket, true);
        hucre(tablo, d1, deger, false);
        hucre(tablo, e2, etiket, true);
        hucre(tablo, d2, deger, false);
    }

    private void aciklamaSatiri(PdfPTable tablo, String etiketMetni, String degerMetni, Font etiket, Font deger) {
        hucre(tablo, etiketMetni, etiket, true);
        PdfPCell c = new PdfPCell(new Phrase(degerMetni == null ? "-" : degerMetni, deger));
        c.setColspan(3);
        c.setPadding(6f);
        c.setBorder(Rectangle.BOX);
        c.setMinimumHeight(18f);
        tablo.addCell(c);
    }

    private void hucre(PdfPTable tablo, String metin, Font font, boolean baslik) {
        PdfPCell c = new PdfPCell(new Phrase(metin == null ? "-" : metin, font));
        c.setPadding(6f);
        c.setBorder(Rectangle.BOX);
        c.setMinimumHeight(16f);
        if (baslik) {
            c.setBackgroundColor(new Color(250, 250, 250));
        }
        tablo.addCell(c);
    }

    private void imzaHucre(PdfPTable tablo, String metin, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(metin, font));
        c.setBorder(Rectangle.BOX);
        c.setPadding(8f);
        c.setMinimumHeight(90f);
        c.setVerticalAlignment(Element.ALIGN_TOP);
        tablo.addCell(c);
    }

    private Font pdfFont(int boyut, int stil) {
        try (InputStream is = TedarikciFormuPdfServisi.class.getResourceAsStream("/fonts/arial.ttf")) {
            if (is != null) {
                byte[] bytes = is.readAllBytes();
                BaseFont bf = BaseFont.createFont("embedded-form.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null);
                return new Font(bf, boyut, stil);
            }
        } catch (Exception ignored) {
        }
        return new Font(Font.HELVETICA, boyut, stil);
    }

    private String tutarPdf(BigDecimal tutar) {
        DecimalFormatSymbols s = new DecimalFormatSymbols(new Locale("tr", "TR"));
        s.setGroupingSeparator('.');
        s.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0.00", s);
        return df.format(tutar) + " TL";
    }

    private String kayitli(String deger) {
        if (deger == null || deger.isBlank()) {
            return "Belirtilmedi";
        }
        return deger.trim();
    }

    private String duz(Object o) {
        if (o == null) {
            return "-";
        }
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? "-" : s;
    }
}
