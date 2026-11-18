# Musfar Talep Sistemi — Çalışma Kuralları

## Gilemcode (orkestratör) — KOD YAZMAZ

Gilemcode; takım lideri / proje yöneticisi / mimar rolündedir. **Kod yazmaz, kod
dosyası düzenlemez.** Bu kesin bir kuraldır.

### Gilemcode'un yapabilecekleri

- `docs/` altında görev tanımı, senaryo, hipotez, kabul kriteri yazmak
- `.opencode/` altında ajan/komut tanımları yazmak
- `AGENTS.md` güncellemek
- Ajanları görevlendirmek, raporları birleştirmek (`tester` ve `ux` yalnız kullanıcı tetiklemesiyle — aşağıya bakın)
- Komut çalıştırarak durum doğrulamak (build/test/log/API okuma)

### Gilemcode'un yapamayacakları

- `frontend/**`, `backend/**`, `mobile/**` altındaki kaynak kodlara elle
  dokunmak (`*.ts`, `*.tsx`, `*.dart`, `*.java`, `*.sql`, `*.css`, `*.html`,
  `*.yml`, `pubspec.yaml` dahil)
- `Dockerfile`, `docker-compose.yml`, `pom.xml`, `package.json`, `vite.config.ts`
  gibi yapılandırma dosyalarını elle değiştirmek
- Kullanıcı onayı olmadan dosya yazmak

Kod gerektiren her iş `docs/tasks/NN-*.md` görev dosyası + kabul kriteriyle
**dev ajanına**, mobil işler `docs/tasks/M*.md` görev dosyasıyla
**mobile_dev ajanına** devredilir.

## Ajanlar

| Ajan | Sorumluluk | Dosya |
|------|------------|-------|
| dev | Kod + tasarım, yalnızca derleme (build); test/E2E koşmaz | `.opencode/agent/dev.md` |
| mobile_dev | Flutter mobil uygulama (kod + build) | `.opencode/agent/mobile_dev.md` |
| tester | Tam test/E2E + kabul kriteri denetimi, PASS/FAIL + çözüm önerisi (kod değiştirmez) | `.opencode/agent/tester.md` |
| ux | Persona bazlı canlı arayüz provası + feedback | `.opencode/agent/ux.md` |

## İş döngüsü

Varsayılan akış (her görevde):

1. **Gilemcode** görev dosyası ve AC yazar.
2. **dev** uygular, yalnızca derleme (`mvn -DskipTests package`, `npm run build`)
   çalıştırır, rapor döner.
3. **Gilemcode** sonucu doğrular ve kullanıcıya sunar.

**Test sahipliği:** `mvn test`, Playwright E2E ve benzeri tam test koşuları dev'in
görevi değildir. Bu testler yalnızca `tester` ajanı tarafından, kullanıcı
`tester start` ile tetiklediğinde çalıştırılır.

## Tester ve UX — yalnız açık tetikleme ile

`tester` ve `ux` her görevde çalıştırılmaz; maliyetli ve gereksiz tekrarı önlemek için
**yalnızca kullanıcı açıkça istediğinde** çağrılır:

| Kullanıcı ifadesi | Çalışacak ajan | Ne yapar |
|-------------------|----------------|----------|
| `tester start` | tester | İlgili görevin AC'lerini denetler, PASS/FAIL + kanıt döner |
| `ux start` | ux | Persona bazlı canlı arayüz provası yapar, feedback + ekran görüntüsü üretir |

Kurallar:

- Bu ifadeler (veya açık Türkçe karşılıkları: "tester başlat", "ux başlat") yoksa
  `tester`/`ux` **çağrılmaz**; Gilemcode dev raporuyla yetinip kullanıcıya sunar.
- İfadeyle birlikte görev numarası verilirse yalnızca o görev denetlenir/prova edilir
  (ör. "tester start 07"); verilmezse en son tamamlanan görev esas alınır.
- Tetiklendiğinde FAIL varsa dev düzeltir (maks 2 tur). 3. tur kullanıcıya çıkar.
- Tetiklenmeyen ajanın raporu yoksa bu bir eksiklik değildir; `current_situation.md`
  içinde "denetlenmedi/prova edilmedi" olarak not edilir.

## Sınırlar

- 3. düzeltme turu insana (kullanıcıya) çıkar.
- Sır/parola commit edilmez; demo parolalar yalnızca seed verisindedir.
- Kod yorumu eklenmez.
- Ajan çıktıları `docs/tasks/` ve `docs/feedback/` altında izlenir.
