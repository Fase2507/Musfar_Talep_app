# Görev 105 — Deploy SSH anahtar biçimini düzelt

## Sorun

2026-12-27 tarihli “Deploy to VPS” çalıştırmasında `ssh` adımı `Load key "...": error in libcrypto` ve ardından `Permission denied (publickey)` hatasıyla sonlandı. VPS bağlantısı kurulmadan önce SSH anahtar dosyası okunamadığı için, Actions secret'ındaki anahtarın satır sonu biçimi normalize edilmelidir. Sorun sunucu tarafındaki deploy komutlarında değildir.

## Kapsam

`.github/workflows/deploy.yml` içindeki deploy adımında `VPS_SSH_KEY` girdisini güvenli şekilde hazırla:

- Gerçek satır sonlu SSH private key değerleri çalışmaya devam etmeli.
- `\n` biçiminde kaçışlı satır sonları ve CRLF girdileri normalize edilmeli.
- Anahtar içeriği loglara yazılmamalı; private key'e ait örnek veya sır eklenmemeli.
- Deployment'ın kalan adımları değiştirilmemeli.

## Kabul kriterleri

- Anahtar dosyasına yazılmadan önce satır sonları normalize edilir.
- Workflow shell sözdizimi geçerlidir.
- Çalışan `Deploy over SSH` adımı mevcut varsayılanları ve uzak deploy akışını korur.
- Değişiklik yalnızca deploy workflow'u ile sınırlıdır.

## Doğrulama

- YAML/workflow biçimini ve değişen shell bloğunun sözdizimini kontrol et.
- Test/E2E çalıştırma; bu görev için kullanıcı açıkça test istemedi.
