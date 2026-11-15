ALTER TABLE talepler
    ADD COLUMN silindi BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN silinme_tarihi DATETIME NULL,
    ADD COLUMN silen_id BIGINT NULL,
    ADD COLUMN silen_ad VARCHAR(100) NULL;

CREATE INDEX idx_talepler_silindi ON talepler (silindi);
