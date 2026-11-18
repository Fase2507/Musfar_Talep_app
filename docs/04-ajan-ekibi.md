# Ajan Ekibi ve Çalışma Protokolü

## Ekip

| Ajan | Dosya | Görev | Yetki |
|------|-------|-------|-------|
| Gilemcode (orkestratör) | — (ana oturum) | Görev tanımı, kabul kriteri, ajanlar arası devir, karar | Tümü |
| dev | `.opencode/agent/dev.md` | Kod + tasarım | Yazma, komut çalıştırma |
| tester | `.opencode/agent/tester.md` | Bağımsız denetim + çözüm önerisi | Salt okunur; komut çalıştırabilir |
| ux | `.opencode/agent/ux.md` | Persona bazlı canlı kullanıcı provası + geri bildirim | Sadece `docs/feedback/` yazma; Playwright |

## Döngü

```
Gilemcode: görev dosyası yazar (docs/tasks/NN-*.md) + kabul kriterleri
   ↓
dev: uygular, build çalıştırır, rapor döner
   ↓
tester: AC'lere göre denetler (PASS/FAIL + öneri)
   ↓  FAIL varsa (maks 2 tur)
dev: düzeltir → tester tekrar
   ↓ PASS
ux: 3 persona ile canlı prova, feedback dosyası yazar
   ↓
Gilemcode: bulguları birleştirir → yeni görev veya kapanış
```

## Kurallar

- Her turda maksimum 2 düzeltme döngüsü; 3. turda konu insana (kullanıcıya) çıkar.
- dev, kapsam dışına çıkmaz; yeni bağımlılık eklerken gerekçesini raporlar.
- tester kodu değiştirmez; yalnızca bulgu + yeniden üretim adımı + çözüm önerisi verir.
- ux uygulama koduna dokunmaz; bulguları `docs/feedback/` altına yazar.
- Hiçbir ajan sır/parola commit etmez; demo parolalar yalnızca seed verisindedir.
- Ajanlar yeni opencode oturumunda görünür: tanımlar eklendikten sonra opencode'u
  yeniden başlatmak gerekir.

## Artefaktlar

```
docs/
├── 00-hedef-sirket.md
├── 01-hipotezler.md
├── 02-senaryo.md
├── 03-mvp-kapsam-ve-kabul-kriterleri.md
├── 04-ajan-ekibi.md
├── tasks/        görev tanımları (Gilemcode yazar)
└── feedback/     test ve UX bulguları
```

## Devir formatı

dev raporu:
```
TAMAM / KISMİ / BLOKE
Değişen dosyalar:
Çalıştırılan komutlar + sonuç:
Riskler / notlar:
```

tester raporu:
```
SONUÇ: PASS / FAIL (AC listesi bazında)
FAIL: AC-xx — bulgu, yeniden üretim adımı, öneri
Kapsam dışı gözlemler:
```

ux raporu:
```
Persona: ...
Akış: ...
Sorunlar (öncelik: yüksek/orta/düşük): ...
Alıntı/ekran: ...
```

---

## Güncelleme — 2026-11-17 (ekip ve protokol durumu)

Bu bölüm 2026-11-17 itibarıyla güncel çalışma düzenini yansıtır; yukarıdaki
protokol ilk tasarım olarak korunmuştur. Kuralların güncel kaynağı `AGENTS.md`.

**Ekibin güncel hali:**

| Ajan | Dosya | Görev | Yetki |
|------|-------|-------|-------|
| Gilemcode (orkestratör) | — (ana oturum) | Görev tanımı, AC, devir, durum doğrulama | Tümü — **ama kod yazmaz** (frontend/backend/mobile kaynak + konfig dokunulmaz) |
| dev | `.opencode/agent/dev.md` | Web kodu + tasarım + build | Yazma, komut |
| **mobile_dev** | `.opencode/agent/mobile_dev.md` | Flutter mobil (kod + build) | Yalnız `mobile/**`; M-önekli görevler |
| tester | `.opencode/agent/tester.md` | Bağımsız AC denetimi | Salt okunur + komut |
| ux | `.opencode/agent/ux.md` | Persona provası + feedback | `docs/feedback/` + Playwright |

**Protokolde değişenler:**
- **Tester ve UX yalnız kullanıcı tetiklemesiyle çalışır** (`tester start [N]` /
  `ux start [N]`); her görevde otomatik koşulmaz. Tetiklenmeyen ajan eksikliği
  "denetlenmedi/prova edilmedi" olarak `current_situation.md`'de not edilir.
- Görev numaralandırma: web görevleri `NN-*.md` → dev; mobil görevler `M*.md`
  → mobile_dev (M01 tamam).
- Uçtan uca geçmiş (Görev 1–20 + M01): tam görev tablosu `current_situation.md`
  8. bölümde; raporlar `docs/feedback/{dev,mobile_dev,tester,ux}/` altında.

**Artefakt ağacının güncel hali:**

```
docs/
├── 00-hedef-sirket.md          (bu oturumda zaman damgalı güncelleme eklendi)
├── 01-hipotezler.md            (dito)
├── 02-senaryo.md               (dito)
├── 03-mvp-kapsam-ve-kabul-kriterleri.md  (dito)
├── 04-ajan-ekibi.md            (bu dosya)
├── 05-senaryo-satinalma-pazar-arastirma.md
├── current_situation.md        (canlı durum kaydı — güncel gerçek)
├── log-sozlesmesi.md
├── mobil_review.md             (M01 kaynak metni)
├── tasks/        NN-*.md (web) + M*.md (mobil) görev tanımları
└── feedback/     dev/, mobile_dev/, tester/, ux/, ekranlar/
```
