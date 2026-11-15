import pathlib

path = pathlib.Path(r'backend/src/main/java/com/musfar/talep/service/TalepService.java')
# append rest of methods
rest = r"""

    @Transactional(readOnly = true)
    public List<TalepYaniti> kuyrukListele(String durum, String birim, String arama) {
        String aramaNorm = (arama == null || arama.isBlank()) ? null : arama.trim().toLowerCase(Locale.ROOT);
        String birimNorm = (birim == null || birim.isBlank()) ? null : birim.trim();
        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt");
        return talepler.findBySilindiFalse(sort).stream()
                .filter(t -> kuyrukDurumuIcerir(t, durum))
                .filter(t -> birimNorm == null || birimNorm.equals(t.getBirim()))
                .filter(t -> aramaNorm == null
                        || (t.getBaslik() != null && t.getBaslik().toLowerCase(Locale.ROOT).contains(aramaNorm))
                        || (t.getAciklama() != null && t.getAciklama().toLowerCase(Locale.ROOT).contains(aramaNorm))
                        || (t.getBirim() != null && t.getBirim().toLowerCase(Locale.ROOT).contains(aramaNorm)))
                .sorted(Comparator.comparingInt(t -> t.getSira() == null ? Integer.MAX_VALUE : t.getSira()))
                .map(t -> yanit(t, false))
                .toList();
    }

    private boolean kuyrukDurumuIcerir(Talep talep, String durum) {
        boolean bekleyen = talep.getDurum() == Durum.ONAYLANDI && !talep.isSatinAlindiMi();
        boolean satinAlinan = talep.getDurum() == Durum.SATIN_ALINDI;
        boolean teslimEdilen = talep.getDurum() == Durum.TESLIM_EDILDI;
        if (!bekleyen && !satinAlinan && !teslimEdilen) {
            return false;
        }
        if (durum == null || durum.isBlank()) {
            return true;
        }
        String d = durum.trim();
        return switch (d) {
            case "BEKLIYOR" -> bekleyen;
            case "SATIN_ALINDI" -> satinAlinan;
            case "TESLIM_EDILDI" -> teslimEdilen;
            default -> false;
        };
    }

    @Transactional
    public void kuyrukSirala(Map<Long, Integer> siralar) {
        if (siralar == null || siralar.isEmpty()) {
            return;
        }
        for (Map.Entry<Long, Integer> e : siralar.entrySet()) {
            Talep talep = bul(e.getKey());
            talep.setSira(e.getValue());
            talepler.save(talep);
        }
        talepler.flush();
    }

    @Transactional(readOnly = true)
    public SatinAlmaOzet satinAlmaOzet() {
        Sort sort = Sort.by(
                Sort.Order.asc("sira").nullsLast(),
                Sort.Order.desc("createdAt")
        );
        List<Talep> kuyruk = talepler.findBySilindiFalse(sort).stream()
                .filter(t -> (t.getDurum() == Durum.ONAYLANDI && !t.isSatinAlindiMi())
                        || t.getDurum() == Durum.SATIN_ALINDI
                        || t.getDurum() == Durum.TESLIM_EDILDI)
                .toList();
        BigDecimal toplam = kuyruk.stream()
                .map(t -> t.getTutarTahmini() == null ? BigDecimal.ZERO : t.getTutarTahmini())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long bekleyen = kuyruk.stream().filter(t -> t.getDurum() == Durum.ONAYLANDI && !t.isSatinAlindiMi()).count();
        long satinAlinan = kuyruk.stream().filter(t -> t.getDurum() == Durum.SATIN_ALINDI).count();
        long teslimEdilen = kuyruk.stream().filter(t -> t.getDurum() == Durum.TESLIM_EDILDI).count();
        return new SatinAlmaOzet(toplam, bekleyen, satinAlinan, teslimEdilen);
    }

    private void satinAlmaYetkisi(Kullanici kullanici) {
        if (kullanici.getRol() != Rol.SATIN_ALMA && kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
        }
    }

    @Transactional
    public void sil(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = bul(id);
        boolean admin = kullanici.getRol() == Rol.ADMIN;
        boolean sahibi = talep.getTalepEdenId().equals(kullanici.getId());
        if (!admin && !sahibi) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.silmeYetkisiz");
        }
        if (!admin && talep.getDurum() != Durum.YENI) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.silmeDurum");
        }
        talep.setSilindi(true);
        talep.setSilinmeTarihi(LocalDateTime.now());
        talep.setSilenId(kullanici.getId());
        talep.setSilenAd(kullanici.getAdSoyad());
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_SILINDI, kaydedilen, kullanici, null));
    }

    @Transactional
    public TalepYaniti geriYukle(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = talepler.findByIdAndSilindiTrue(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));
        boolean admin = kullanici.getRol() == Rol.ADMIN;
        boolean silen = talep.getSilenId() != null && talep.getSilenId().equals(kullanici.getId());
        if (!admin && !silen) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.geriYuklemeYetkisiz");
        }
        talep.setSilindi(false);
        talep.setSilinmeTarihi(null);
        talep.setSilenId(null);
        talep.setSilenAd(null);
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_GERI_YUKLENDI, kaydedilen, kullanici, null));
        return yanit(kaydedilen, false);
    }

    @Transactional
    public void kaliciSil(Long id, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        Talep talep = talepler.findByIdAndSilindiTrue(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));
        if (kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.kaliciSilmeYetkisiz");
        }
        String dosyaAdi = talep.getFotoYolu();
        talepler.delete(talep);
        talepler.flush();
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_KALICI_SILINDI, talep, kullanici, null));
        if (dosyaAdi != null && !dosyaAdi.isBlank()) {
            olayYayinlayici.publishEvent(new TalepDosyaSilmeOlayi(dosyaAdi));
        }
    }

    @Transactional
    public void copKutusuTopluSil(List<Long> talepIdleri, Long kullaniciId) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        if (kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.kaliciSilmeYetkisiz");
        }
        List<Long> hedefIdler;
        if (talepIdleri == null || talepIdleri.isEmpty()) {
            hedefIdler = talepler.findBySilindiTrue(Sort.unsorted()).stream().map(Talep::getId).toList();
        } else {
            hedefIdler = talepIdleri;
        }
        for (Long tid : hedefIdler) {
            Talep talep = talepler.findByIdAndSilindiTrue(tid)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));
            String dosyaAdi = talep.getFotoYolu();
            talepler.delete(talep);
            olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_KALICI_SILINDI, talep, kullanici, null));
            if (dosyaAdi != null && !dosyaAdi.isBlank()) {
                olayYayinlayici.publishEvent(new TalepDosyaSilmeOlayi(dosyaAdi));
            }
        }
        talepler.flush();
    }

    @Transactional
    public TalepYaniti olustur(Long kullaniciId,
                               String baslik,
                               String aciklama,
                               String kategori,
                               BigDecimal tutarTahmini,
                               Integer miktar,
                               Aciliyet aciliyet,
                               String tedarikciButce,
                               String yorumEksikBilgi,
                               MultipartFile foto) {
        Kullanici kullanici = kimlikServisi.bul(kullaniciId);
        String baslikT = baslik == null ? "" : baslik.trim();
        String aciklamaT = aciklama == null ? "" : aciklama.trim();
        if (baslikT.length() < 3 || baslikT.length() > 120) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.baslikUzunluk");
        }
        if (aciklamaT.length() < 5 || aciklamaT.length() > 1000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.aciklamaUzunluk");
        }
        if (tutarTahmini != null && tutarTahmini.signum() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.tutarNegatif");
        }
        Kategori kat;
        try {
            kat = Kategori.valueOf(kategori == null ? "" : kategori.trim());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "talep.kategoriGecersiz");
        }
        boolean mukerrer = false;
        if (aciliyet != null) {
            LocalDateTime sinir = LocalDateTime.now().minusHours(24);
            List<Talep> benzer = talepler.findByBaslikAndTalepEdenIdAndAciliyetAndCreatedAtAfterAndSilindiFalse(
                    baslikT, kullanici.getId(), aciliyet, sinir);
            mukerrer = !benzer.isEmpty();
        }
        DosyaDeposu.KayitliDosya kayitli = dosyaDeposu.kaydet(foto);
        Talep talep = new Talep();
        talep.setBaslik(baslikT);
        talep.setAciklama(aciklamaT);
        talep.setKategori(kat);
        talep.setDurum(Durum.YENI);
        talep.setTalepEdenId(kullanici.getId());
        talep.setTalepEdenAd(kullanici.getAdSoyad());
        talep.setBirim(kullanici.getBirim());
        talep.setTutarTahmini(tutarTahmini);
        talep.setMiktar(miktar);
        talep.setAciliyet(aciliyet);
        talep.setTedarikciButce(tedarikciButce);
        talep.setYorumEksikBilgi(yorumEksikBilgi);
        talep.setMukerrerUyarisiGonderildiMi(mukerrer);
        if (kayitli != null) {
            talep.setFotoYolu(kayitli.yeniAd());
            talep.setFotoAdi(kayitli.orijinalAd());
        }
        Talep kaydedilen = talepler.saveAndFlush(talep);
        olayYayinlayici.publishEvent(TalepOlayi.olustur(TalepOlayTuru.TALEP_OLUSTURULDU, kaydedilen, kullanici, null));
        return yanit(kaydedilen, mukerrer);
    }

    @Transactional(readOnly = true)
    public FotoCevabi foto(Long id) {
        Talep talep = bul(id);
        if (talep.getFotoYolu() == null || talep.getFotoYolu().isBlank()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "talep.fotoYok");
        }
        Resource kaynak = dosyaDeposu.yukle(talep.getFotoYolu());
        String tur = dosyaDeposu.icerikTuru(talep.getFotoYolu());
        return new FotoCevabi(kaynak, tur);
    }

    private void pazarArastirmaYetkisi(Kullanici kullanici) {
        if (kullanici.getRol() != Rol.SATIN_ALMA && kullanici.getRol() != Rol.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
        }
    }

    private void amirOnayYetkisi(Kullanici kullanici, Talep talep) {
        if (kullanici.getRol() == Rol.ADMIN) {
            return;
        }
        if (kullanici.getRol() == Rol.BIRIM_AMIRI && kullanici.getBirim() != null
                && kullanici.getBirim().equals(talep.getBirim())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
    }

    private byte[] satinAlmaFormuPdfOlustur(Talep talep) {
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
            String bugun = LocalDate.now().format(df);
            String belgeNo = "SAF-" + talep.getId() + "-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));

            PdfPTable ust = new PdfPTable(2);
            ust.setWidthPercentage(100f);
            ust.setWidths(new float[]{68f, 32f});

            PdfPCell sol = new PdfPCell();
            sol.setBorder(Rectangle.BOX);
            sol.setPadding(10f);
            sol.setVerticalAlignment(Element.ALIGN_MIDDLE);
            sol.addElement(new Paragraph("MUSFAR", baslikFont));
            sol.addElement(new Paragraph("SATIN ALMA / TEKLİF DEĞERLENDİRME FORMU", bolumFont));
            sol.addElement(new Paragraph("Karşı kuruma gönderilecek resmi satın alma formu", kucukFont));

            PdfPCell sag = new PdfPCell();
            sag.setBorder(Rectangle.BOX);
            sag.setPadding(10f);
            sag.addElement(new Paragraph("Belge No: " + belgeNo, degerFont));
            sag.addElement(new Paragraph("Belge Tarihi: " + bugun, degerFont));
            sag.addElement(new Paragraph("Talep No: " + deger(talep.getId()), degerFont));
            sag.addElement(new Paragraph("Talep Durumu: " + etiketliDurum(talep.getDurum()), degerFont));

            ust.addCell(sol);
            ust.addCell(sag);
            ust.setSpacingAfter(12f);
            belge.add(ust);

            belge.add(bolumBaslikTablo("TALEP BİLGİLERİ", bolumFont));
            PdfPTable talepTablo = bilgiTablosu();
            bilgiSatiri(talepTablo, "Talep No", deger(talep.getId()), "Oluşturma Tarihi",
                    talep.getCreatedAt() == null ? "-" : talep.getCreatedAt().format(dtf), etiketFont, degerFont);
            bilgiSatiri(talepTablo, "Başlık", deger(talep.getBaslik()), "Durum",
                    etiketliDurum(talep.getDurum()), etiketFont, degerFont);
            bilgiSatiri(talepTablo, "Talep Eden", deger(talep.getTalepEdenAd()), "Birim",
                    deger(talep.getBirim()), etiketFont, degerFont);
            bilgiSatiri(talepTablo, "Kategori", etiketliKategori(talep.getKategori()), "Aciliyet",
                    talep.getAciliyet() == null ? "Belirtilmedi" : talep.getAciliyet().name(), etiketFont, degerFont);
            bilgiSatiri(talepTablo, "Miktar", deger(talep.getMiktar()), "Tahmini Tutar",
                    tutarPdf(talep.getTutarTahmini()), etiketFont, degerFont);
            aciklamaSatiri(talepTablo, "Açıklama", deger(talep.getAciklama()), etiketFont, degerFont);
            talepTablo.setSpacingAfter(10f);
            belge.add(talepTablo);

            belge.add(bolumBaslikTablo("TEDARİKÇİ / FİRMA VE TEKLİF BİLGİLERİ", bolumFont));
            PdfPTable teklifTablo = bilgiTablosu();
            List<String[]> tedarikciBilgileri = tedarikciSatirlari(talep);
            if (tedarikciBilgileri.isEmpty()) {
                aciklamaSatiri(teklifTablo, "Firma / Yetkili / İletişim", "Belirtilmedi", etiketFont, degerFont);
            } else {
                for (int i = 0; i < tedarikciBilgileri.size(); i++) {
                    String[] s = tedarikciBilgileri.get(i);
                    String baslik = tedarikciBilgileri.size() == 1 ? "Firma Adı" : ("Firma " + (i + 1));
                    bilgiSatiri(teklifTablo, baslik, deger(s[0]), "Yetkili Kişi / İsim", deger(s[1]), etiketFont, degerFont);
                    aciklamaSatiri(teklifTablo, "İletişim Bilgisi", deger(s[2]), etiketFont, degerFont);
                }
            }
            bilgiSatiri(teklifTablo, "Teklif Fiyatı", tutarPdf(talep.getTeklifFiyati()), "Miktar",
                    deger(talep.getMiktar()), etiketFont, degerFont);
            bilgiSatiri(teklifTablo, "Teslim Süresi", deger(talep.getTeklifTeslimSuresi()), "Form Durumu",
                    etiketliFormDurumu(talep.getSatinAlmaFormuDurumu()), etiketFont, degerFont);
            aciklamaSatiri(teklifTablo, "Teklif Notu", deger(talep.getTeklifNotu()), etiketFont, degerFont);
            teklifTablo.setSpacingAfter(10f);
            belge.add(teklifTablo);

            belge.add(bolumBaslikTablo("ONAY / DURUM BİLGİLERİ", bolumFont));
            PdfPTable onayTablo = bilgiTablosu();
            bilgiSatiri(onayTablo, "Talep Onayı", deger(talep.getKararVerenAd()), "Onay Tarihi",
                    talep.getKararTarihi() == null ? "Belirtilmedi" : talep.getKararTarihi().format(dtf), etiketFont, degerFont);
            bilgiSatiri(onayTablo, "Amir Onay Tarihi",
                    talep.getAmirOnayTarihi() == null ? "Belirtilmedi" : talep.getAmirOnayTarihi().format(dtf),
                    "Talep Onay Notu", deger(talep.getKararNotu()), etiketFont, degerFont);
            aciklamaSatiri(onayTablo, "Amir Onay/Red Notu", deger(talep.getAmirOnayNotu()), etiketFont, degerFont);
            aciklamaSatiri(onayTablo, "Red Gerekçesi", deger(talep.getRedGerekcesi()), etiketFont, degerFont);
            onayTablo.setSpacingAfter(12f);
            belge.add(onayTablo);

            belge.add(bolumBaslikTablo("İMZA / ONAY ALANLARI", bolumFont));
            PdfPTable imza = new PdfPTable(3);
            imza.setWidthPercentage(100f);
            imza.setWidths(new float[]{34f, 33f, 33f});
            imzaHucre(imza, "Hazırlayan (Satın Alma)\n\nAd Soyad / Ünvan:\n\nİmza:\n\nTarih:", degerFont);
            imzaHucre(imza, "Onaylayan (Birim Amiri / Yetkili)\n\nAd Soyad / Ünvan:\n\nİmza:\n\nTarih:", degerFont);
            imzaHucre(imza, "Karşı Kurum Yetkilisi\n\nFirma / Ad Soyad / Ünvan:\n\nİmza / Kaşe:\n\nTarih:", degerFont);
            imza.setSpacingAfter(10f);
            belge.add(imza);

            Paragraph alt = new Paragraph("Bu belge " + talep.getId() + " numaralı talep için sistem üzerinden "
                    + LocalDateTime.now().format(dtf) + " tarihinde oluşturulmuştur.", kucukFont);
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
        try (InputStream is = TalepService.class.getResourceAsStream("/fonts/arial.ttf")) {
            if (is != null) {
                byte[] bytes = is.readAllBytes();
                BaseFont bf = BaseFont.createFont("embedded.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null);
                return new Font(bf, boyut, stil);
            }
        } catch (Exception ignored) {
        }
        return new Font(Font.HELVETICA, boyut, stil);
    }

    private List<String[]> tedarikciSatirlari(Talep talep) {
        List<String[]> satirlar = new ArrayList<>();
        List<TalepTedarikci> iliskiler = talepTedarikciler.findByTalepIdOrderByTeklifIstemeTarihiDesc(talep.getId());
        for (TalepTedarikci iliski : iliskiler) {
            Tedarikci t = tedarikciler.findById(iliski.getTedarikciId()).orElse(null);
            if (t != null) {
                String yetkili = (t.getYetkiliKisi() == null || t.getYetkiliKisi().isBlank()) ? "Belirtilmedi" : t.getYetkiliKisi().trim();
                satirlar.add(new String[]{deger(t.getAd()), yetkili, deger(t.getIletisimBilgisi())});
            }
        }
        if (satirlar.isEmpty() && talep.getTedarikciListesi() != null && !talep.getTedarikciListesi().isBlank()) {
            satirlar.add(new String[]{deger(talep.getTedarikciListesi()), "Belirtilmedi", "-"});
        }
        return satirlar;
    }

    private String tutarPdf(BigDecimal tutar) {
        if (tutar == null) {
            return "-";
        }
        DecimalFormatSymbols s = new DecimalFormatSymbols(new Locale("tr", "TR"));
        s.setGroupingSeparator('.');
        s.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0.00", s);
        return df.format(tutar) + " TL";
    }

    private String deger(Object o) {
        if (o == null) {
            return "-";
        }
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? "-" : s;
    }

    private String etiketliDurum(Durum durum) {
        if (durum == null) {
            return "-";
        }
        return switch (durum) {
            case YENI -> "Yeni";
            case ONAY_BEKLIYOR -> "Onay Bekliyor";
            case ONAYLANDI -> "Onaylandı";
            case REDDEDILDI -> "Reddedildi";
            case SATIN_ALINDI -> "Satın Alındı";
            case TESLIM_EDILDI -> "Teslim Edildi";
        };
    }

    private String etiketliKategori(Kategori kategori) {
        if (kategori == null) {
            return "-";
        }
        return switch (kategori) {
            case SARF_MALZEME -> "Sarf Malzeme";
            case KIRTASIYE -> "Kırtasiye";
            case IT_EKIPMAN -> "IT Ekipman";
            case ATOLYE_IG -> "Atölye / İSG";
            case TEMIZLIK -> "Temizlik";
            case DIGER -> "Diğer";
        };
    }

    private String etiketliFormDurumu(SatinAlmaFormuDurumu durum) {
        if (durum == null) {
            return "Beklemede";
        }
        return switch (durum) {
            case BEKLIYOR -> "Beklemede";
            case TEKLIF_GONDERILDI -> "Teklif Gönderildi";
            case TEKLIF_ALINDI -> "Teklif Alındı";
            case AMIR_ONAYI_BEKLIYOR -> "Amir Onayı Bekleniyor";
            case ONAYLANDI -> "Onaylandı";
            case REDDEDILDI -> "Reddedildi";
            case TESLIM_EDILDI -> "Teslim Edildi";
        };
    }

    private String kisalt(String metin, int max) {
        if (metin == null) {
            return null;
        }
        if (metin.length() <= max) {
            return metin;
        }
        return metin.substring(0, Math.max(0, max - 1)) + "…";
    }

    private Talep bul(Long id) {
        return talepler.findByIdAndSilindiFalse(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "talep.bulunamadi"));
    }

    private void kararYetkisi(Kullanici kullanici, Talep talep) {
        if (kullanici.getRol() == Rol.ADMIN) {
            return;
        }
        if (kullanici.getRol() == Rol.BIRIM_AMIRI && kullanici.getBirim() != null
                && kullanici.getBirim().equals(talep.getBirim())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "talep.yetkisiz");
    }

    private void kararDurumuKontrol(Talep talep) {
        if (talep.getDurum() != Durum.YENI && talep.getDurum() != Durum.ONAY_BEKLIYOR) {
            throw new ApiException(HttpStatus.CONFLICT, "talep.durumUygunDegil");
        }
    }

    private CopKutusuTalebi copYaniti(Talep talep) {
        return new CopKutusuTalebi(
                talep.getId(),
                talep.getBaslik(),
                talep.getAciklama(),
                talep.getKategori() == null ? null : talep.getKategori().name(),
                talep.getDurum() == null ? null : talep.getDurum().name(),
                talep.getTalepEdenId(),
                talep.getTalepEdenAd(),
                talep.getBirim(),
                talep.getTutarTahmini(),
                fotoUrl(talep),
                talep.getCreatedAt(),
                talep.getSilinmeTarihi(),
                talep.getSilenId(),
                talep.getSilenAd()
        );
    }

    private String fotoUrl(Talep talep) {
        if (talep.getFotoYolu() == null || talep.getFotoYolu().isBlank()) {
            return null;
        }
        return "/api/talepler/" + talep.getId() + "/foto";
    }

    private TalepYaniti yanit(Talep talep, boolean mukerrerUyarisi) {
        return new TalepYaniti(
                talep.getId(),
                talep.getBaslik(),
                talep.getAciklama(),
                talep.getKategori() == null ? null : talep.getKategori().name(),
                etiketliKategori(talep.getKategori()),
                talep.getDurum() == null ? null : talep.getDurum().name(),
                etiketliDurum(talep.getDurum()),
                talep.getTalepEdenId(),
                talep.getTalepEdenAd(),
                talep.getBirim(),
                talep.getTutarTahmini(),
                fotoUrl(talep),
                talep.getFotoAdi(),
                talep.getCreatedAt(),
                talep.getUpdatedAt(),
                talep.getKararVerenId(),
                talep.getKararVerenAd(),
                talep.getKararTarihi(),
                talep.getKararNotu(),
                talep.getRedGerekcesi(),
                talep.isSatinAlindiMi(),
                talep.isTeslimEdildiMi(),
                talep.getSatinAlmaTarihi(),
                talep.getTeslimTarihi(),
                talep.getSatinAlanId(),
                talep.getSatinAlanAd(),
                talep.getTeslimEdenId(),
                talep.getTeslimEdenAd(),
                talep.getOnay2Id(),
                talep.getOnay2Tarihi(),
                talep.getMiktar(),
                talep.getAciliyet() == null ? null : talep.getAciliyet().name(),
                talep.getTedarikciButce(),
                talep.getYorumEksikBilgi(),
                mukerrerUyarisi,
                null,
                talep.getSatinAlmaFormuDurumu() == null ? null : talep.getSatinAlmaFormuDurumu().name(),
                talep.getTedarikciListesi(),
                talep.getTeklifFiyati(),
                talep.getTeklifTeslimSuresi(),
                talep.getTeklifNotu(),
                talep.getSatinAlmaFormuDokumu(),
                talep.getAmirOnayTarihi(),
                talep.getAmirOnayNotu()
        );
    }

    public record FotoCevabi(Resource kaynak, String icerikTuru) {
    }
}
"""
path.open('a', encoding='utf-8').write(rest)
print('done', path.stat().st_size)
