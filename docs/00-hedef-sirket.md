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
