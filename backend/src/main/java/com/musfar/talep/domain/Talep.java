package com.musfar.talep.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "talepler")
public class Talep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String baslik;

    @Column(nullable = false, length = 1000)
    private String aciklama;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Kategori kategori;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Durum durum;

    @Column(name = "talep_eden_id", nullable = false)
    private Long talepEdenId;

    @Column(name = "talep_eden_ad", nullable = false, length = 100)
    private String talepEdenAd;

    @Column(nullable = false, length = 100)
    private String birim;

    @Column(name = "tutar_tahmini", precision = 12, scale = 2)
    private BigDecimal tutarTahmini;

    @Column(name = "foto_yolu", length = 255)
    private String fotoYolu;

    @Column(name = "foto_adi", length = 255)
    private String fotoAdi;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "karar_veren_id")
    private Long kararVerenId;

    @Column(name = "karar_veren_ad", length = 100)
    private String kararVerenAd;

    @Column(name = "karar_tarihi")
    private LocalDateTime kararTarihi;

    @Column(name = "karar_notu", length = 500)
    private String kararNotu;

    @Column(name = "red_gerekcesi", length = 500)
    private String redGerekcesi;

    @Column(nullable = false)
    private boolean silindi;

    @Column(name = "silinme_tarihi")
    private LocalDateTime silinmeTarihi;

    @Column(name = "silen_id")
    private Long silenId;

    @Column(name = "silen_ad", length = 100)
    private String silenAd;

    @Column(name = "satin_alindi_mi", nullable = false)
    private boolean satinAlindiMi;

    @Column(name = "teslim_edildi_mi", nullable = false)
    private boolean teslimEdildiMi;

    @Column(name = "satin_alma_tarihi")
    private LocalDateTime satinAlmaTarihi;

    @Column(name = "teslim_tarihi")
    private LocalDateTime teslimTarihi;

    @Column(name = "satin_alan_id")
    private Long satinAlanId;

    @Column(name = "satin_alan_ad", length = 100)
    private String satinAlanAd;

    @Column(name = "teslim_eden_id")
    private Long teslimEdenId;

    @Column(name = "teslim_eden_ad", length = 100)
    private String teslimEdenAd;

    @Column(name = "onay2_id")
    private Long onay2Id;

    @Column(name = "onay2_tarihi")
    private LocalDateTime onay2Tarihi;

    @Column(name = "onay2_ad", length = 100)
    private String onay2Ad;

    @Column(name = "onay2_notu", length = 500)
    private String onay2Notu;

    @Column(name = "sira")
    private Integer sira;

    @Column(name = "miktar")
    private Integer miktar;

    @Enumerated(EnumType.STRING)
    @Column(name = "aciliyet", length = 20)
    private Aciliyet aciliyet;

    @Column(name = "tedarikci_butce", length = 255)
    private String tedarikciButce;

    @Column(name = "yorum_eksik_bilgi", length = 1000)
    private String yorumEksikBilgi;

    @Column(name = "mukerrer_uyarisi_gonderildi_mi", nullable = false)
    private boolean mukerrerUyarisiGonderildiMi;

    @Enumerated(EnumType.STRING)
    @Column(name = "satin_alma_formu_durumu", length = 30)
    private SatinAlmaFormuDurumu satinAlmaFormuDurumu;

    @Column(name = "tedarikci_listesi", length = 1000)
    private String tedarikciListesi;

    @Column(name = "teklif_fiyati", precision = 12, scale = 2)
    private BigDecimal teklifFiyati;

    @Column(name = "teklif_teslim_suresi", length = 100)
    private String teklifTeslimSuresi;

    @Column(name = "teklif_notu", length = 1000)
    private String teklifNotu;

    @Column(name = "satin_alma_formu_dokumu", length = 255)
    private String satinAlmaFormuDokumu;

    @Column(name = "amir_onay_tarihi")
    private LocalDateTime amirOnayTarihi;

    @Column(name = "amir_onay_notu", length = 1000)
    private String amirOnayNotu;

    @PrePersist
    void olusturulurken() {
        LocalDateTime simdi = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        this.createdAt = simdi;
        this.updatedAt = simdi;
    }

    @PreUpdate
    void guncellenirken() {
        this.updatedAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBaslik() {
        return baslik;
    }

    public void setBaslik(String baslik) {
        this.baslik = baslik;
    }

    public String getAciklama() {
        return aciklama;
    }

    public void setAciklama(String aciklama) {
        this.aciklama = aciklama;
    }

    public Kategori getKategori() {
        return kategori;
    }

    public void setKategori(Kategori kategori) {
        this.kategori = kategori;
    }

    public Durum getDurum() {
        return durum;
    }

    public void setDurum(Durum durum) {
        this.durum = durum;
    }

    public Long getTalepEdenId() {
        return talepEdenId;
    }

    public void setTalepEdenId(Long talepEdenId) {
        this.talepEdenId = talepEdenId;
    }

    public String getTalepEdenAd() {
        return talepEdenAd;
    }

    public void setTalepEdenAd(String talepEdenAd) {
        this.talepEdenAd = talepEdenAd;
    }

    public String getBirim() {
        return birim;
    }

    public void setBirim(String birim) {
        this.birim = birim;
    }

    public BigDecimal getTutarTahmini() {
        return tutarTahmini;
    }

    public void setTutarTahmini(BigDecimal tutarTahmini) {
        this.tutarTahmini = tutarTahmini;
    }

    public String getFotoYolu() {
        return fotoYolu;
    }

    public void setFotoYolu(String fotoYolu) {
        this.fotoYolu = fotoYolu;
    }

    public String getFotoAdi() {
        return fotoAdi;
    }

    public void setFotoAdi(String fotoAdi) {
        this.fotoAdi = fotoAdi;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Long getKararVerenId() {
        return kararVerenId;
    }

    public void setKararVerenId(Long kararVerenId) {
        this.kararVerenId = kararVerenId;
    }

    public String getKararVerenAd() {
        return kararVerenAd;
    }

    public void setKararVerenAd(String kararVerenAd) {
        this.kararVerenAd = kararVerenAd;
    }

    public LocalDateTime getKararTarihi() {
        return kararTarihi;
    }

    public void setKararTarihi(LocalDateTime kararTarihi) {
        this.kararTarihi = kararTarihi;
    }

    public String getKararNotu() {
        return kararNotu;
    }

    public void setKararNotu(String kararNotu) {
        this.kararNotu = kararNotu;
    }

    public String getRedGerekcesi() {
        return redGerekcesi;
    }

    public void setRedGerekcesi(String redGerekcesi) {
        this.redGerekcesi = redGerekcesi;
    }

    public boolean isSilindi() {
        return silindi;
    }

    public void setSilindi(boolean silindi) {
        this.silindi = silindi;
    }

    public LocalDateTime getSilinmeTarihi() {
        return silinmeTarihi;
    }

    public void setSilinmeTarihi(LocalDateTime silinmeTarihi) {
        this.silinmeTarihi = silinmeTarihi;
    }

    public Long getSilenId() {
        return silenId;
    }

    public void setSilenId(Long silenId) {
        this.silenId = silenId;
    }

    public String getSilenAd() {
        return silenAd;
    }

    public void setSilenAd(String silenAd) {
        this.silenAd = silenAd;
    }

    public boolean isSatinAlindiMi() {
        return satinAlindiMi;
    }

    public void setSatinAlindiMi(boolean satinAlindiMi) {
        this.satinAlindiMi = satinAlindiMi;
    }

    public boolean isTeslimEdildiMi() {
        return teslimEdildiMi;
    }

    public void setTeslimEdildiMi(boolean teslimEdildiMi) {
        this.teslimEdildiMi = teslimEdildiMi;
    }

    public LocalDateTime getSatinAlmaTarihi() {
        return satinAlmaTarihi;
    }

    public void setSatinAlmaTarihi(LocalDateTime satinAlmaTarihi) {
        this.satinAlmaTarihi = satinAlmaTarihi;
    }

    public LocalDateTime getTeslimTarihi() {
        return teslimTarihi;
    }

    public void setTeslimTarihi(LocalDateTime teslimTarihi) {
        this.teslimTarihi = teslimTarihi;
    }

    public Long getSatinAlanId() {
        return satinAlanId;
    }

    public void setSatinAlanId(Long satinAlanId) {
        this.satinAlanId = satinAlanId;
    }

    public String getSatinAlanAd() {
        return satinAlanAd;
    }

    public void setSatinAlanAd(String satinAlanAd) {
        this.satinAlanAd = satinAlanAd;
    }

    public Long getTeslimEdenId() {
        return teslimEdenId;
    }

    public void setTeslimEdenId(Long teslimEdenId) {
        this.teslimEdenId = teslimEdenId;
    }

    public String getTeslimEdenAd() {
        return teslimEdenAd;
    }

    public void setTeslimEdenAd(String teslimEdenAd) {
        this.teslimEdenAd = teslimEdenAd;
    }

    public Long getOnay2Id() {
        return onay2Id;
    }

    public void setOnay2Id(Long onay2Id) {
        this.onay2Id = onay2Id;
    }

    public LocalDateTime getOnay2Tarihi() {
        return onay2Tarihi;
    }

    public void setOnay2Tarihi(LocalDateTime onay2Tarihi) {
        this.onay2Tarihi = onay2Tarihi;
    }

    public String getOnay2Ad() {
        return onay2Ad;
    }

    public void setOnay2Ad(String onay2Ad) {
        this.onay2Ad = onay2Ad;
    }

    public String getOnay2Notu() {
        return onay2Notu;
    }

    public void setOnay2Notu(String onay2Notu) {
        this.onay2Notu = onay2Notu;
    }

    public Integer getSira() {
        return sira;
    }

    public void setSira(Integer sira) {
        this.sira = sira;
    }

    public Integer getMiktar() {
        return miktar;
    }

    public void setMiktar(Integer miktar) {
        this.miktar = miktar;
    }

    public Aciliyet getAciliyet() {
        return aciliyet;
    }

    public void setAciliyet(Aciliyet aciliyet) {
        this.aciliyet = aciliyet;
    }

    public String getTedarikciButce() {
        return tedarikciButce;
    }

    public void setTedarikciButce(String tedarikciButce) {
        this.tedarikciButce = tedarikciButce;
    }

    public String getYorumEksikBilgi() {
        return yorumEksikBilgi;
    }

    public void setYorumEksikBilgi(String yorumEksikBilgi) {
        this.yorumEksikBilgi = yorumEksikBilgi;
    }

    public boolean isMukerrerUyarisiGonderildiMi() {
        return mukerrerUyarisiGonderildiMi;
    }

    public void setMukerrerUyarisiGonderildiMi(boolean mukerrerUyarisiGonderildiMi) {
        this.mukerrerUyarisiGonderildiMi = mukerrerUyarisiGonderildiMi;
    }

    public SatinAlmaFormuDurumu getSatinAlmaFormuDurumu() {
        return satinAlmaFormuDurumu;
    }

    public void setSatinAlmaFormuDurumu(SatinAlmaFormuDurumu satinAlmaFormuDurumu) {
        this.satinAlmaFormuDurumu = satinAlmaFormuDurumu;
    }

    public String getTedarikciListesi() {
        return tedarikciListesi;
    }

    public void setTedarikciListesi(String tedarikciListesi) {
        this.tedarikciListesi = tedarikciListesi;
    }

    public BigDecimal getTeklifFiyati() {
        return teklifFiyati;
    }

    public void setTeklifFiyati(BigDecimal teklifFiyati) {
        this.teklifFiyati = teklifFiyati;
    }

    public String getTeklifTeslimSuresi() {
        return teklifTeslimSuresi;
    }

    public void setTeklifTeslimSuresi(String teklifTeslimSuresi) {
        this.teklifTeslimSuresi = teklifTeslimSuresi;
    }

    public String getTeklifNotu() {
        return teklifNotu;
    }

    public void setTeklifNotu(String teklifNotu) {
        this.teklifNotu = teklifNotu;
    }

    public String getSatinAlmaFormuDokumu() {
        return satinAlmaFormuDokumu;
    }

    public void setSatinAlmaFormuDokumu(String satinAlmaFormuDokumu) {
        this.satinAlmaFormuDokumu = satinAlmaFormuDokumu;
    }

    public LocalDateTime getAmirOnayTarihi() {
        return amirOnayTarihi;
    }

    public void setAmirOnayTarihi(LocalDateTime amirOnayTarihi) {
        this.amirOnayTarihi = amirOnayTarihi;
    }

    public String getAmirOnayNotu() {
        return amirOnayNotu;
    }

    public void setAmirOnayNotu(String amirOnayNotu) {
        this.amirOnayNotu = amirOnayNotu;
    }
}
