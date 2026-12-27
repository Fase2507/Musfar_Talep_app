package com.musfar.talep.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "talep_fkf_sof_belgeleri")
public class TalepFkfSofBelgesi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "talep_id", nullable = false, unique = true)
    private Long talepId;

    @Column(name = "gonderilen_dosya_adi", length = 255)
    private String gonderilenDosyaAdi;

    @Column(name = "gonderilen_dosya_yolu", length = 255)
    private String gonderilenDosyaYolu;

    @Column(name = "gonderen_id")
    private Long gonderenId;

    @Column(name = "gonderen_ad", length = 255)
    private String gonderenAd;

    @Column(name = "gonderim_tarihi")
    private LocalDateTime gonderimTarihi;

    @Column(name = "onayli_dosya_adi", length = 255)
    private String onayliDosyaAdi;

    @Column(name = "onayli_dosya_yolu", length = 255)
    private String onayliDosyaYolu;

    @Column(name = "onaylayan_id")
    private Long onaylayanId;

    @Column(name = "onaylayan_ad", length = 255)
    private String onaylayanAd;

    @Column(name = "onay_tarihi")
    private LocalDateTime onayTarihi;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTalepId() {
        return talepId;
    }

    public void setTalepId(Long talepId) {
        this.talepId = talepId;
    }

    public String getGonderilenDosyaAdi() {
        return gonderilenDosyaAdi;
    }

    public void setGonderilenDosyaAdi(String gonderilenDosyaAdi) {
        this.gonderilenDosyaAdi = gonderilenDosyaAdi;
    }

    public String getGonderilenDosyaYolu() {
        return gonderilenDosyaYolu;
    }

    public void setGonderilenDosyaYolu(String gonderilenDosyaYolu) {
        this.gonderilenDosyaYolu = gonderilenDosyaYolu;
    }

    public Long getGonderenId() {
        return gonderenId;
    }

    public void setGonderenId(Long gonderenId) {
        this.gonderenId = gonderenId;
    }

    public String getGonderenAd() {
        return gonderenAd;
    }

    public void setGonderenAd(String gonderenAd) {
        this.gonderenAd = gonderenAd;
    }

    public LocalDateTime getGonderimTarihi() {
        return gonderimTarihi;
    }

    public void setGonderimTarihi(LocalDateTime gonderimTarihi) {
        this.gonderimTarihi = gonderimTarihi;
    }

    public String getOnayliDosyaAdi() {
        return onayliDosyaAdi;
    }

    public void setOnayliDosyaAdi(String onayliDosyaAdi) {
        this.onayliDosyaAdi = onayliDosyaAdi;
    }

    public String getOnayliDosyaYolu() {
        return onayliDosyaYolu;
    }

    public void setOnayliDosyaYolu(String onayliDosyaYolu) {
        this.onayliDosyaYolu = onayliDosyaYolu;
    }

    public Long getOnaylayanId() {
        return onaylayanId;
    }

    public void setOnaylayanId(Long onaylayanId) {
        this.onaylayanId = onaylayanId;
    }

    public String getOnaylayanAd() {
        return onaylayanAd;
    }

    public void setOnaylayanAd(String onaylayanAd) {
        this.onaylayanAd = onaylayanAd;
    }

    public LocalDateTime getOnayTarihi() {
        return onayTarihi;
    }

    public void setOnayTarihi(LocalDateTime onayTarihi) {
        this.onayTarihi = onayTarihi;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
