CREATE TABLE kullanicilar (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ad_soyad VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    sifre_hash CHAR(64) NOT NULL,
    rol VARCHAR(30) NOT NULL,
    birim VARCHAR(100) NOT NULL,
    CONSTRAINT uk_kullanici_email UNIQUE (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE talepler (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    baslik VARCHAR(120) NOT NULL,
    aciklama VARCHAR(1000) NOT NULL,
    kategori VARCHAR(30) NOT NULL,
    durum VARCHAR(30) NOT NULL,
    talep_eden_id BIGINT NOT NULL,
    talep_eden_ad VARCHAR(100) NOT NULL,
    birim VARCHAR(100) NOT NULL,
    tutar_tahmini DECIMAL(12, 2) NULL,
    foto_yolu VARCHAR(255) NULL,
    foto_adi VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_talep_kullanici FOREIGN KEY (talep_eden_id) REFERENCES kullanicilar (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE INDEX ix_talepler_durum ON talepler (durum);
CREATE INDEX ix_talepler_kategori ON talepler (kategori);
CREATE INDEX ix_talepler_created_at ON talepler (created_at);

INSERT INTO kullanicilar (ad_soyad, email, sifre_hash, rol, birim) VALUES
    ('Elif Yılmaz', 'elif@musfar.local', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'CALISAN', 'İdari İşler'),
    ('Burak Şen', 'burak@musfar.local', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'CALISAN', 'Servis Koordinasyon'),
    ('Merve Aydın', 'merve@musfar.local', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'CALISAN', 'Muhasebe'),
    ('Onur Çelik', 'onur@musfar.local', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'CALISAN', 'IT'),
    ('Murat Demir', 'murat@musfar.local', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'BIRIM_AMIRI', 'İdari İşler'),
    ('Zeynep Kaya', 'zeynep@musfar.local', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'SATIN_ALMA', 'Satın Alma'),
    ('Hakan Arslan', 'hakan@musfar.local', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'BIRIM_AMIRI', 'Servis Koordinasyon'),
    ('Selin Koç', 'selin@musfar.local', '03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4', 'ADMIN', 'Yönetim');

INSERT INTO talepler (baslik, aciklama, kategori, durum, talep_eden_id, talep_eden_ad, birim, tutar_tahmini, created_at, updated_at) VALUES
    ('Tuvalet peçetesi bitti', '2. kat kadın tuvaletinde peçete bitti, dolap tamamen boş.', 'TEMIZLIK', 'YENI', 1, 'Elif Yılmaz', 'İdari İşler', 350.00, NOW() - INTERVAL 2 HOUR, NOW() - INTERVAL 2 HOUR),
    ('Kahve makinesi için karton bardak', 'Mutfaktaki karton bardak bitti, 1000 adet yeterli olur.', 'SARF_MALZEME', 'ONAY_BEKLIYOR', 2, 'Burak Şen', 'Servis Koordinasyon', 480.00, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY),
    ('IT: 2 adet kablosuz klavye', 'Satış ekibi için iki adet kablosuz klavye talep ediyorum.', 'IT_EKIPMAN', 'YENI', 4, 'Onur Çelik', 'IT', 1800.00, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY),
    ('Atölye için nitril eldiven (L beden)', 'Atölyede eldiven stoğu azaldı, bir koli L beden gerekiyor.', 'ATOLYE_IG', 'YENI', 7, 'Hakan Arslan', 'Servis Koordinasyon', 1250.00, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY),
    ('A4 fotokopi kağıdı 5 koli', 'Muhasebe arşiv yazıcıları için 5 koli A4 kağıt.', 'KIRTASIYE', 'ONAYLANDI', 3, 'Merve Aydın', 'Muhasebe', 1450.00, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 3 DAY);
