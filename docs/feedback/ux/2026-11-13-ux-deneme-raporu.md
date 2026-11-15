# UX Deneme Raporu — Tüm Personalar

Tarih: 2026-11-13  
Ortam: http://localhost:5173 (Vite) ve http://localhost:3000 (Docker konteyneri), backend/MySQL Docker'da ayakta.  
Test yöntemi: Playwright e2e senaryoları (masaüstü + mobil 375px), ekran görüntüleri `docs/feedback/ekranlar/` altına kaydedildi.  
Kod değişikliği yapılmadı; yalnız arayüz üzerinde canlı deneme ve raporlama.

---

## 1. ÇALIŞAN — Elif Yılmaz (id1, İdari İşler)

### Ne yapıldı
Giriş yapıldı (önce hatalı şifreyle, sonra doğru şifreyle), varsayılan "Kendi taleplerim" görünümü incelendi, "Tüm talepler"e geçiş yapıldı, yeni talep formu açıldı (gönderilmedi), dil TR/EN değiştirildi, mobilde (375px) liste ve detay denendi.

### Ne görüldü
- Giriş ekranında demo hesap bilgileri anlaşılır; hatalı şifrede "E-posta veya şifre hatalı." Türkçe mesajı veriliyor.
- Varsayılan görünüm "Kendi taleplerim"; sadece Elif'e ait kayıtlar listeleniyor, başka birim/kişi karışmıyor.
- Liste tek sayfa, 81 kayıt; test kayıtları ("Prova talebi", "MATRIS", "YETKI") gerçek talepleri ezmiş.
- Her kartta sadece durum rozeti görünüyor ("Yeni", "Reddedildi", "Onaylandı"); süreç dil yok ("Amir onayında", "Bana geri döndü" gibi cümle yok).
- Reddedilen talepte gerekçe "Karar bilgisi"nde var ama fotoğraflı talepte bu bilgi kocaman fotoğrafın altında, iki ekran aşağıda.
- Karar verildikten sonra bana haber verilmiyor; 81 kart arasında rozet değişimini fark etmek zor. "Karar verenler" kısayolu yok.
- "Tüm talepler"de başkalarının talepleri görünüyor (doğru) ama "bu benim talebim" işareti yok.
- Mobilde üst barda sadece ad visible, rol/birim yazmıyor.
- Yeni talep formunda kısa başlık hatası sayfanın en altında çıkıyor, alan işaretlenmiyor; boş göndermede tarayıcının İngilizce uyarısı geliyor; dosya seçici "Choose File" (İngilizce) yazıyor.
- Dil değişimi TR/EN anında uygulanıyor, `<html lang>` güncelleniyor, yenilemede kalıyor (localStorage).

### Sorunlar

| Öncelik | Sorun | Ekran görüntüsü |
|---------|-------|-----------------|
| orta | Kendi talebinde sadece "Yeni" yazıyor; süreç durumu (amirime gitti mi, onaylandı mı, reddedildiyse neden) tek cümle yok. | `docs/feedback/ekranlar/ux2-elif-kendi-detay.png` |
| orta | Red gerekçesi fotoğrafın altında iki ekran aşağıda; "neden?" cevabı bulmak için sayfa sonuna inmek zor. | `docs/feedback/ekranlar/ux2-elif-reddedilen-detay.png` |
| orta | Karar verildiğinde bildirim yok; 81 kart arasında rozet değişimi takip edilmiyor, "karar verilenler" filtresi yok. | `docs/feedback/ekranlar/ux2-elif-liste.png` |
| düşük | "Tüm talepler"de "bu benim talebim" işareti yok; hangi kart benim, ilk bakışta belli değil. | `docs/feedback/ekranlar/ux2-elif-tum-talepler.png` |
| düşük | Mobilde üst barda rol/birim etiketi yok. | `docs/feedback/ekranlar/ux2-elif-mobil-liste.png` |
| düşük | Yeni talep formunda hata mesajı en altta, alan vurgusu yok, "Choose File" İngilizce. | `docs/feedback/ekranlar/ux2-elif-kisa-baslik.png` |
| düşük | Demo öncesi test verisi temizlenmeli; 81 kartın 80'ı test kaydı. | `docs/feedback/ekranlar/ux2-elif-liste.png` |

