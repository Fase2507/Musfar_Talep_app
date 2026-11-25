---
name: current-situation-update
description: Günlük/session sonu current_situation.md güncellemesi. Use ONLY when the user says "durum güncelle", "session sonu", "günlük durum", "current_situation.md güncelle" or asks to refresh the 12-bölümlü mevcut durum kaydı.
---

# Current Situation — Session Sonu Güncelleme

Bu skill yalnızca `docs/current_situation.md` dosyasının günlük/session sonu güncellemesi içindir. Kaynak kod, yapılandırma, test/E2E/UX provası ve commit kapsam dışıdır.

## Kesin sınırlar

- Yalnız `docs/current_situation.md` değiştirilir; yeni durum dosyası oluşturulmaz.
- Mevcut **12 bölümlük şablon** korunur: başlık adları, sıra ve genel yapı değiştirilmez.
- `frontend/**`, `backend/**`, `mobile/**`, `Dockerfile`, `docker-compose.yml`, `pom.xml`, `package.json`, `vite.config.ts` gibi dosyalara dokunulmaz.
- `mvn test`, Playwright/E2E ve yeni UX provası **koşulmaz**. UX yalnızca kullanıcı açıkça `ux start` / `ux başlat` derse tetiklenir; tetiklenmediyse raporda "prova edilmedi" notu korunur.
- `.env` içindeki sırlar okunmaz/gösterilmez; yalnızca `MAIL_ENABLED` gibi anahtarların değeri maskeli kontrol edilebilir.
- Kullanıcı açıkça istemediği sürece commit/push yapılmaz.

## İş akışı

1. **Oku:** `docs/current_situation.md` dosyasını baştan sona oku. Şablondaki 12 başlığı ve mevcut tarih/durum satırını tespit et.
2. **Kanıt topla:**
   - `git status --short` ve `git log --oneline -5` ile son değişiklikleri gör.
   - `docs/tasks/` altında yeni/tamamlanan görevleri; `docs/feedback/dev/`, `docs/feedback/tester/`, `docs/feedback/devops/` ve `docs/feedback/ux/` altında en yeni raporları tara.
   - Son görevin görev dosyasını ve dev raporunu oku; AC'lerin hangilerinin karşılandığını, test/E2E/UX'in koşulup koşulmadığını netleştir.
   - Runtime gerçeklerini yalnızca okuma ile doğrula: gerekirse `docker exec musfar-talep-backend-1 ls -l /app/app.jar`, canlı eşik için ilgili API/doküman notu, mail için `.env` içindeki `MAIL_ENABLED` değeri (parola gösterilmeden).
3. **Bölüm bazında güncelle:**
   - **Başlık/durum:** tarih, tamamlanan görev aralığı, canlı eşik, jar/deploy tarihi, mail durumu, korunan kritik akışlar (ör. `"Hepsini kalıcı sil"`), test/UX notu.
   - **Özet:** yeni görev maddelerini ekle; eski "eşik 5000" ibarelerini "migration varsayılanı 5000, çalışan değer 7500" biçiminde düzelt.
   - **1–3:** kapsam, mimari tablosu, roller/yetkiler, migration ve demo hesap notları.
   - **4–5:** yeni API'ler, UI davranışları, korunan akışlar ve rol bazlı yetki/kapsam kuralları.
   - **6:** portlar, başlatma komutu, güncel jar/deploy notu, mail yapılandırması, eski runtime sorunlarının güncel olup olmadığı.
   - **7:** build/deploy doğrulamaları, `test yap` ile koşulan test/E2E sonuçları (PASS/FAIL/ERROR) veya koşulmadı ayrımı, UX raporlarının tetiklenme durumu.
   - **8:** görev geçmişi tablosuna yeni satır(lar); rapor yollarını tam yaz.
   - **9:** teknik borçlar; çözülenler ~~...~~ ile işaretlenir, yeni yapılandırma/kod borcu gerekiyorsa `B##` olarak eklenir.
   - **10:** demo veri/yan etki; test kayıtları, kalıcı silme kullanılmadı ve sayacın yeniden okunup okunmadığı notu.
   - **11:** kalan işler; tamamlanan maddeler ~~...~~ ile işaretlenir, yeni karar gerektiren işler eklenir.
   - **12:** ajan süreci; tur sayısı **3**, UX tetikleme ifadeleri ve test sahipliği korunur.
4. **Tutarlılık kontrolü:** Güncellemeden sonra şu ifadeleri ara ve çelişki bırakma:
   - `5000` yalnızca "migration varsayılanı" veya tarihi not olarak geçmeli; çalışan değer her yerde `7500` olmalı.
   - `MAIL_ENABLED=false + simülasyon` gibi eski iddia kalmamalı; mevcut durum `MAIL_ENABLED=true` + gerçek SMTP olmalı. Gerçek gönderimler kullanıcı onayıyla yapılır; raporda adres, parola veya sır yazılmaz ve "mailler kullanıcıda" kararı korunur.
   - `dependency:go-offline` takılması güncel sorun olarak yazılmamalı; backend build/deploy başarısı görünmeli.
   - `en fazla 2 düzeltme turu` kalmamalı; `en fazla 3 düzeltme turu` olmalı.
   - UX provası yapıldıysa rapor yolunu ve tetikleyici ifadeyi yaz; yapılmadıysa "prova edilmedi" notu korunur.
5. **Rapor ver:** Kullanıcıya yalnızca kısa özet: değişen bölümler, eklenen görev/rapor yolları, doğrulama notu ve commit yapılmadığı.

## Üslup

- Türkçe, mevcut dosyanın tonu ve madde yapısı korunur.
- Dosya yolları ve rapor yolları tam ve tırnak içinde yazılır.
- Kod yorumu eklenmez; kaynak koda dokunulmaz.
- Belirsiz bir sayı/fark varsa tahmin etme; "son doğrulanan değer X, sonrasında yeniden okunmadı" de.
