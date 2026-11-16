package com.musfar.talep.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "talep_tedarikci_formlari")
public class TalepTedarikciFormu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "talep_tedarikci_id", nullable = false)
    private Long talepTedarikciId;

    @Column(name = "yukleyen_id", nullable = false)
    private Long yukleyenId;

    @Column(name = "yukleyen_ad", length = 120)
    private String yukleyenAd;

    @Column(name = "yuklenme_tarihi", nullable = false)
    private LocalDateTime yuklenmeTarihi;

    @Column(name = "dosya_yolu", nullable = false, length = 120)
    private String dosyaYolu;

    @Column(name = "dosya_adi", length = 255)
    private String dosyaAdi;

    @Column(name = "satin_alma_notu", length = 500)
    private String satinAlmaNotu;

    @Enumerated(EnumType.STRING)
    @Column(name = "amir_durumu", nullable = false, length = 20)
    private AmirFormDurumu amirDurumu = AmirFormDurumu.BEKLIYOR;

    @Column(name = "amir_notu", length = 500)
    private String amirNotu;

    @Column(name = "amir_karar_tarihi")
    private LocalDateTime amirKararTarihi;

    @Column(name = "amir_karar_veren_id")
    private Long amirKararVerenId;

    @Column(name = "amir_karar_veren_ad", length = 120)
    private String amirKararVerenAd;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTalepTedarikciId() {
        return talepTedarikciId;
    }

    public void setTalepTedarikciId(Long talepTedarikciId) {
        this.talepTedarikciId = talepTedarikciId;
    }

    public Long getYukleyenId() {
        return yukleyenId;
    }

    public void setYukleyenId(Long yukleyenId) {
        this.yukleyenId = yukleyenId;
    }

    public String getYukleyenAd() {
        return yukleyenAd;
    }

    public void setYukleyenAd(String yukleyenAd) {
        this.yukleyenAd = yukleyenAd;
    }

    public LocalDateTime getYuklenmeTarihi() {
        return yuklenmeTarihi;
    }

    public void setYuklenmeTarihi(LocalDateTime yuklenmeTarihi) {
        this.yuklenmeTarihi = yuklenmeTarihi;
    }

    public String getDosyaYolu() {
        return dosyaYolu;
    }

    public void setDosyaYolu(String dosyaYolu) {
        this.dosyaYolu = dosyaYolu;
    }

    public String getDosyaAdi() {
        return dosyaAdi;
    }

    public void setDosyaAdi(String dosyaAdi) {
        this.dosyaAdi = dosyaAdi;
    }

    public String getSatinAlmaNotu() {
        return satinAlmaNotu;
    }

    public void setSatinAlmaNotu(String satinAlmaNotu) {
        this.satinAlmaNotu = satinAlmaNotu;
    }

    public AmirFormDurumu getAmirDurumu() {
        return amirDurumu;
    }

    public void setAmirDurumu(AmirFormDurumu amirDurumu) {
        this.amirDurumu = amirDurumu;
    }

    public String getAmirNotu() {
        return amirNotu;
    }

    public void setAmirNotu(String amirNotu) {
        this.amirNotu = amirNotu;
    }

    public LocalDateTime getAmirKararTarihi() {
        return amirKararTarihi;
    }

    public void setAmirKararTarihi(LocalDateTime amirKararTarihi) {
        this.amirKararTarihi = amirKararTarihi;
    }

    public Long getAmirKararVerenId() {
        return amirKararVerenId;
    }

    public void setAmirKararVerenId(Long amirKararVerenId) {
        this.amirKararVerenId = amirKararVerenId;
    }

    public String getAmirKararVerenAd() {
        return amirKararVerenAd;
    }

    public void setAmirKararVerenAd(String amirKararVerenAd) {
        this.amirKararVerenAd = amirKararVerenAd;
    }
}
