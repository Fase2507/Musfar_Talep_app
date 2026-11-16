package com.musfar.talep.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "talep_tedarikci")
public class TalepTedarikci {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "talep_id", nullable = false)
    private Long talepId;

    @Column(name = "tedarikci_id", nullable = false)
    private Long tedarikciId;

    @Column(name = "teklif_isteme_tarihi")
    private LocalDateTime teklifIstemeTarihi;

    @Column(name = "form_gonderildi_mi", nullable = false)
    private boolean formGonderildiMi = false;

    @Column(name = "form_gonderim_tarihi")
    private LocalDateTime formGonderimTarihi;

    @Column(name = "form_hata_mesaji", length = 500)
    private String formHataMesaji;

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

    public Long getTedarikciId() {
        return tedarikciId;
    }

    public void setTedarikciId(Long tedarikciId) {
        this.tedarikciId = tedarikciId;
    }

    public LocalDateTime getTeklifIstemeTarihi() {
        return teklifIstemeTarihi;
    }

    public void setTeklifIstemeTarihi(LocalDateTime teklifIstemeTarihi) {
        this.teklifIstemeTarihi = teklifIstemeTarihi;
    }

    public boolean isFormGonderildiMi() {
        return formGonderildiMi;
    }

    public void setFormGonderildiMi(boolean formGonderildiMi) {
        this.formGonderildiMi = formGonderildiMi;
    }

    public LocalDateTime getFormGonderimTarihi() {
        return formGonderimTarihi;
    }

    public void setFormGonderimTarihi(LocalDateTime formGonderimTarihi) {
        this.formGonderimTarihi = formGonderimTarihi;
    }

    public String getFormHataMesaji() {
        return formHataMesaji;
    }

    public void setFormHataMesaji(String formHataMesaji) {
        this.formHataMesaji = formHataMesaji;
    }
}
