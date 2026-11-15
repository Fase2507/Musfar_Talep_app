# Dev Raporu — Görev 10 Hesap Yönetimi

Tarih: 2026-11-05
Durum: TAMAM (Faz 0-6 uygulandı; 2026-11-05 doğrulama turu tamamlandı)

## Faz durumu
- Faz 0 Kimlik temeli: tamam (BCrypt + legacy yükseltme, oturum token)
- Faz 1 Veritabanı: V6 mevcut
- Faz 2 Mail: MailGonderici tamam (HTML, TR/EN, 502, fail-fast)
- Faz 3 Kayıt: tamam
- Faz 4 Şifre sıfırlama: tamam
- Faz 5 Admin kullanıcı yönetimi: tamam
- Faz 6 Kayıt/şifre sayfaları: tamam

## Değişen dosyalar
Backend: KimlikService.java, KimlikController.java, AdminKullaniciController.java, TemizlikGorevi.java, MailGonderici.java, KullaniciRepository.java, OturumRepository.java, DTO'lar (7), messages_tr/en.
Frontend: api.ts, auth.tsx, App.tsx, Giris.tsx, Kayit.tsx, KayitDogrula.tsx, SifremiUnuttum.tsx, SifreSifirla.tsx, Kullanicilar.tsx.

## API örnekleri
- POST /api/auth/kayit {adSoyad,email,sifre,birim} -> 201/202
- POST /api/auth/kayit/dogrula {email,kod} -> {token,sonKullanma,kullanici}
- POST /api/auth/kayit/kod-yenile {email} -> 202
- POST /api/auth/sifre-sifirla {email} -> 202
- POST /api/auth/sifre-sifirla/dogrula {email,kod,yeniSifre} -> 200
- /api/admin/kullanicilar CRUD + aktiflestir/pasiflestir/sifre-sifirla

## Migration
V6 (mevcut) kullanıldı; yeni migration yok.

## Test sayıları
Backend: **64/64** yeşil. Frontend build OK. Playwright: **62/62** (5173 + 3000).

## Sır yönetimi
Gerçek sır yok; .env git dışı. MAIL_ENABLED=false varsayılan.

## Kalan riskler
- Cooldown/saatlik limit DB'de değil basit sayım.
- Frontend admin sayfası minimal (prompt tabanlı).
- i18n görevi 08 tamamlanmadı (kısmi) - ayrı görev.
- Talep listesi/detay uçlarının token zorunluluğu (görünürlük) - görev 10 kapsamı dışı.

Faz 7 için hazır.