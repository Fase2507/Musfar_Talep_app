ALTER TABLE talepler
    ADD COLUMN miktar INTEGER NULL DEFAULT 1,
    ADD COLUMN aciliyet VARCHAR(20) NULL,
    ADD COLUMN tedarikci_butce VARCHAR(255) NULL,
    ADD COLUMN yorum_eksik_bilgi TEXT NULL,
    ADD COLUMN mukerrer_uyarisi_gonderildi_mi BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX ix_talepler_mukerrer ON talepler (talep_eden_id, aciliyet, created_at);
