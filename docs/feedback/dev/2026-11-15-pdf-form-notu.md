# Satın Alma Formu (PDF/Yazdır) — Geliştirici Notu (2026-11-15)

## Durum
- PDF üretimi **frontend yazdırılabilir forma** taşındı: "PDF İndir" → `/talep/:id/satin-alma-formu?print=1` açılır ve `window.print()` tetiklenir (tarayıcı "PDF olarak kaydet").
- 3000 (Docker/nginx) eski image gösteriyorsa `docker compose up -d --build` gerekli; build uzun sürebilir (backend dependency).

## Dosyalar
- Frontend form/rota/stil: `frontend/src/pages/SatinAlmaFormuYazdir.tsx`, `frontend/src/App.tsx`, `frontend/src/styles.css`
- Tetikleme: `frontend/src/api.ts` (`satinalmaFormuIndir`), `frontend/src/pages/SatinAlmaPazarArastirma.tsx`
- Backend uyumluluk: `backend/src/main/java/com/musfar/talep/web/TalepController.java`, `backend/src/main/java/com/musfar/talep/service/TalepService.java`

## Görsel referans
- Şablon/resmiyet iyileştirmesi için istenirse örnek PDF `docs/feedback/dev/` altına manuel eklenebilir; form HTML/CSS `SatinAlmaFormuYazdir.tsx` + `styles.css` üzerinden güncellenir.
