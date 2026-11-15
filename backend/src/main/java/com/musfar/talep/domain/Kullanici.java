package com.musfar.talep.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "kullanicilar")
public class Kullanici {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ad_soyad", nullable = false, length = 100)
    private String adSoyad;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "sifre_hash", nullable = false, length = 100)
    private String sifreHash;

    @Column(nullable = false)
    private boolean aktif = true;

    @Column(name = "email_dogrulandi", nullable = false)
    private boolean emailDogrulandi = true;

    @Column(name = "sifre_degisim_tarihi")
    private java.time.Instant sifreDegisimTarihi;

    @Column(name = "olusturulma_tarihi", nullable = false)
    private java.time.Instant olusturulmaTarihi = java.time.Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Rol rol;

    @Column(nullable = false, length = 100)
    private String birim;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAdSoyad() {
        return adSoyad;
    }

    public void setAdSoyad(String adSoyad) {
        this.adSoyad = adSoyad;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSifreHash() {
        return sifreHash;
    }

    public void setSifreHash(String sifreHash) {
        this.sifreHash = sifreHash;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public String getBirim() {
        return birim;
    }

    public void setBirim(String birim) {
        this.birim = birim;
    }

    public boolean isAktif() {
        return aktif;
    }

    public void setAktif(boolean aktif) {
        this.aktif = aktif;
    }

    public boolean isEmailDogrulandi() {
        return emailDogrulandi;
    }

    public void setEmailDogrulandi(boolean emailDogrulandi) {
        this.emailDogrulandi = emailDogrulandi;
    }

    public java.time.Instant getSifreDegisimTarihi() {
        return sifreDegisimTarihi;
    }

    public void setSifreDegisimTarihi(java.time.Instant sifreDegisimTarihi) {
        this.sifreDegisimTarihi = sifreDegisimTarihi;
    }

    public java.time.Instant getOlusturulmaTarihi() {
        return olusturulmaTarihi;
    }

    public void setOlusturulmaTarihi(java.time.Instant olusturulmaTarihi) {
        this.olusturulmaTarihi = olusturulmaTarihi;
    }
}
