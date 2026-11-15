# UX Prova — Elif Yılmaz (Çalışan) — Talep Silme

Tarih: 2026-11-01
Ortam: http://localhost:5173 (Vite), backend/MySQL Docker'da ayakta.
Kapsam: Görev 06 — Talebi Sil (soft delete) arayüzü.

Persona: Elif Yılmaz — İdari İşler çalışanı. "Yanlış açtığım talebi kaldırayım" diyen, gün içinde bilgisayarı kısa süre kullanan bir ofis çalışanı gibi davrandım.

Akış: Giriş → "Kendi taleplerim" (128 kayıt) → "+ Yeni Talep" → "Tuvalet peçetesi bitti - UX silme provası" (Temizlik) oluştur → detayda "Talebi Sil" → dialog → Vazgeç → tekrar aç → Sil → listeye dönüş + "Talep silindi." → silinmiş bağlantı → kendi onaylanmış (210), reddedilmiş (212), satın alınmış (28), teslim edilmiş (29) taleplerim → başkasının talebi (2) → mobil 375×812'de aynı akış.

Prova notu: Kendi prova kayıtlarımı (222, 223, 227, 228, 229, 230) oluşturup sildim; başka kayda dokunmadım. "Onay Bekliyor" durumundaki kendi talebim olmadığı için o durumu arayüzde deneyemedim; onaylanmış/reddedilmiş/satın alınmış/teslim edilmiş durumların hepsinde butonun gizlendiğini gördüm.

Sorunlar:

- [orta] Silme dialogu neyi sildiğimi ve geri alınıp alınamayacağını söylemiyor. Metin "Bu talebi silmek istediğinize emin misiniz? Bu işlem listeden kaldırır." — "listeden kaldırmak" bana hafif bir iş gibi geliyor; talebin tamamen gideceğini, geri getiremeyeceğimi anlamıyorum. Dialogda talebin başlığı da yok, yanlış sekmeyi açtıysam doğrulayamıyorum. (docs/feedback/ekranlar/ux3-elif-silme-dialog.png)
- [orta] Silme başarısız olduğunda dialog kapanıyor ve uyarı sayfanın en altında, tıkladığım butondan çok uzakta beliriyor; sayfa bana kaydırılmıyor. Kısa bir bakışta "hiçbir şey olmadı" sanıyorum, butona tekrar basıyorum. (docs/feedback/ekranlar/ux3-elif-silme-hatasi-409.png)
- [orta] Klavyeyle kullanınca dialog iyi çalışmıyor: açılınca imleç arkadaki "Talebi Sil" butonunda kalıyor, Esc dialogu kapatmıyor, Tab'a basınca arkadaki üst menüye kaçıyor. Klavye kullanan biri için dialog "kaçışı olmayan" bir kutu gibi. (ekran görüntüsü yok — klavye gözlemi)
- [orta] Mobilde dialogda kırmızı "Sil" butonu en üstte tam genişlik, "Vazgeç" altta. Başparmağımın en kolay ulaştığı yer yıkıcı buton olmuş; yanlışlıkla silme riski masaüstündekinden yüksek. (docs/feedback/ekranlar/ux3-elif-mobil-silme-dialog.png)
- [düşük] Ağ hatasında ekranda "Sunucuya ulaşılamıyor. Servisler kapalı olabilir; kök dizinde basla.ps1 çalıştırın." yazıyor. Ben bir ofis çalışanıyım, "basla.ps1" nedir bilmiyorum; ne yapacağımı söyleyen bir cümle görmek isterdim. (docs/feedback/ekranlar/ux3-elif-silme-hatasi-ag.png)
- [düşük] "Yalnızca yeni durumdaki talepler silinebilir." uyarısı sistem dili; "henüz onaylanmamış talepleri silebilirsiniz" gibi anlaşılır bir cümle beklerdim. (docs/feedback/ekranlar/ux3-elif-silme-hatasi-409.png)
- [düşük] Silme sonrası liste filtrem sıfırlanıyor: "Yeni" durumuna filtrelenmişken silme yaptım, dönüşte 128 kaydın tamamı geldi; nerede kaldığımı kaybettim. (docs/feedback/ekranlar/ux3-elif-silme-sonrasi-filtre-sifir.png)
- [düşük] "Talep silindi." mesajı sayfayı yenilediğimde hâlâ duruyor; az önce yeni bir silme yapmışım gibi görünüyor. (docs/feedback/ekranlar/ux3-elif-f5-sonrasi-mesaj.png)
- [düşük] Silme sonrası tarayıcının geri tuşu beni "Talep bulunamadı" ekranına götürüyor; listeye dönmek için tekrar tıklamam gerekiyor. (docs/feedback/ekranlar/ux3-elif-geri-tusu-sonrasi.png)
- [düşük] Onaylanmış/reddedilmiş talebimde silme butonu yok (doğru) ama neden olmadığını söyleyen tek satır yok; onaylanmış bir talebi iptal etmek istediğimde hangi yolu izleyeceğimi bilmiyorum. (docs/feedback/ekranlar/ux3-elif-onaylanmis-detay.png)
- [düşük] "Talebi Sil" butonu başlığın üstünde, sağ üstte tek başına duruyor ve dolu kırmızı olduğu için sayfanın en güçlü öğesi. Silmek istemediğim zamanlarda da gözüm sürekli oraya gidiyor. (docs/feedback/ekranlar/ux3-elif-detay-yeni.png)

