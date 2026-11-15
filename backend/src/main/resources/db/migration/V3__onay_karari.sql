ALTER TABLE talepler
    ADD COLUMN karar_veren_id BIGINT NULL,
    ADD COLUMN karar_veren_ad VARCHAR(100) NULL,
    ADD COLUMN karar_tarihi DATETIME(6) NULL,
    ADD COLUMN karar_notu VARCHAR(500) NULL,
    ADD COLUMN red_gerekcesi VARCHAR(500) NULL;
