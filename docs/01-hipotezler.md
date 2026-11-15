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
