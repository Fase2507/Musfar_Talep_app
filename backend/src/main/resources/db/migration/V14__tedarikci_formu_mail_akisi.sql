ALTER TABLE tedarikciler ADD COLUMN e_posta VARCHAR(255) NULL;
CREATE UNIQUE INDEX uk_tedarikciler_e_posta ON tedarikciler (e_posta);

ALTER TABLE talep_tedarikci
    ADD COLUMN form_gonderildi_mi BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN form_gonderim_tarihi DATETIME(6) NULL,
    ADD COLUMN form_hata_mesaji VARCHAR(500) NULL;

CREATE TABLE talep_tedarikci_formlari (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    talep_tedarikci_id BIGINT NOT NULL,
    yukleyen_id BIGINT NOT NULL,
    yukleyen_ad VARCHAR(120) NULL,
    yuklenme_tarihi DATETIME(6) NOT NULL,
    dosya_yolu VARCHAR(120) NOT NULL,
    dosya_adi VARCHAR(255) NULL,
    satin_alma_notu VARCHAR(500) NULL,
    amir_durumu VARCHAR(20) NOT NULL,
    amir_notu VARCHAR(500) NULL,
    amir_karar_tarihi DATETIME(6) NULL,
    amir_karar_veren_id BIGINT NULL,
    amir_karar_veren_ad VARCHAR(120) NULL,
    CONSTRAINT fk_form_talep_tedarikci FOREIGN KEY (talep_tedarikci_id) REFERENCES talep_tedarikci (id),
    CONSTRAINT fk_form_yukleyen FOREIGN KEY (yukleyen_id) REFERENCES kullanicilar (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_form_talep_tedarikci ON talep_tedarikci_formlari (talep_tedarikci_id);

INSERT INTO tedarikciler (ad, sektor, yetkili_kisi, iletisim_bilgisi, e_posta, aktif, olusturulma_tarihi) VALUES
    ('fthsvr2026', 'Kırtasiye', NULL, 'fthsvr2026@gmail.com', 'fthsvr2026@gmail.com', TRUE, NOW()),
    ('fase2507', 'Gıda', NULL, 'fase2507@gmail.com', 'fase2507@gmail.com', TRUE, NOW()),
    ('fatihsever2002', 'Tekstil', NULL, 'fatihsever2002@gmail.com', 'fatihsever2002@gmail.com', TRUE, NOW()),
    ('emine43senlik', 'Elektrik-Elektronik', NULL, 'emine43senlik@gmail.com', 'emine43senlik@gmail.com', TRUE, NOW());
