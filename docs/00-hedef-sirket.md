# Hedef Şirket Kartı — Musfar Merkez Ofis (prova)

## Kaynak

Gerçek referans: **Musfar Otomotiv A.Ş.** (Afyonkarahisar) — 1960'tan beri ticari araç
satış/servis (MAN, TEMSA-FUSO), üstyapı (kaporta, boya, yedek parça, mekanik,
elektronik), akaryakıt bayiliği ve teknoloji grubu şirketleri. Web sitesi:
https://www.musfarman.com.tr/

Prova için şirketin **merkez ofis / beyaz yaka** katmanı kurgusallaştırılmıştır.
Gerçek kişi, müşteri, tedarikçi ve fiyat verisi kullanılmaz; isimler kurgusaldır.

## Prova şirketi

| Alan | Değer |
|------|-------|
| Ad | Musfar Merkez Ofis (kurgusal) |
| Lokasyon | Afyonkarahisar, tek lokasyon |
| Çalışan | ~50 (ofis + atölye koordinasyonu) |
| İş modeli | Ticari araç satış/servis + üstyapı + grup şirketleri desteği |
| Sorun | Satın alma talepleri WhatsApp, sözlü ricа ve e-posta arasında dağılıyor; izlenebilirlik yok |

## Departmanlar (prova kapsamı)

| Departman | Kişi | Tipik talepler |
|-----------|------|----------------|
| İdari İşler | 8 | Temizlik/sarf, kırtasiye, ofis ekipmanı |
| İnsan Kaynakları | 4 | Kırtasiye, etkinlik malzemesi, İG ekipmanı |
| Bilgi İşlem (IT) | 5 | Klavye, monitör, toner, lisans |
| Muhasebe / Finans | 7 | Kırtasiye, arşiv malzemesi, fatura sarfı |
| Satın Alma | 4 | Talepleri karşılar, tedarikçi/sipariş yönetir |
| Servis Koordinasyon | 10 | Atölye sarfı (eldiven, maske, yağ), parça takibi |
| Satış | 9 | Katalog, numune, müşteri ikramı |
| Yönetim | 3 | Onay, bütçe |

## Roller ve yetkiler

| Rol | Yetki (MVP) | Yetki (faz 2) |
|-----|-------------|----------------|
| Çalışan | Talep açar, kendi talebini görür | Aynı |
| Birim Amiri | Talepleri görür | Onaylar / reddeder (gerekçeli) |
| Satın Alma | Talepleri görür | Kuyruk yönetimi, sipariş durumu |
| Yönetici (Admin) | Tüm talepleri görür | Raporlama |

## Kurgusal personel

| # | Ad Soyad | E-posta | Rol | Birim |
|---|----------|---------|-----|-------|
| 1 | Elif Yılmaz | elif@musfar.local | Çalışan | İdari İşler |
| 2 | Burak Şen | burak@musfar.local | Çalışan | Servis Koordinasyon |
| 3 | Merve Aydın | merve@musfar.local | Çalışan | Muhasebe |
| 4 | Onur Çelik | onur@musfar.local | Çalışan | IT |
| 5 | Murat Demir | murat@musfar.local | Birim Amiri | İdari İşler |
| 6 | Zeynep Kaya | zeynep@musfar.local | Satın Alma | Satın Alma |
| 7 | Hakan Arslan | hakan@musfar.local | Birim Amiri | Servis Koordinasyon |
| 8 | Selin Koç | selin@musfar.local | Yönetici | Yönetim |

Tüm demo hesapların şifresi: `1234` (yalnızca prova ortamı).

## Sözlük

- **Talep / ticket:** Bir çalışanın eksik malzeme veya hizmet için açtığı kayıt.
- **Kategori:** Talebin türü (sarf, kırtasiye, IT, atölye/İG, temizlik, diğer).
- **Durum:** Talebin akıştaki anlık konumu.
- **Onay eşiği:** Belirli tutarın üzerindeki taleplerde ikinci onay gerektiren sınır
  (varsayım: 5.000 TL — faz 2'de uygulanacak, prova bulgularıyla revize edilecek).

---

## Güncelleme — 2026-11-17 (durum: faz 1 + faz 2a/2b + pazar araştırması çalışıyor)

Bu bölüm 2026-11-17 itibarıyla güncel durumu yansıtır; yukarıdaki kart, projenin
başlangıç kurgusu olarak korunmuştur. Güncel ayrıntı: `docs/current_situation.md`.

**Uygulamaya geçenler (orijinal karta göre değişenler):**
- Rol tablosundaki "yetki (faz 2)" tahminlerinin tamamı artık gerçek: Çalışan talep
  açar (miktar/aciliyet/talep kalitesi alanlarıyla), Birim Amiri gerekçeli onay/red
  verir, Satın Alma kuyruk + pazar araştırması + tedarikçi yazışması yönetir,
  Admin tümünü görür. Ayrıca tüm roller (SATIN_ALMA dahil) yeni talep açabilir.
- 5.000 TL ikinci onay eşiği **uygulandı** (5.000 TL üzeri satın alımda ikinci onay).
- Satın alma kuyruğu, pazar araştırması (tedarikçi seçimi, teklif, satın alma
  formu, amir onayı) ve **tedarikçiye form e-posta akışı** çalışıyor.
- Tedarikçi yönetimi: CRUD + sektör filtresi + talep-tedarikçi M2M. V14 ile 4
  **gerçek tedarikçi** eklendi (gerçek Gmail adresleri; prova kurgusu dışındaki tek
  gerçek veri — canlıda gönderim yalnız kullanıcı tetiklemesiyle).

**Sözlüğe eklenen kavramlar:**
- **Pazar araştırması:** Onaylı talep için tedarikçilere form gönderme, teklif toplama, form oluşturma.
- **Satın Alma Formu / Yazışma:** Tedarikçiyle e-posta üzerinden dolaşan, imzalı geri gelen, amir kararına sunulan belge; izleme `/form-onaylar` sekmesinde.
- **Talep kalitesi:** miktar, aciliyet (DÜŞÜK/ORTA/YÜKSEK), tedarikçi/bütçe, yorum — talep açılışında (V9).

**Prova şirketine eklenen yeni yüzeyler:**
- Web: `/satin-alma/pazar-arastirma`, `/tedarikciler`, `/form-onaylar`, `/talep/:id/satin-alma-formu?print=1` (yazdırılabilir form), çöp kutusu, hesap yönetimi.
- Mobil: Flutter iskeleti (M01) kuruldu — `mobile/musfar_mobil`, login + secure storage; saha çalışanları için (atölye, servis) M02+ ile talep listesi/kamera planlı.

**Hâlâ kurgusal olanlar:** personel isimleri, tutarlar, talep içerikleri. Gerçek
kişi/veri kullanılmıyor (dışında: yukarıdaki 4 gerçek tedarikçi e-postası).
