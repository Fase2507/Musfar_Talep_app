CREATE TABLE talep_fkf_sof_belgeleri (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    talep_id BIGINT NOT NULL UNIQUE,
    gonderilen_dosya_adi VARCHAR(255) NULL,
    gonderilen_dosya_yolu VARCHAR(255) NULL,
    gonderen_id BIGINT NULL,
    gonderen_ad VARCHAR(255) NULL,
    gonderim_tarihi DATETIME NULL,
    onayli_dosya_adi VARCHAR(255) NULL,
    onayli_dosya_yolu VARCHAR(255) NULL,
    onaylayan_id BIGINT NULL,
    onaylayan_ad VARCHAR(255) NULL,
    onay_tarihi DATETIME NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT fk_fkf_sof_talep FOREIGN KEY (talep_id) REFERENCES talepler (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
