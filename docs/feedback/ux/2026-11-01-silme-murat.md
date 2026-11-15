# UX Prova — Murat Demir (Birim Amiri) — Talep Silme

Tarih: 2026-11-01
Ortam: http://localhost:5173 (Vite), backend/MySQL Docker'da ayakta.
Kapsam: Görev 06 — Talebi Sil arayüzü, amir gözünden.

Persona: Murat Demir — İdari İşler Birim Amiri. "Birimimden gelen taleplere bakıyorum; yanlış açılmış bir kaydı kaldırmam gerekirse ne yapabilirim?" diye düşünen bir yönetici gibi davrandım.

Akış: Giriş → "Birimim (karar bekleyenler)" (49 kayıt) → Elif'in talebi (208) detayı → kendi yeni talebimi oluştur (224) → detayda "Talebi Sil" + "Onayla/Reddet" birlikte → sil → onaylanmış başkasının talebi (210) → kendi talebimi onaylayabilir miyim provası (225).

Prova notu: Kendi prova kayıtlarımı (224, 225) sildim (225'i ADMIN sildi). Elif'in talebine karar vermedim, silmedim.

Sorunlar:

- [yüksek] Kendi açtığım "Yeni" talebimde hem "Talebi Sil" hem "Onayla / Reddet" aynı ekranda duruyor. "Kendi talebimi ben mi onaylayacağım?" diye ekranda kaldım; hangi butonun benim işim olduğunu anlayamadım. Denedim: kendi talebimi onaylayabiliyorum, talebim "Onaylandı" oldu ve onaylayan olarak kendi adım yazdı. (docs/feedback/ekranlar/ux3-murat-kendi-detay-karar-ve-sil.png, docs/feedback/ekranlar/ux3-murat-kendi-onay-sonrasi.png)
- [orta] Aynı sayfada iki tane aynı kırmızı buton var: sağ üstte "Talebi Sil", karar kartının sağ altında "Reddet". İkisi de aynı renk ve ağırlıkta; hızlı çalışırken yanlış olana basmak çok kolay. (docs/feedback/ekranlar/ux3-murat-kendi-detay-karar-ve-sil.png)
- [orta] Başkasının talebinde silme butonu yok (bu doğru) ama neden yok, kim silebilir, ben ne yapabilirim — hiçbir açıklama yok. Elif'in yanlış açtığı bir talebi kaldırmak istediğimde elimde sadece "Reddet" kalıyor; "reddetmek" ile "silmek" arasındaki farkı sistem bana söylemiyor. Bu yüzden amir olarak "her şeyi silebilirim" diye düşünüp butonu aradım. (docs/feedback/ekranlar/ux3-murat-baskasinin-detay.png)
- [düşük] Silme dialogu benim için de çalışanla birebir aynı: "Bu talebi silmek istediğinize emin misiniz? Bu işlem listeden kaldırır." Bu benim talebim mi, başkasının mı, geri alınabilir mi — yazmıyor. (docs/feedback/ekranlar/ux3-murat-silme-dialog.png)
- [düşük] Silme sonrası listeye dönüyorum ve "Talep silindi." görüyorum; ama karar alanı olan bir ekranda silmenin ne anlama geldiği (talebin tamamen kalktığı) dışında bir iz yok, hangi kaydı sildiğim de yazmıyor. (docs/feedback/ekranlar/ux3-murat-silme-sonrasi.png)
- [düşük] Kendi talebimi sildikten sonra "Birimim (karar bekleyenler)" listesine dönüyorum; silinen kaydın yerine ne olduğunu gösteren bir satır/ipucu yok. (docs/feedback/ekranlar/ux3-murat-silme-sonrasi.png)

Pozitif gözlemler:

- Yetki sınırı doğru: başkasının talebinde (208) "Talebi Sil" yok, sadece karar alanı var. (docs/feedback/ekranlar/ux3-murat-baskasinin-detay.png)
- Kendi "Yeni" talebimi silebiliyorum: 2 tıklama (Talebi Sil → Sil), listeye dönüş ve "Talep silindi." mesajı.
- Onaylanmış başkasının talebinde de silme butonu çıkmıyor. (docs/feedback/ekranlar/ux3-murat-onaylanmis-detay.png)
- Dialog masaüstünde net: başlık, tek cümle, solda "Vazgeç", sağda kırmızı "Sil".
- Vazgeç güvenli; hiçbir şey değişmiyor.
- Silinmiş bir kaydın bağlantısı "Talep açılamadı" bloğuna düşüyor.

Öneri (kullanıcı diliyle):

- Kendi açtığım talepte onay/red alanını hiç göstermeyin (ya da "kendi talebinizi onaylayamazsınız" diye açıkça yazın); aynı ekranda hem sil hem onayla görmek hangi yetkimin gerçek olduğunu belirsizleştiriyor.
- "Talebi Sil" ile "Reddet"i görsel olarak ayırın; iki kırmızı buton yan yana olunca yanlış basma korkusu yaşıyorum.
- Başkasının talebinde silme yoksa, kısa bir cümleyle nedenini söyleyin ("Yalnızca talebi açan kişi veya yönetici silebilir; siz reddedebilirsiniz").
- Silme dialogunda talebin kimin olduğunu ve geri alınamayacağını yazın.
- Silme sonrası "hangi kaydı sildim" bilgisini başarı mesajına ekleyin; birden fazla kayıtla çalışırken karıştırıyorum.
