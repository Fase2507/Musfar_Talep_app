# Hipotezler — Prova

Her hipotez, prova sırasında gözlemlenebilir bir metrikle test edilir. Sonuçlar
soldaki tabloya işlenir.

| # | Hipotez | Test yöntemi | Metrik | Sonuç |
|---|---------|--------------|--------|-------|
| H1 | Taleplerin ~%60'ı tekrarlayan standart sarf (peçete, bardak, eldiven, toner) → kalıcı stok kartına dönüştürülebilir | Örnek ticket seti + departman görüşmesi | Tekrar oranı (%) | bekliyor |
| H2 | Talepler WhatsApp/sözlü gezdiği için duplikat alım ve "kim istemişti" anlaşmazlığı oluşuyor | Aynı ihtiyaç için farklı kişilerden gelen örnek talepler | Duplikat sayısı / açık talep | bekliyor |
| H3 | Fotoğraf eki belirsizliği azaltır; ancak metin girişi zayıf olduğundan yapılandırılmış form + kısa açıklama gerekir | UX provası (3 persona) | Form tamamlama süresi, hata sayısı | bekliyor |
| H4 | Onay darboğazı amirin kararından değil, maliyet/geçmiş bilgisinin eksikliğinden kaynaklanır | Onay asistanı özeti ile karşılaştırma | Onay süresi, ek soru sayısı | bekliyor |
| H5 | 5.000 TL üzeri ikinci onay eşiği gereklidir; kategori bazlı yönlendirme MVP'de gereksiz karmaşıklıktır | Talep tutar dağılımı | Eşik üstü talep oranı (%) | bekliyor |
| H6 | Atölye kaynaklı acil talepler (araç serviste bekliyor) ayrı hızlı kanal gerektirir | Örnek acil senaryo | Acil talep oranı, çözüm süresi | bekliyor |

## Notlar

- H5'in rakamı (5.000 TL) ölçüt değil varsayımdır; config'de tutulur, prova sonunda
  taleplerin tutar dağılımına göre revize edilir.
- H1 doğrulanırsa faz 2'de "otomatik sipariş talimatı" (banka otomatik fatura
  talimatı benzeri) özelliği için zemin hazırdır.
- Hipotezler çürütülürse MVP kapsamı buna göre daraltılır; çürütme de değerli sonuçtur.

---

## Güncelleme — 2026-11-17 (prova ilerlemesi)

Sonuç sütunundaki "bekliyor" etiketleri, 2026-11-17 itibarıyla aşağıdaki gibi
güncellendi. Bu bir **önbilgi durumudur**; sistemin uygulandığı yerler ile hipotez
testlerindeki gözlem boşlukları ayırt edilmiştir. Nihai değerlendirme, canlı
kullanım döneminden sonra yapılacaktır.

| # | Durum | Not (2026-11-17) |
|---|-------|------------------|
| H1 | bekliyor — zemin hazır | Tekrarlayan sarf tespiti için mükerrer uyarı alanı (V9) eklendi; kalıcı stok kartına dönüşüm hâlâ yok (faz sonrası). |
| H2 | kısmen doğrulandı | Duplikat tespiti otomatikleşti: aynı çalışan, aynı başlık+aciliyet, 24 saat içinde → `mukerrerTalep: true` uyarısı (V9). Farklı kişiler arası duplikat hâlâ kapalı. |
| H3 | kısmen doğrulandı | Yapılandırılmış form + fotoğraf uygulandı; V9 ile miktar/aciliyet/alan bazlı doğrulama eklendi. UX provaları form tamamlama süresini ölçmedi; ölçüm görevi açık. |
| H4 | bekliyor — zemin kısmen hazır | Onay kararına destekleyici bilgi (tutar, miktar, aciliyet, önceki kararlar) gösteriliyor; onay asistanı özeti yok. UX bulgusu: "bağlamsız onay" riskinin bir kısmı Görev 20 ile düzeltildi. |
| H5 | uygulandı, ölçüm bekliyor | 5.000 TL ikinci onay eşiği kodda çalışıyor (V8). Eşik üstü talep oranının gerçek dağılım analizi yapılmadı; config'de tutulması önerisi geçerli. |
| H6 | kısmen doğrulandı | Aciliyet alanı (DÜŞÜK/ORTA/YÜKSEK) V9 ile eklendi; ayrı "hızlı kanal" (öncelik kuyruğu/bildirim) yok. Satın alma kuyruğu aciliyete göre sıralamıyor — sıralama manuel (kuyruk/sirala). |

**Yeni gözlem (prova sırasında ortaya çıktı):** Tedarikçi etkileşimi gerçek hayatta
e-posta ile oluyor; platform içi teklif simülasyonu gerçekçiydi değil. Görev 19 ile
e-posta akışı (gerçek tedarikçilere form gönderme, imzalı formun geri yüklenmesi)
bu boşluğu kapatmaya başladı — H1'in "otomatik sipariş" zeminini değil,
**karşılaştırma alışkanlığı** hipotezini (implicit H2/H4 uzantısı) besliyor.
