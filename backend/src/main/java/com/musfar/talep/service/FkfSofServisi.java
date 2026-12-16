package com.musfar.talep.service;

import com.musfar.talep.common.ApiException;
import com.musfar.talep.domain.Talep;
import com.musfar.talep.domain.TalepTedarikci;
import com.musfar.talep.domain.TalepTedarikciFormu;
import com.musfar.talep.domain.Tedarikci;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class FkfSofServisi {

    private static final Logger log = LoggerFactory.getLogger(FkfSofServisi.class);
    private static final String FKF_SAYFASI = "FİYAT KARŞILAŞTIRMA FORMU";
    private static final String FTF_SAYFASI = "FTF";
    private static final String COKLU_FIYAT_UYARISI = "FTF'de birden fazla fiyat satırı var, dosyayı kontrol edin";
    private static final String ASIM_UYARISI = "4'ten fazla teklif var, yalnızca ilk 4 firma yazıldı";
    private static final int MAKS_BLOK = 4;
    private static final int[] UST_SUTUNLAR = {7, 12, 17, 22};
    private static final int[] MARKA_SUTUNLARI = {8, 13, 18, 23};
    private static final int[] FIYAT_SUTUNLARI = {9, 14, 19, 24};
    private static final DateTimeFormatter TARIH_BICIMI = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.forLanguageTag("tr-TR"));

    private final TalepTedarikciRepository talepTedarikciler;
    private final TedarikciRepository tedarikciler;
    private final TalepTedarikciFormuRepository tedarikciFormlari;
    private final DosyaDeposu dosyaDeposu;

    public FkfSofServisi(TalepTedarikciRepository talepTedarikciler,
                         TedarikciRepository tedarikciler,
                         TalepTedarikciFormuRepository tedarikciFormlari,
                         DosyaDeposu dosyaDeposu) {
        this.talepTedarikciler = talepTedarikciler;
        this.tedarikciler = tedarikciler;
        this.tedarikciFormlari = tedarikciFormlari;
        this.dosyaDeposu = dosyaDeposu;
    }

    public byte[] olustur(Talep talep) {
        List<BlokVerisi> bloklar = bloklariHazirla(talep);
        boolean asimVar = bloklar.size() > MAKS_BLOK;
        List<BlokVerisi> gosterilecekler = asimVar ? bloklar.subList(0, MAKS_BLOK) : bloklar;
        if (asimVar) {
            log.warn("FKF-SOF tedarikçi sınırı aşıldı | talepId={} | teklifSayisi={} | atlanan={}",
                    talep.getId(), bloklar.size(), bloklar.size() - MAKS_BLOK);
        }
        byte[] sablon;
        try (InputStream girdi = FkfSofServisi.class.getResourceAsStream("/forms/fkf-sof.xlsx")) {
            if (girdi == null) {
                log.error("FKF-SOF şablonu bulunamadı | talepId={}", talep.getId());
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
            }
            sablon = girdi.readAllBytes();
        } catch (IOException e) {
            log.error("FKF-SOF şablonu okunamadı | talepId={} | hata={}",
                    talep.getId(), e.getClass().getSimpleName());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
        try (Workbook calismaKitabi = new XSSFWorkbook(new ByteArrayInputStream(sablon));
             ByteArrayOutputStream cikti = new ByteArrayOutputStream()) {
            calismaKitabi.setForceFormulaRecalculation(true);
            Sheet fkfSayfasi = calismaKitabi.getSheet(FKF_SAYFASI);
            if (fkfSayfasi == null) {
                fkfSayfasi = calismaKitabi.getSheetAt(0);
            }
            ortakSatiriYaz(fkfSayfasi, talep);
            for (int i = 0; i < gosterilecekler.size(); i++) {
                BlokVerisi blok = gosterilecekler.get(i);
                String notlar = blok.notlar();
                if (asimVar && i == gosterilecekler.size() - 1) {
                    notlar = notlar == null || notlar.isBlank() ? ASIM_UYARISI : notlar + "\n" + ASIM_UYARISI;
                }
                bloguYaz(fkfSayfasi, i, blok, notlar);
            }
            calismaKitabi.write(cikti);
            return cikti.toByteArray();
        } catch (ApiException e) {
            throw e;
        } catch (IOException e) {
            log.error("FKF-SOF dosyası oluşturulamadı | talepId={} | hata={}",
                    talep.getId(), e.getClass().getSimpleName());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        } catch (RuntimeException e) {
            log.error("FKF-SOF dosyası oluşturulamadı | talepId={} | hata={}",
                    talep.getId(), e.getClass().getSimpleName());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "dosya.kaydedilemedi");
        }
    }

    private List<BlokVerisi> bloklariHazirla(Talep talep) {
        List<TalepTedarikci> iliskiler = talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(talep.getId());
        List<BlokVerisi> bloklar = new ArrayList<>();
        for (TalepTedarikci iliski : iliskiler) {
            Tedarikci tedarikci = tedarikciler.findById(iliski.getTedarikciId()).orElse(null);
            String tedarikciAdi = tedarikci == null ? null : tedarikci.getAd();
            FtfVerisi ftf = enSonFtfyiOku(talep, iliski);
            if (ftf != null) {
                if (ftf.cokluFiyat()) {
                    log.warn("FTF birden fazla fiyat satırı içeriyor | talepId={} | tedarikciId={}",
                            talep.getId(), iliski.getTedarikciId());
                }
                bloklar.add(new BlokVerisi(
                        tedarikciAdi,
                        ftf.marka(),
                        ftf.birimFiyat(),
                        ftf.odemeVadesi(),
                        ftf.teslimYeri(),
                        ftf.teslimSuresi(),
                        ftf.cokluFiyat() ? COKLU_FIYAT_UYARISI : null
                ));
            } else if (iliski.getTeklifFiyati() != null && iliski.getTeklifFiyati().signum() > 0) {
                bloklar.add(new BlokVerisi(
                        tedarikciAdi,
                        null,
                        iliski.getTeklifFiyati(),
                        null,
                        null,
                        iliski.getTeslimSuresi(),
                        iliski.getTeklifNotu()
                ));
            }
        }
        return bloklar;
    }

    private FtfVerisi enSonFtfyiOku(Talep talep, TalepTedarikci iliski) {
        List<TalepTedarikciFormu> formlar = tedarikciFormlari
                .findByTalepTedarikciIdOrderByYuklenmeTarihiDesc(iliski.getId());
        if (formlar == null || formlar.isEmpty()) {
            return null;
        }
        TalepTedarikciFormu form = formlar.get(0);
        try {
            Resource kaynak = dosyaDeposu.formYukle(form.getDosyaYolu());
            byte[] icerik;
            try (InputStream girdi = kaynak.getInputStream()) {
                icerik = girdi.readAllBytes();
            }
            return ftfVerisiOku(icerik);
        } catch (IOException | RuntimeException e) {
            log.warn("FTF okunamadı | talepId={} | tedarikciId={} | formId={} | hata={}",
                    talep.getId(), iliski.getTedarikciId(), form.getId(), e.getClass().getSimpleName());
            return null;
        }
    }

    private FtfVerisi ftfVerisiOku(byte[] icerik) {
        try (Workbook calismaKitabi = WorkbookFactory.create(new ByteArrayInputStream(icerik))) {
            Sheet sayfa = calismaKitabi.getSheet(FTF_SAYFASI);
            if (sayfa == null) {
                return null;
            }
            FormulaEvaluator degerlendirici = calismaKitabi.getCreationHelper().createFormulaEvaluator();
            String marka = null;
            BigDecimal birimFiyat = null;
            boolean cokluFiyat = false;
            for (int satirNo = 2; satirNo <= 12; satirNo++) {
                Row satir = sayfa.getRow(satirNo);
                if (satir == null) {
                    continue;
                }
                Double fiyat = sayisalDeger(satir.getCell(4), degerlendirici);
                if (fiyat == null || fiyat <= 0 || !Double.isFinite(fiyat)) {
                    continue;
                }
                if (birimFiyat != null) {
                    cokluFiyat = true;
                    continue;
                }
                birimFiyat = BigDecimal.valueOf(fiyat);
                marka = metinDeger(satir.getCell(1), degerlendirici);
            }
            if (birimFiyat == null) {
                return null;
            }
            String odemeVadesi = metinDeger(hucre(sayfa, 17, 5), degerlendirici);
            String teslimSuresi = metinDeger(hucre(sayfa, 18, 5), degerlendirici);
            String teslimYeri = metinDeger(hucre(sayfa, 19, 5), degerlendirici);
            return new FtfVerisi(marka, birimFiyat, odemeVadesi, teslimSuresi, teslimYeri, cokluFiyat);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private Double sayisalDeger(Cell hucre, FormulaEvaluator degerlendirici) {
        if (hucre == null) {
            return null;
        }
        try {
            if (hucre.getCellType() == CellType.NUMERIC) {
                return hucre.getNumericCellValue();
            }
            if (hucre.getCellType() == CellType.FORMULA) {
                var sonuc = degerlendirici.evaluate(hucre);
                if (sonuc != null && sonuc.getCellType() == CellType.NUMERIC) {
                    return sonuc.getNumberValue();
                }
            }
        } catch (RuntimeException e) {
            return null;
        }
        return null;
    }

    private String metinDeger(Cell hucre, FormulaEvaluator degerlendirici) {
        if (hucre == null) {
            return null;
        }
        try {
            CellType tur = hucre.getCellType();
            if (tur == CellType.STRING) {
                return temizMetin(hucre.getStringCellValue());
            }
            if (tur == CellType.NUMERIC) {
                return sayiMetni(hucre.getNumericCellValue());
            }
            if (tur == CellType.BOOLEAN) {
                return String.valueOf(hucre.getBooleanCellValue());
            }
            if (tur == CellType.FORMULA) {
                var sonuc = degerlendirici.evaluate(hucre);
                if (sonuc == null) {
                    return null;
                }
                if (sonuc.getCellType() == CellType.STRING) {
                    return temizMetin(sonuc.getStringValue());
                }
                if (sonuc.getCellType() == CellType.NUMERIC) {
                    return sayiMetni(sonuc.getNumberValue());
                }
                if (sonuc.getCellType() == CellType.BOOLEAN) {
                    return String.valueOf(sonuc.getBooleanValue());
                }
            }
        } catch (RuntimeException e) {
            return null;
        }
        return null;
    }

    private String sayiMetni(double deger) {
        if (!Double.isFinite(deger)) {
            return null;
        }
        return BigDecimal.valueOf(deger).stripTrailingZeros().toPlainString();
    }

    private String temizMetin(String deger) {
        if (deger == null || deger.isBlank()) {
            return null;
        }
        return deger.trim();
    }

    private void ortakSatiriYaz(Sheet sayfa, Talep talep) {
        metinYaz(sayfa, 8, 3, talep.getId() == null ? null : String.valueOf(talep.getId()));
        if (talep.getCreatedAt() != null) {
            metinYaz(sayfa, 9, 2, talep.getCreatedAt().toLocalDate().format(TARIH_BICIMI));
        }
        metinYaz(sayfa, 12, 4, talep.getBaslik());
        if (talep.getMiktar() != null) {
            sayiYaz(sayfa, 12, 5, BigDecimal.valueOf(talep.getMiktar().longValue()));
        }
    }

    private void bloguYaz(Sheet sayfa, int blokNo, BlokVerisi blok, String notlar) {
        int ustSutun = UST_SUTUNLAR[blokNo];
        metinYaz(sayfa, 5, ustSutun, blok.tedarikciAdi());
        metinYaz(sayfa, 6, ustSutun, blok.odemeVadesi());
        metinYaz(sayfa, 7, ustSutun, blok.marka());
        metinYaz(sayfa, 8, ustSutun, blok.teslimYeri());
        metinYaz(sayfa, 9, ustSutun, notlar);
        metinYaz(sayfa, 10, ustSutun, blok.teslimSuresi());
        metinYaz(sayfa, 12, MARKA_SUTUNLARI[blokNo], blok.marka());
        sayiYaz(sayfa, 12, FIYAT_SUTUNLARI[blokNo], blok.birimFiyat());
    }

    private Cell hucre(Sheet sayfa, int satirNo, int sutunNo) {
        Row satir = sayfa.getRow(satirNo);
        return satir == null ? null : satir.getCell(sutunNo);
    }

    private Cell hucreOlustur(Sheet sayfa, int satirNo, int sutunNo) {
        Row satir = sayfa.getRow(satirNo);
        if (satir == null) {
            satir = sayfa.createRow(satirNo);
        }
        Cell hucre = satir.getCell(sutunNo);
        if (hucre == null) {
            hucre = satir.createCell(sutunNo);
        }
        return hucre;
    }

    private void metinYaz(Sheet sayfa, int satirNo, int sutunNo, String deger) {
        if (deger == null || deger.isBlank()) {
            return;
        }
        hucreOlustur(sayfa, satirNo, sutunNo).setCellValue(deger);
    }

    private void sayiYaz(Sheet sayfa, int satirNo, int sutunNo, BigDecimal deger) {
        if (deger == null) {
            return;
        }
        hucreOlustur(sayfa, satirNo, sutunNo).setCellValue(deger.doubleValue());
    }

    private record BlokVerisi(String tedarikciAdi, String marka, BigDecimal birimFiyat,
                              String odemeVadesi, String teslimYeri, String teslimSuresi, String notlar) {
    }

    private record FtfVerisi(String marka, BigDecimal birimFiyat, String odemeVadesi,
                             String teslimSuresi, String teslimYeri, boolean cokluFiyat) {
    }
}
