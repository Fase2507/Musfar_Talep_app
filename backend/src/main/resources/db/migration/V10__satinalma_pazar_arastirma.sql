ALTER TABLE talepler
    ADD COLUMN satin_alma_formu_durumu VARCHAR(30) NULL DEFAULT 'BEKLIYOR',
    ADD COLUMN tedarikci_listesi TEXT NULL,
    ADD COLUMN teklif_fiyati DECIMAL(12, 2) NULL,
    ADD COLUMN teklif_teslim_suresi VARCHAR(100) NULL,
    ADD COLUMN teklif_notu TEXT NULL,
    ADD COLUMN satin_alma_formu_dokumu VARCHAR(255) NULL,
    ADD COLUMN amir_onay_tarihi DATETIME(6) NULL,
    ADD COLUMN amir_onay_notu TEXT NULL;
