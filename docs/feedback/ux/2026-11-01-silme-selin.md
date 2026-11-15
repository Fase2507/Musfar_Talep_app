# UX Prova — Selin Koç (ADMIN) — Talep Silme

Tarih: 2026-11-01
Ortam: http://localhost:5173 (Vite), backend/MySQL Docker'da ayakta.
Kapsam: Görev 06 — Talebi Sil arayüzü, yönetici gözünden (onaylanmış talebi silme).

Persona: Selin Koç — Yönetici. "Onaylanmış ama hatalı/deneme kaydı olan bir talebi kaldırmam gerekiyor; yanlış bir şey silmemeliyim" diye temkinli davranan bir yönetici gibi davrandım.

Akış: Giriş → liste (137 kayıt, "Tüm talepler") → Elif'in "UX silme testi" başlıklı onaylanmış talebi (226) → "Talebi Sil" → dialog → Vazgeç → tekrar aç → Sil → liste 136 + "Talep silindi." → silinmiş bağlantı → Elif'in "Yeni" talebi (208).

Prova notu: Yalnızca kendi oluşturduğum "UX silme testi" kaydını (226) ve prova sırasında ürettiğim tek kaydı (225) sildim; seed/başka kayıtlara dokunmadım.

Sorunlar:

- [orta] Onaylanmış ve başkasına ait bir talebi siliyorum ama dialog tamamen aynı: "Bu talebi silmek istediğinize emin misiniz? Bu işlem listeden kaldırır." Talebin durumu (Onaylandı), sahibi (Elif Yılmaz) ve geri alınamayacağı yazmıyor. Yönetici olarak ek bir uyarı görmüyorum; yanlış kaydı silmek fazla kolay. (docs/feedback/ekranlar/ux3-selin-silme-dialog.png)
- [orta] Sildiğim kaydı sonradan göremiyorum. Liste ve detaydan tamamen kalkıyor; "kim sildi, ne zaman, hangi kayıttı" bilgisi hiçbir ekranda yok. Yanlış sildiysem geri dönüş yolu da yok. (docs/feedback/ekranlar/ux3-selin-silme-sonrasi.png)
- [orta] Yönetici olarak Elif'in "Yeni" talebinde üç aksiyon birden görüyorum: "Talebi Sil", "Onayla", "Reddet". Hangisini ne zaman kullanacağım belli değil; onaylanmış bir talebi silmek ile yeni bir talebi silmek ekranda aynı görünüyor. (docs/feedback/ekranlar/ux3-selin-baskasinin-detay.png)
- [düşük] Silme butonu her durumda aynı yerde ve aynı kırmızı; durum rozetiyle bir bağ kurulmuyor. "Onaylanmış bir kaydı siliyorum" hissini ekran vermiyor. (docs/feedback/ekranlar/ux3-selin-onaylanmis-detay.png)
- [düşük] Başarı mesajı sadece "Talep silindi."; hangi talebin silindiği yazmıyor. Arka arkaya birkaç kayıtla çalışırken hangisinin gittiğini hatırlamak zor. (docs/feedback/ekranlar/ux3-selin-silme-sonrasi.png)
- [düşük] Silme sonrası sayfayı yenilediğimde "Talep silindi." mesajı hâlâ duruyor (Elif provasında da aynı); yeni bir silme yapmışım gibi görünüyor. (docs/feedback/ekranlar/ux3-selin-silme-sonrasi.png)

Pozitif gözlemler:

- Onaylanmış talebi sorunsuz sildim: liste 137 → 136, yeşil "Talep silindi." şeridi göründü, kayıt listede yok.
- Yönetici olarak her durumda "Talebi Sil" butonunu görebiliyorum; yetki arayüzde doğru yansıyor.
- Vazgeç güvenli; dialog kapanıyor, kayıt olduğu gibi kalıyor.
- Silinmiş bağlantı "Talep açılamadı / Talep bulunamadı / Taleplere dön" veriyor. (docs/feedback/ekranlar/ux3-selin-silinmis-detay.png)
- Dialog masaüstünde okunaklı; buton hiyerarşisi (Vazgeç / Sil) anlaşılır.
- Liste varsayılanı "Tüm talepler"; yönetici için doğru başlangıç.

Öneri (kullanıcı diliyle):

- Yönetici bir talebi silerken dialogda talebin başlığını, sahibini ve durumunu gösterin; "onaylanmış bir talebi siliyorsunuz, bu işlem geri alınamaz" gibi net bir cümle olsun.
- Yönetici için silme sonrası "ne sildim" bilgisini (başlık + kimin talebi) başarı mesajında gösterin.
- Sildiğim kaydı en azından bir süre görebileceğim bir yer olsun (çöp kutusu/geri alma bu görevin kapsamı dışıysa da, "yanlış sildim" durumunda ne yapacağımı söyleyen bir not yeter).
- Yönetici ekranında "Sil" ile "Onayla/Reddet"i görsel olarak ayırın; üç aksiyonun hangi durumda anlamlı olduğunu tek bakışta anlayayım.
- Başarı mesajı sayfa yenilendiğinde kaybolsun.