### Pozitif gözlemler
- Giriş hatası Türkçe ve anlaşılır.
- "Kendi taleplerim" varsayılanı doğru çalışıyor.
- Karar bilgisi (reddeden/onaylayan, tarih, gerekçe) detayda okunaklı.
- Başkasının talebinde karar butonu çıkmıyor (rol sınırı doğru).
- Dil değişimi kalıcı, `<html lang>` doğru.

### Öneri (kullanıcı diliyle)
- Talebimde "Amir onayında", "Onaylandı", "Reddedildi" gibi süreç dilini göster; "Yeni" tek başına kalmasın.
- Red gerekçesini fotoğrafın üstünde, durum rozetinin hemen yanında göster; "neden reddedildi?" için sayfa sonuna inmeyeyim.
- Listede "karar verildi" işareti ve "karar verilenler" filtresi olsun; tek tek taramayayım.
- Demo öncesi test kayıtları temizlensin.

---

## 2. BIRIM_AMIRI — Murat Demir (id5, İdari İşler)

### Ne yapıldı
Giriş yapıldı, varsayılan "Birimim (karar bekleyenler)" görünümü incelendi, fotoğraflı talep detayı açıldı, Onayla/Reddet alanı denenmesi (boş gerekçe, kısa gerekçe, geçerli gerekçeli red, onay), listeye dönüş, "Tüm talepler" geçişi, çapraz birim kontrolü (Hakan Arslan ile giriş), mobil 375×812'de onay ve red denendi.

### Ne görüldü
- Varsayılan görünüm "Birimim (karar bekleyenler)"; 34 kayıt, hepsi İdari İşler; başka birim karışmıyor.
- Onay akışı kısa: not yaz (opsiyonel) → Onayla → yeşil şerit, rozet "Onaylandı", karar veren/tarih/not görünür.
- Red akışı: boş gerekçede "Red gerekçesi en az 5 karakter olmalıdır." Türkçe uyarısı; geçerli gerekçede "Reddedildi" + gerekçe kaydedilir.
- Onayla ve Reddet aynı kartta, her zaman açık; "emin misiniz?" sorusu yok, geri alınamıyor. Mobilde önce büyük "Onayla" butonu, hemen altında red gerekçesi alanı; yanlışlıkla Onayla'ya basınca geri dönüş yok.
- Fotoğraflı talepte "Karar" alanı fotoğrafın altında iki ekran aşağıda; sayfa açıldığında butonları bulmak için indirmek zor.
- Filtrede "Tüm durumlar" yazıyor ama aslında sadece Yeni + Onay Bekliyor listeleniyor; "Onaylandı"yı seçince 26 kayıt geliyor. "Tüm durumlar" tüm durumlar değil.
- Karar verdikten sonra talep listeden kayboluyor (varsayılan yalnız karar bekleyenleri gösterir) ve "onayladım" iz kalmıyor. "Kararım kaydedildi mi?" diye Tüm talepler'e geçip aramak zor.
- Boş/kısa gerekçede Türkçe uyarı çıkıyor ama hatalı alan kırmızı çerçeveli değil; hangi alanın hatalı olduğu gözle takip edilmiyor.
- "Tüm talepler"de başka birimler aynı ızgarada; "benim birimim" vurgusu yok.
- Mobilde üst barda sadece ad yazıyor; "Birim Amiri • İdari İşler" etiketi görünmüyor.
- Liste tek sayfa, tarih sıralaması/sayfalama yok; en eski bekleyen üstte seçeneği yok.

### Sorunlar

