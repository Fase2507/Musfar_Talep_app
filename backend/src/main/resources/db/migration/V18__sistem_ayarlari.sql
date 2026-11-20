CREATE TABLE sistem_ayarlari (
    anahtar VARCHAR(100) NOT NULL PRIMARY KEY,
    deger VARCHAR(255) NOT NULL,
    aciklama VARCHAR(500) NULL
);

INSERT INTO sistem_ayarlari (anahtar, deger, aciklama) VALUES
('satin_alma_esigi', '5000', 'Bu tutarin ustundeki talepler ikinci onay gerektirir.');
