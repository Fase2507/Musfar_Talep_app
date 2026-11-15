ALTER TABLE talepler
    ADD COLUMN satin_alindi_mi BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN teslim_edildi_mi BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN satin_alma_tarihi DATETIME(6) NULL,
    ADD COLUMN teslim_tarihi DATETIME(6) NULL,
    ADD COLUMN satin_alan_id BIGINT NULL,
    ADD COLUMN satin_alan_ad VARCHAR(100) NULL,
    ADD COLUMN teslim_eden_id BIGINT NULL,
    ADD COLUMN teslim_eden_ad VARCHAR(100) NULL,
    ADD COLUMN onay2_id BIGINT NULL,
    ADD COLUMN onay2_tarihi DATETIME(6) NULL,
    ADD COLUMN sira INTEGER NULL;

CREATE INDEX ix_talepler_satin_kuyruk ON talepler (satin_alindi_mi, teslim_edildi_mi, durum);
