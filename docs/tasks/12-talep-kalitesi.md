# Görev 12 - Talep Kalitesi

## Amaç
Talep oluşturma formunu daha nitelikli hale getirmek: alan bazlı form doğrulama (tarayıcı İngilizce balonu kaldırılacak), talep kalitesi alanları (adet, aciliyet, tedarikçi/bütçe, yorum/eksik bilgi) ve mükerrer talep uyarısı eklenecek. Bu değişiklikler B2 ve B3 teknik borçlarını kapatır.

## Bağımlılık
- Görev 05 (onay/red) tamamlanmış.
- Görev 10 (token kimlik doğrulaması) etkindir.
- Görev 08 (i18n) tamamlanmış; tüm yeni metinler `tr.json` / `en.json`'a eklenecek, kod içinde sabit kullanıcı metni kalmayacak.

## Veri modeli (yeni migration V9)
`Talep` varlığına şu alanlar eklenir:
- `miktar` (integer, nullable, default 1) — talep adedi
- `aciliyet` (enum: `DUSUK`, `ORTA`, `YUKSEK`, nullable) — aciliyet seviyesi
- `tedarikciButce` (string, nullable) — tedarikçi veya bütçe bilgisi
- `yorumEksikBilgi` (string, nullable) — yorum veya eksik bilgi alanı
- `mukerrerUyarisiGonderildiMi` (boolean, default false) — mükerrer uyarı verildi mi

`TalepYaniti` DTO'suna yeni alanlar eklenecek.

## Backend kapsamı
- `TalepController.olustur` (multipart) — yeni alanları kabul eder; `miktar` 1'den küçükse 400 `talep.miktarGecersiz`; `aciliyet` geçersizse 400 `talep.aciliyetGecersiz`.
- Mükerrer talep uyarısı: aynı `baslik` + `talepEdenId` + `aciliyet` kombinasyonu son 24 saatte daha önce oluşturulmuşsa yanıtta `mukerrerTalep: true` ve `hataKodu: "talep.mukerrerUyarisi"` dönülür (kayıt yine de gerçekleşir, uyarı olarak).
- `TalepService.olustur` güncellenir; `TalepOlayTuru` değişmez (`TALEP_OLUSTURULDU` yeterli).
- `messages_tr.properties` / `messages_en.properties`: `talep.miktarGecersiz`, `talep.aciliyetGecersiz`, `talep.mukerrerUyarisi` anahtarları eklenecek.

## Frontend kapsamı
- `frontend/src/api.ts`: `talepOlustur` FormData'ye yeni alanları (`miktar`, `aciliyet`, `tedarikciButce`, `yorumEksikBilgi`) ekler.
- `frontend/src/pages/YeniTalep.tsx`:
  - `miktar` (sayı input, min 1), `aciliyet` (seçim: Düşük/Orta/Yüksek), `tedarikciButce` (metin), `yorumEksikBilgi` (textarea) alanları.
  - Alan bazlı doğrulama: boş alanlar HTML5 `required` yerine React state + i18n mesajıyla gösterilir (tarayıcı İngilizce balonu çıkmaz).
  - `mukerrerTalep: true` yanıtı geldiğinde kullanıcıya i18n ile uyarı mesajı gösterilir, işlem iptal edilmez.
  - TR/EN, 375px mobil.
- `frontend/src/types.ts`: `TalepYaniti` ve `TalepFiltresi` (gerekirse) güncellenir.
- `frontend/src/locales/tr.json` + `en.json`: `yeniTalep` / `talep` namespace'ine yeni alan ve hata mesajları eklenecek (kod içinde sabit kullanıcı metni kalmayacak).

## Rol yetkisi
- Tüm yetkili kullanıcılar (CALISAN, BIRIM_AMIRI, SATIN_ALMA, ADMIN) yeni talep oluşturabilir (SATIN_ALMA'nın `/yeni` ile talep açamaması önceki bir sorun ise bu görevde elek alınmaz — sadece alan ekleme).

## Kabul kriterleri
- **AC-1** Yeni talep formunda `miktar`, `aciliyet`, `tedarikciButce`, `yorumEksikBilgi` alanları görünür ve kaydedilir.
- **AC-2** Boş gönderimde tarayıcının İngilizce doğrulama balonu çıkmaz; i18n ile Türkçe/İngilizce alan bazlı hata mesajı gösterilir.
- **AC-3** `miktar` 1'den küçükse API 400 `talep.miktarGecersiz` döner.
- **AC-4** `aciliyet` geçersiz değerse API 400 `talep.aciliyetGecersiz` döner.
- **AC-5** Aynı başlık + kullanıcı + aciliyet son 24 saatte tekrar tekrar oluşturulurken yanıtta `mukerrerTalep: true` ve uyarı mesajı gösterilir.
- **AC-6** `TalepYaniti` içinde yeni alanlar (`miktar`, `aciliyet`, `tedarikciButce`, `yorumEksikBilgi`) döner.
- **AC-7** `mvn test` 76+/76, `npm run build` hatasız.
- **AC-8** Playwright 5173 + 3000'de mevcut 62 testi bozulmaz; yeni talep oluşturma akışı (yeni alanlarla) geçer.
- **AC-9** Yeni sayfa TR/EN + 375px mobilde çalışır.

## Değişen dosyalar (plan)
- `backend/src/main/resources/db/migration/V9__talep_kalitesi.sql`
- `backend/src/main/java/com/musfar/talep/domain/Talep.java` (yeni alanlar)
- `backend/src/main/java/com/musfar/talep/dto/TalepYaniti.java` (yeni alanlar)
- `backend/src/main/java/com/musfar/talep/web/TalepController.java` (doğrulama + mükerrer uyarı)
- `backend/src/main/java/com/musfar/talep/service/TalepService.java` (olustur güncelleme)
- `backend/src/main/resources/messages{,_tr,_en}.properties` (yeni hata anahtarları)
- `frontend/src/api.ts` (`talepOlustur` yeni alanlar)
- `frontend/src/pages/YeniTalep.tsx` (yeni alanlar + alan bazlı doğrulama + mükerrer uyarı)
- `frontend/src/types.ts` (gerekirse)
- `frontend/src/locales/tr.json`, `frontend/src/locales/en.json` (yeni metinler)

## Not
- Kod yorumu eklenmemiştir.
- `.env` / sırlar commit edilmez, rapora yazılmaz.
- Seed kullanıcıları ve mevcut demo verisi korunur; veri silme yapılmaz.
- Bu görev kod seviyesinde tamamlandı; ek doğrulama yalnızca kullanıcı `test yap` derse yapılır.
