ALTER TABLE talep_tedarikci
    ADD COLUMN teklif_fiyati DECIMAL(12, 2) NULL,
    ADD COLUMN teslim_suresi VARCHAR(100) NULL,
    ADD COLUMN teklif_notu VARCHAR(1000) NULL,
    ADD COLUMN teklif_kayit_tarihi DATETIME(6) NULL;

UPDATE talep_tedarikci tt
    JOIN (
        SELECT talep_id, MIN(id) AS ilk_id
        FROM talep_tedarikci
        GROUP BY talep_id
    ) ilk ON ilk.ilk_id = tt.id
    JOIN talepler t ON t.id = tt.talep_id
SET tt.teklif_fiyati = t.teklif_fiyati,
    tt.teslim_suresi = t.teklif_teslim_suresi,
    tt.teklif_notu = LEFT(t.teklif_notu, 1000),
    tt.teklif_kayit_tarihi = t.updated_at
WHERE t.teklif_fiyati IS NOT NULL
  AND tt.teklif_fiyati IS NULL;