Pozitif gözlemler:

- Buton tam doğru yerde ve doğru koşulda: yalnızca kendi "Yeni" talebimde görünüyor; onaylanmış, reddedilmiş, satın alınmış, teslim edilmiş taleplerimde ve başkasının talebinde hiç yok.
- Silme akışı kısa: detaydan 2 tıklama (Talebi Sil → Sil), ardından listeye dönüş, yeşil "Talep silindi." şeridi ve kayıt listede yok. (docs/feedback/ekranlar/ux3-elif-silme-sonrasi.png)
- Vazgeç hiçbir şeyi değiştirmiyor; dialog kapanıyor, talebim olduğu gibi kalıyor. (docs/feedback/ekranlar/ux3-elif-silme-vazgec-sonrasi.png)
- Silinmiş bağlantıyı açınca "Talep açılamadı / Talep bulunamadı / Taleplere dön" ekranı geliyor; çıkmaz sokak yok. (docs/feedback/ekranlar/ux3-elif-silinmis-detay-404.png)
- Mobilde buton ilk ekranda, tam genişlikte ve erişilebilir; yatay taşma yok. (docs/feedback/ekranlar/ux3-elif-mobil-detay.png)
- Masaüstünde dialog hiyerarşisi net: başlık, tek cümle, solda "Vazgeç", sağda kırmızı "Sil". (docs/feedback/ekranlar/ux3-elif-silme-dialog.png)
- Silme hataları yutulmuyor; Türkçe mesaj sayfada görünüyor. (docs/feedback/ekranlar/ux3-elif-silme-hatasi-500.png)
- Listede kart üzerinde silme kısayolu yok; yanlışlıkla tek tıkla silme ihtimali düşük.

Öneri (kullanıcı diliyle):

- Dialogda talebin başlığını göster ve "Bu işlem geri alınamaz, talep listeden tamamen kalkar" gibi net bir cümle yaz; "listeden kaldırır" beni yanıltıyor.
- Silme başarısız olursa uyarıyı dialogun yerinde, gözümün önünde göster; dialog kapanıp beni sayfanın dibine bakmaya bırakma.
- Mobilde "Vazgeç" en üstte/başparmağın en kolay yerinde olsun; "Sil" ikinci sırada kalsın.
- Klavyeyle geziniyorsam imleç dialogun içine gelsin, Esc kapatsın, Tab arkadaki sayfaya kaçmasın.
- Hata mesajlarında "basla.ps1" gibi teknik ifadeler yerine "Şu an silinemiyor, birazdan tekrar deneyin" gibi bir cümle olsun.
- Silme sonrası listeye dönerken önceki filtremi koru; hangi görünümde olduğumu tekrar kurmak zorunda kalmayayım.
- Başarı mesajı sayfa yenilendiğinde kaybolsun; "az önce sildim" hissi kalmasın.
- Onaylanmış talebimi silmek istersem ne yapabileceğimi (ör. amirime/İdari İşler'e başvuru) tek satırla söyle.