| Öncelik | Sorun | Ekran görüntüsü |
|---------|-------|-----------------|
| yüksek | Onayla/Reddet aynı kartta tek tıkla karar veriliyor, onaydan önce onaylama yok, geri alınamıyor. Mobilde yanlış tıklama riski yüksek. | `docs/feedback/ekranlar/ux2-murat-mobil-red-form.png`, `docs/feedback/ekranlar/ux2-murat-detay-karar-gorunum.png` |
| orta | Fotoğraflı talepte karar alanı fotoğrafın altında iki ekran aşağıda; sayfa açıldığında "burada onaylayacak bir şey yok" izlenimi. | `docs/feedback/ekranlar/ux2-murat-detay-karar.png` |
| orta | "Tüm durumlar" etiketi yanıltıcı; sadece Yeni + Onay Bekliyor listeleniyor. | `docs/feedback/ekranlar/ux2-murat-filtre-celiski.png` |
| orta | Karar sonrası listeye dönünce talep kayboluyor, "kaydedildi mi" iz yok; tekrar aramak zor. | `docs/feedback/ekranlar/ux2-murat-liste-karar-sonrası.png` |
| düşük | Hatalı alan kırmızı çerçeveli değil, uyarı şeridi üstte; hangi alanın hatalı olduğu anlaşılmıyor. | `docs/feedback/ekranlar/ux2-murat-red-bos-gerekce.png`, `docs/feedback/ekranlar/ux2-murat-mobil-red-bos-uyari.png` |
| düşük | "Tüm talepler"de birim vurgusu yok; hangi iş bana ait, ilk bakışta belli değil. | `docs/feedback/ekranlar/ux2-murat-tum-talepler.png` |
| düşük | Mobilde üst barda rol/birim etiketi yok. | `docs/feedback/ekranlar/ux2-murat-mobil-liste.png` |
| düşük | Demo kartlarında Hakan Arslan yok; çapraz birim kontrolü denemek isteyen hesabı bulamıyor. | `docs/feedback/ekranlar/ux2-hakan-liste.png` |
| düşük | Liste tek sayfa, tarih sıralaması/sayfalama yok; bekleme süresi anlamak zor. | `docs/feedback/ekranlar/ux2-murat-liste.png` |

### Pozitif gözlemler
- Varsayılan görünüm işe yarıyor: 34 kayıt, hepsi İdari İşler.
- Onay akışı kısa ve net; karar anında güncelleniyor.
- Red akışı çalışıyor; gerekçe doğrulama Türkçe.
- "Tüm talepler" geçişi var; 89 kayıt gösteriliyor.
- Yetki sınırı UI'da tutuluyor: başka birim talebinde sadece "Çıkış" var.
- Mobilde karar kartı tek kolona iniyor, butonlar erişilebilir, yatay kaydırma yok.

### Öneri (kullanıcı diliyle)
- Onay ve reddi ayırın: önce seçim, sonra sadece o adımın alanı açılsın. Onaydan önce "emin misiniz?" sorun; geri dönüş yok.
- Karar alanını fotoğrafın üstüne al veya sabitle; fotoğrafa bakarken butonlar hep görünsün.
- "Tüm durumlar" yerine gerçek ne gösterdiğini söyleyen etiket ("Karar bekleyenler" gibi).
- Karar sonrasında "son karar verdiklerim" kısayolu ya da "onayladın" işareti olsun.
- Karar bekleyenleri en eski üstte gösterme seçeneği ekle.

---

## 3. SATIN_ALMA — Zeynep Kaya (id6, Satın Alma)

### Ne yapıldı
Giriş yapıldı, liste (89 kayıt, tüm durumlar) incelendi, onaylanmış talep detayı açıldı, "/yeni" adresi doğrudan denendi (form gönderilmedi), filtre ve durum kontrolü yapıldı.

