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
