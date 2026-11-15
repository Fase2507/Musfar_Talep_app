package com.musfar.talep.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "dogrulama_kodlari")
public class DogrulamaKodu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kullanici_id")
    private Long kullaniciId;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(nullable = false, length = 30)
    private String tur;

    @Column(name = "kod_hash", nullable = false, length = 100)
    private String kodHash;

    @Column(name = "son_kullanma", nullable = false)
    private Instant sonKullanma;

    @Column(nullable = false)
    private boolean kullanildi = false;

    @Column(name = "deneme_sayisi", nullable = false)
    private int denemeSayisi = 0;

    @Column(nullable = false)
    private Instant olusturulma = Instant.now();

    @Column(name = "gonderen_ip", length = 45)
    private String gonderenIp;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getKullaniciId() { return kullaniciId; }
    public void setKullaniciId(Long kullaniciId) { this.kullaniciId = kullaniciId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTur() { return tur; }
    public void setTur(String tur) { this.tur = tur; }
    public String getKodHash() { return kodHash; }
    public void setKodHash(String kodHash) { this.kodHash = kodHash; }
    public Instant getSonKullanma() { return sonKullanma; }
    public void setSonKullanma(Instant sonKullanma) { this.sonKullanma = sonKullanma; }
    public boolean isKullanildi() { return kullanildi; }
    public void setKullanildi(boolean kullanildi) { this.kullanildi = kullanildi; }
    public int getDenemeSayisi() { return denemeSayisi; }
    public void setDenemeSayisi(int denemeSayisi) { this.denemeSayisi = denemeSayisi; }
    public Instant getOlusturulma() { return olusturulma; }
    public void setOlusturulma(Instant olusturulma) { this.olusturulma = olusturulma; }
    public String getGonderenIp() { return gonderenIp; }
    public void setGonderenIp(String gonderenIp) { this.gonderenIp = gonderenIp; }
}
