ALTER TABLE kullanicilar
    MODIFY sifre_hash VARCHAR(100) NOT NULL,
    ADD COLUMN aktif BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN email_dogrulandi BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN sifre_degisim_tarihi DATETIME(6) NULL,
    ADD COLUMN olusturulma_tarihi DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6);

CREATE TABLE dogrulama_kodlari (
    id BIGINT NOT NULL AUTO_INCREMENT,
    kullanici_id BIGINT NULL,
    email VARCHAR(150) NOT NULL,
    tur VARCHAR(30) NOT NULL,
    kod_hash VARCHAR(100) NOT NULL,
    son_kullanma DATETIME(6) NOT NULL,
    kullanildi BOOLEAN NOT NULL DEFAULT FALSE,
    deneme_sayisi INT NOT NULL DEFAULT 0,
    olusturulma DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    gonderen_ip VARCHAR(45) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_dogrulama_kullanici FOREIGN KEY (kullanici_id) REFERENCES kullanicilar (id),
    INDEX idx_dogrulama_email_tur (email, tur, kullanildi),
    INDEX idx_dogrulama_son_kullanma (son_kullanma)
);

CREATE TABLE oturumlar (
    id BIGINT NOT NULL AUTO_INCREMENT,
    kullanici_id BIGINT NOT NULL,
    token_hash CHAR(64) NOT NULL,
    olusturulma DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    son_kullanma DATETIME(6) NOT NULL,
    iptal BOOLEAN NOT NULL DEFAULT FALSE,
    ip VARCHAR(45) NULL,
    user_agent VARCHAR(255) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_oturumlar_token_hash (token_hash),
    INDEX idx_oturumlar_kullanici (kullanici_id),
    INDEX idx_oturumlar_son_kullanma (son_kullanma),
    CONSTRAINT fk_oturumlar_kullanici FOREIGN KEY (kullanici_id) REFERENCES kullanicilar (id)
);
