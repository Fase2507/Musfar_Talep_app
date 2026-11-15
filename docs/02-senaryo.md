# Senaryo — Talep Akışı

## Hedef akış (faz 2 tam hali)

```
Çalışan talep açar (başlık + açıklama + opsiyonel fotoğraf)
  → Sınıflandırma (kategori, birim; duplikat uyarısı)
  → Birim amiri onayı / reddi (ret gerekçesi zorunlu)
  → Satın alma kuyruğu → tedarikçi/sipariş
  → Teslim → talep sahibine bildirim → kapanış
  → Aylık özet raporu
```

- Onay ve satın alma adımları **insan elindedir**; otomatik değildir.
- Faz 2 fikri: çok tekrarlayan talepler (tuvalet peçetesi, karton bardak) için
  bütçe limitli **otomatik sipariş modu** — bankacılıktaki otomatik fatura talimatı
  gibi. MVP dışıdır; veri modeli ve API bunu destekleyecek şekilde tasarlanır.

## MVP akışı (bu görev)

```
Giriş (demo hesap)
  → Talep listesi (filtre: durum, kategori, arama)
  → Yeni talep formu (başlık, açıklama, kategori, tahmini tutar, fotoğraf)
  → Kaydet → talep YENI durumunda oluşur
  → Talep detayı (tüm alanlar + fotoğraf)
```

## Örnek ticket seti (prova)

| # | Talep | Talep eden | Kategori | Durum (demo) | Beklenen davranış |
|---|-------|------------|----------|--------------|-------------------|
| 1 | "Tuvalet peçetesi bitti" (2. kat kadın tuvaleti, dolap boş) | Elif Yılmaz | Temizlik | Yeni | Fotoğraflı kayıt; hızlı görünür |
| 2 | "Kahve makinesi için karton bardak" | Burak Şen | Sarf Malzeme | Onay Bekliyor | Tekrarlayan sarf (H1) |
| 3 | "IT: 2 adet kablosuz klavye" | Onur Çelik | IT Ekipman | Yeni | Kategori IT'ye yönlenir |
| 4 | "Atölye için nitril eldiven (L)" | Hakan Arslan | Atölye/İG | Yeni | İş güvenliği önceliği |
| 5 | "A4 fotokopi kağıdı 5 koli" | Merve Aydın | Kırtasiye | Onaylandı | Toplu alım (demo durum) |
| 6 | "Peçete bitti" (aynı gün, farklı kişi) | Merve Aydın | Temizlik | Yeni | Duplikat tespiti (H2) |
| 7 | "Toner" (açıklama yok) | Onur Çelik | IT Ekipman | Yeni | Eksik bilgi → açıklama zorunlu |
| 8 | "Toplantı odası için 65\" ekran" (9.500 TL) | Selin Koç | Diğer | Yeni | Eşik üstü (H5) |
| 9 | "Servis bekleyen araç için acil yağ" | Burak Şen | Atölye/İG | Yeni | Acil kanal adayı (H6) |
| 10 | "Fotoğrafla raf durumu: dezenfektan azaldı" | Elif Yılmaz | Temizlik | Yeni | Fotoğraf karar kanıtı (H3) |

## Kenar durumlar

| Durum | Beklenen |
|-------|----------|
| Başlık 3 karakterden kısa | 400 + açıklayıcı hata |
| Açıklama 5 karakterden kısa | 400 + açıklayıcı hata |
| Geçersiz kategori | 400 + "Geçersiz kategori" |
| JPEG/PNG/WEBP dışı dosya | 400 + format hatası |
| 5 MB üzeri fotoğraf | 413 + boyut hatası |
| Giriş yapmadan talep açma | 401 |
| Var olmayan talep detayı | 404 |
| Fotoğrafsız talep | Sorunsuz kayıt |
| Türkçe karakterli başlık/açıklama | Bozulmadan saklanır ve gösterilir |

## Demo durumlar hakkında

MVP'de onay akışı olmadığı için API yalnızca `YENI` durumunda talep üretir.
Seed verisindeki diğer durumlar yalnızca arayüz gösterimi içindir; faz 2'de gerçek
akış eklendiğinde bu durumlar API tarafından yönetilecektir.