### Ne görüldü
- Onaylanmış talepler görülebiliyor ama satın alma olarak yapabileceği hiçbir işlem yok: "siparişe çevir", "tedarikçi ata", "bende bekleyenler" yok.
- Onaylanan talebin düştüğünü gösteren kuyruk/sekme yok; 89 kartın içinde elle aranıyor.
- Menüde ve liste başlığında "+ Yeni Talep" yok (doğru) ama adres çubuğuna "/yeni" yazınca form tamamen açılıyor, "Talebi Gönder" aktif. Gizlenmiş gibi ama açık bir kapı.
- Filtre çubuğunda "Tüm talepler" açılır kutusu var ama başka seçenek yok; açıp kapatıp hiçbir şey değişmiyor.
- Listede onaylayan ve onay tarihi yok; hangi talep ne zaman onaylandı, tek tek açmak gerekıyor.
- Sağ üstte "Satın Alma • Satın Alma" yazıyor; rol ve birim aynı, iki kere yazılmış gibi duruyor.
- 89 kart tek sayfa; test kayıtları gerçek talepleri ezmiş.
- Onaylı talepte "bu fazda sıradaki adım yok" notu yok; boşlukta kalınıyor.

### Sorunlar

| Öncelik | Sorun | Ekran görüntüsü |
|---------|-------|-----------------|
| orta | Satın alma kuyruğu yok; onaylanan talepleri elle aramak zor, sonraki adım yok. | `docs/feedback/ekranlar/ux2-zeynep-liste.png`, `docs/feedback/ekranlar/ux2-zeynep-onayli-detay.png` |
| orta | "/yeni" adresi direkt formu açıyor; erişim yok gibi hissetse de işlem yapılabiliyor. | `docs/feedback/ekranlar/ux2-zeynep-yeni-url.png` |
| orta | Tek seçenekli "Tüm talepler" filtre kutusu işe yaramıyor; kafa karıştırıyor. | `docs/feedback/ekranlar/ux2-zeynep-liste.png` |
| düşük | Listede onaylayan/onay tarihi yok; tek tek detay açmak gerekiyor. | `docs/feedback/ekranlar/ux2-zeynep-onayli-detay.png` |
| düşük | "Satın Alma • Satın Alma" tekrarlı görünüm, "bozuk mu?" izlenimi. | `docs/feedback/ekranlar/ux2-zeynep-liste.png` |
| düşük | 89 kart tek sayfa, test verisi gürültüsü. | `docs/feedback/ekranlar/ux2-zeynep-liste.png` |
| düşük | Onaylı talepte sonraki adım yok ("bu fazda yok" notu). | `docs/feedback/ekranlar/ux2-zeynep-onayli-detay.png` |

### Pozitif gözlemler
- "+ Yeni Talep" menüde/listede gizlenmiş; satın alma rolü için sade.
- Onaylanmış talepler görülebiliyor; detayda "Karar bilgisi" okunaklı.
- Karar butonları görünmüyor; rol sınırı doğru.
- Durum/kategori/arama filtreleri çalışıyor.

### Öneri (kullanıcı diliyle)
- Onaylanan talepler bende tek listede, en eski üstte; "onaylandı" sonra ne yapacağımı söyleyen bir sonraki adım (ya da en azından "bu fazda yok" notu) olsun.
- "/yeni" erişimi yoksa "bu sayfaya erişiminiz yok" desin veya listeye geri göndersin.
- Tek seçenekli filtre kutusu kaldırılsın ya da işe yarar hale gelsin.
- Listede onaylayan ve onay tarihi görünsün.

---

## 4. ADMIN — Selin Koç (id8)

### Ne yapıldı
Giriş yapıldı, "Çöp Kutusu" tıklandı, silinmiş talep aranıp geri yüklendi, kalıcı sil dialogu denendi (Escape ile iptal, sonra onay), 404 kontrolü, "Kullanıcılar" sayfasına girildi, yeni kullanıcı oluşturuldu, düzenlendi, pasifleştirildi, aktifleştirildi, pasif hesapla giriş denendi, 403/401 kontrolü.

