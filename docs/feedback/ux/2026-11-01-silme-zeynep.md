# UX Prova — Zeynep Kaya (Satın Alma) — Talep Silme

Tarih: 2026-11-01
Ortam: http://localhost:5173 (Vite), backend/MySQL Docker'da ayakta.
Kapsam: Görev 06 — Talebi Sil arayüzü, satın alma gözünden (yetkisiz rol kontrolü).

Persona: Zeynep Kaya — Satın Alma. "Onaylanan talepler bana geliyor; yanlış bir kaydı kaldırmam gerekirse ne yapabilirim?" diye bakan satın alma uzmanı gibi davrandım.

Akış: Giriş → liste (136 kayıt, "Tüm talepler") → 6 farklı durumdaki talep detayı (Yeni 208, Onay Bekliyor 2, Onaylandı 210, Reddedildi 212, Satın Alındı 28, Teslim Edildi 29) → menü/başlıkta "+ Yeni Talep" kontrolü → doğrudan /yeni adresi.

Prova notu: Hiçbir kayıt oluşturmadım veya silmedim. /yeni adresini açtım ama formu göndermedim.

Sorunlar:

- [orta] Menüde ve başlıkta "+ Yeni Talep" yok (doğru) ama adres çubuğuna /yeni yazınca form tamamen açılıyor ve "Talebi Gönder" aktif. Kural sadece gizlenmiş gibi hissettiriyor; benim yerim olmayan bir ekrana girebiliyorum. (docs/feedback/ekranlar/ux3-zeynep-yeni-url.png)
- [düşük] Hiçbir talepte silme butonu yok — bu doğru davranış; ama yanlış açılmış bir talebi kaldırmam gerektiğinde ne yapacağımı söyleyen tek satır yok. "Talep edene veya İdari İşler'e başvurun" gibi bir ipucu işimi kolaylaştırırdı. (docs/feedback/ekranlar/ux3-zeynep-talep-208.png)
- [düşük] Filtre çubuğundaki "Tüm talepler" açılır kutusunda hâlâ tek seçenek var; açıyorum, hiçbir şey değişmiyor. (docs/feedback/ekranlar/ux3-zeynep-liste.png)
- [düşük] Sağ üstte "Satın Alma • Satın Alma" yazıyor; rol ve birim aynı kelime olduğu için iki kez yazılmış gibi duruyor. (docs/feedback/ekranlar/ux3-zeynep-liste.png)
- [düşük] 136 kart tek sayfa ve içinde "Prova talebi…", "MATRIS…", "AC4-…" gibi test kayıtları var; gerçek talepleri ayırt etmek zorlaşıyor. (docs/feedback/ekranlar/ux3-zeynep-liste.png)

Pozitif gözlemler:

- Silme yetkisi tutarlı biçimde kapalı: denediğim 6 durumun (Yeni, Onay Bekliyor, Onaylandı, Reddedildi, Satın Alındı, Teslim Edildi) hiçbirinde "Talebi Sil" butonu yok. Yanlışlıkla silme riski sıfır.
- Menüde, liste başlığında ve boş durumda "+ Yeni Talep" görünmüyor.
- Liste ve detay sade; silme gibi yıkıcı bir aksiyonun olmaması satın alma rolünde doğru hissettiriyor.
- Durum/kategori/arama filtreleri çalışıyor, "Onaylandı" seçilebiliyor.
- Onaylanmış talebin detayında "Karar bilgisi" (onaylayan, tarih, not) okunaklı.

Öneri (kullanıcı diliyle):

- /yeni adresine girdiğimde "bu sayfaya erişiminiz yok" deyin ya da beni listeye geri gönderin; gizli ama açık bir kapı kafa karıştırıyor.
- Silme yetkim olmadığında, bir talebi kaldırmam gerekirse kime başvuracağımı tek satırla söyleyin.
- Tek seçenekli "Tüm talepler" kutusunu kaldırın ya da işe yarar hale getirin.
- Sağ üstte rol/birim tekrarını düzeltin ("Satın Alma" iki kez yazılmasın).
- Demo öncesi test kayıtlarını temizleyin; gerçek talepler ilk ekranda görünsün.
