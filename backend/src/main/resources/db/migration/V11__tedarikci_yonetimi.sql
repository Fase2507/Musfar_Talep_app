CREATE TABLE tedarikciler (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ad VARCHAR(150) NOT NULL,
    sektor VARCHAR(100) NOT NULL,
    yetkili_kisi VARCHAR(150) NULL,
    iletisim_bilgisi VARCHAR(255) NOT NULL,
    aktif BOOLEAN NOT NULL DEFAULT TRUE,
    olusturulma_tarihi DATETIME(6) NOT NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE talep_tedarikci (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    talep_id BIGINT NOT NULL,
    tedarikci_id BIGINT NOT NULL,
    teklif_isteme_tarihi DATETIME(6) NULL,
    CONSTRAINT fk_talep_tedarikci_talep FOREIGN KEY (talep_id) REFERENCES talepler (id),
    CONSTRAINT fk_talep_tedarikci_tedarikci FOREIGN KEY (tedarikci_id) REFERENCES tedarikciler (id),
    CONSTRAINT uk_talep_tedarikci UNIQUE (talep_id, tedarikci_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_tedarikciler_ad ON tedarikciler (ad);
CREATE INDEX ix_tedarikciler_sektor ON tedarikciler (sektor);
CREATE INDEX ix_tedarikciler_aktif ON tedarikciler (aktif);
CREATE INDEX ix_talep_tedarikci_talep ON talep_tedarikci (talep_id);
CREATE INDEX ix_talep_tedarikci_tedarikci ON talep_tedarikci (tedarikci_id);