### Ne görüldü
- Çöp kutusu: silinmiş talepler listeleniyor, arama çalışıyor, eşleşmeyen aramada "Çöp kutusu boş" mesajı çıkıyor.
- Geri yükleme dialogu var, "Geri Yükle" onayı sonrası "Talep geri yüklendi." mesajı çıkıyor.
- Kalıcı sil dialogunda "Bu işlem geri alınamaz." uyarısı var; Escape ile kapanıyor; "Kalıcı Sil" onayı sonrası "Talep kalıcı olarak silindi." mesajı çıkıyor; tekrar silmeye çalışınca 404.
- Kullanıcı yönetimi: "Yeni kullanıcı" dialogu, rol/birim/shifre alanları, oluşturma/güncelleme/pasifleştirme/aktifleştirme mesajları Türkçe.
- Pasif hesapla giriş yapılırken "Hesap pasif." mesajı çıkıyor.
- Çalışan (elif) "Kullanıcılar" linkini görmüyor; doğrudan `/yonetim/kullanicilar` adresine gittiğinde "Bu işlem için yetkiniz yok." mesajı; API 403 dönüyor.
- Anonim istek API 401 dönüyor.
- Dil değişimi TR/EN çalışıyor; çöp kutusu başlığı ve arama etiketi değişiyor; yenilemede kalıyor.

### Sorunlar

| Öncelik | Sorun | Ekran görüntüsü |
|---------|-------|-----------------|
| orta | Çöp kutusunda seçmeli/toplu silme ve "hepsini sil" yok; tek tek silmek zor. | `docs/feedback/ekranlar/masaustu-05-silme.png`, `docs/feedback/ekranlar/mobil-05-silme.png` |
| orta | Silinmiş talep listesi tek sayfa; filtre/sıralama yok. | `docs/feedback/ekranlar/masaustu-05-silme.png` |
| düşük | Kalıcı sil dialogunda keyboard dolaşımı (Tab) test edildi ama odakta kalıyor;Escape ile kapanıyor (iyi). | `docs/feedback/ekranlar/masaustu-05-silme.png` |
| düşük | Yeni kullanıcı oluşturulduktan sonra otomatik olarak o kullanıcıya geçiş yok; listeye kalıyor. | `docs/feedback/ekranlar/masaustu-14-admin-kullanici.png` |

### Pozitif gözlemler
- Çöp kutusu geri yükleme ve kalıcı sil akışı net ve Türkçe.
- "Geri alınamaz" uyarısı var; Escape ile iptal edilebiliyor.
- Kullanıcı yönetimi tam: oluştur, düzenle, pasifleştir, aktifleştir.
- Yetki sınırları UI ve API seviyesinde tutuluyor (403, 401).
- Dil değişimi kalıcı.

### Öneri (kullanıcı diliyle)
- Çöp kutusunda seçmeli ve "hepsini sil" seçeneği ekle; tek tek silme yorucu.
- Silinmiş liste için sayfalama/tarih filtresi ekle.
- Yeni kullanıcı oluşturulduktan sonra doğrudan o kullanıcının detayına gitme seçeneği olsun.

---

## 5. Deneme Alanları Özeti

| Alan | Durum | Not |
|------|-------|-----|
| Giriş akışı (demo kısayollar, hatalı şifre) | ✅ Çalışır | Türkçe hata mesajı, demo hesaplar anlaşılır |
| Talep oluşturma formu (miktar, aciliyet, tedarikçi/bütçe, yorum) | ⚠️ Kısmi | Form alanları var ama hata mesajı en altta, İngilizce tarayıcı uyarısı, "Choose File" |
| Talep listesi (durum, kategori, arama, birim filtreleri) | ✅ Çalışır | "Tüm durumlar" yanıtlıyor, tek sayfa, test verisi gürültüsü |
| Talep detay (fotoğraf, karar bilgisi) | ⚠️ Kısmi | Fotoğraf görünür, karar bilgisi fotoğrafın altında |
| Onay/red akışı (tek tıkla, gerekçe) | ⚠️ Riskli | Tek tıkla karar, onaylama yok, geri alınamıyor |
| Çöp kutusu (geri yükle, kalıcı sil, seçmeli/toplu) | ⚠️ Kısım | Geri yükle/kalıcı sil var, toplu sil yok, tek sayfa |
| Kullanıcı yönetimi (ADMIN) | ✅ Çalışır | TamCRUD, pasif/aktif, 403/401 doğru |
| Dil değiştirme (TR/EN, kalıcılık, `<html lang>`) | ✅ Çalışır | Anında uygulanıyor, kalıcı, doğru |
| Mobil (375px) görünüm | ⚠️ Sorunlu | 3 mobil test zaman aşımına uğradı, üst bar rol eksik, yatay taşıma yok |
| Fotoğraf yükleme ve önizleme | ✅ Çalışır | Token ile görünür, tokensiz 401 |
| 404/403/401 durumları | ✅ Çalışır | Doğru mesajlar ve kodlar |

---

## 6. Genel UX Önerileri

### Kullanılabilirlik
1. **Karar onayı ekle**: Onayla/Reddet tek tıkla ve geri alınamıyor. "Emin misiniz?" adımı ekle.
2. **Karar alanını öne çıkar**: Fotoğraflı taleplerde karar butonları fotoğrafın altında iki ekran aşağıda. Üste al veya sabitle.
3. **Süreç dilini göster**: "Yeni" tek başına yeterli değil. "Amir onayında", "Onaylandı", "Reddedildi" gibi cümleler ekle.
4. **Karar sonrası iz bırak**: Listeye dönünce talep kayboluyor; "son karar verdiklerim" kısayolu ekle.
5. **Hataları alana bağla**: Hata mesajı sayfanın en altında, alan vurgusu yok. Hatalı alanı kırmızı çerçevele, mesajı yanına al.
6. **Test verisini temizle**: Demo öncesi test kayıtları ("Prova talebi", "MATRIS" vb.) gerçek talepleri ezüyor.

### Erişilebilirlik
1. **`<html lang>` doğru** ve dil değişimi kalıcı (iyi).
2. **Hatalı alan vurgusu yok**: Kırmızı çerçeve veya `aria-invalid` ekle.
3. **Dialog odak yönetimi**: Escape ile kapanıyor (iyi), Tab dolaşımı korunuyor.
4. **İngilizce tarayıcı uyarıları**: "Choose File", boş alan uyarısı Türkçe'ye çevrilsin.
5. **Rol/birim etiketi mobilde eksik**: Üst barda görünsün.

### Mobil
1. **3 mobil test zaman aşımına uğradı**: 375px'te performans/sorun var; araştırılmalı.
2. **Üst bar rol eksik**: "Birim Amiri • İdari İşler" gibi bilgi görünmüyor.
3. **Yatay kaydırma yok** (iyi), ancak butonlar tek colona iniyor (iyi).
4. **Kalıcı sil dialogunda keyboard odak** korunuyor (iyi).

### Dil
1. **TR/EN anında değişiyor**, `<html lang>` güncelleniyor, yenilemede kalıyor (iyi).
2. **Bazı英语 kalıyor**: "Choose File", tarayıcı boş-alan uyarısı, kısa başlık hatası (EN'de "Title must be at least 3 characters." — bu EN modunda doğrudur, TR'de Türkçe mü? kontrol gerekli).
3. **Çoğul metinler** TR/EN için doğru (1, 2, 3 kayıt).

---

## Özet: En Kritik 3 Bulgu

1. **Yüksek — Onay/Red tek tıkla, onaylama yok, geri alınamıyor**: Birim amiri yanlışlıkla Onayla'ya bastığında talep onaylanmış oluyor ve dönüş yok. Mobilde bu risk daha yüksek çünkü "Onayla" butonu önce görünüyor.
2. **Orta — Karar alanı fotoğrafın altında iki ekran aşağıda**: Fotoğraflı taleplerde onay/red butonları ve gerekçe alanı sayfa sonunun yakınında; kullanıcı "burada işlem yok" diye düşünüp sayfayı bırakabilir.
3. **Orta — Satın alma kuyruğu yok**: Onaylanan talepleri satın alma personeli elle 89 kart içinde arıyor; sonraki adım (siparişe çevirme, tedarikçi atama) yok.

---

Rapor dosyası: `docs/feedback/ux/2026-11-13-ux-deneme-raporu.md`  
Persona sayısı: 4 (Çalışan/Elif, Birim Amiri/Murat, Satın Alma/Zeynep, Admin/Selin)  
Ekran görüntüleri: `docs/feedback/ekranlar/` klasöründe (masaüstü + mobil)