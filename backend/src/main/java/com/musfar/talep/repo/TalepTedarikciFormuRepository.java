package com.musfar.talep.repo;

import com.musfar.talep.domain.AmirFormDurumu;
import com.musfar.talep.domain.TalepTedarikciFormu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface TalepTedarikciFormuRepository extends JpaRepository<TalepTedarikciFormu, Long> {

    interface BekleyenFormSayisi {
        Long getTalepId();
        Long getSayi();
    }

    interface KararFormuOzeti {
        Long getTalepId();
        AmirFormDurumu getAmirDurumu();
        LocalDateTime getAmirKararTarihi();
        String getAmirNotu();
        String getAmirKararVerenAd();
    }

    List<TalepTedarikciFormu> findByTalepTedarikciIdOrderByYuklenmeTarihiDesc(Long talepTedarikciId);

    boolean existsByYukleyenId(Long yukleyenId);

    @Query("SELECT f FROM TalepTedarikciFormu f WHERE f.talepTedarikciId IN "
            + "(SELECT tt.id FROM TalepTedarikci tt WHERE tt.talepId = :talepId) "
            + "ORDER BY f.yuklenmeTarihi DESC")
    List<TalepTedarikciFormu> talebeGoreListele(@Param("talepId") Long talepId);

    @Query("SELECT tt.talepId AS talepId, COUNT(f) AS sayi FROM TalepTedarikciFormu f "
            + "JOIN TalepTedarikci tt ON f.talepTedarikciId = tt.id "
            + "JOIN Talep t ON tt.talepId = t.id "
            + "WHERE t.silindi = false AND tt.talepId IN :talepIds AND f.amirDurumu = :durum GROUP BY tt.talepId")
    List<BekleyenFormSayisi> bekleyenFormSayilari(@Param("talepIds") Collection<Long> talepIds,
                                                  @Param("durum") AmirFormDurumu durum);

    @Query("SELECT f FROM TalepTedarikciFormu f WHERE f.talepTedarikciId IN "
            + "(SELECT tt.id FROM TalepTedarikci tt JOIN Talep t ON tt.talepId = t.id "
            + "WHERE t.silindi = false AND tt.talepId = :talepId) "
            + "AND f.amirKararTarihi IS NOT NULL ORDER BY f.amirKararTarihi DESC")
    List<TalepTedarikciFormu> kararVerilenler(@Param("talepId") Long talepId);

    @Query("SELECT tt.talepId AS talepId, f.amirDurumu AS amirDurumu, "
            + "f.amirKararTarihi AS amirKararTarihi, f.amirNotu AS amirNotu, "
            + "f.amirKararVerenAd AS amirKararVerenAd "
            + "FROM TalepTedarikciFormu f JOIN TalepTedarikci tt ON f.talepTedarikciId = tt.id "
            + "JOIN Talep t ON tt.talepId = t.id "
            + "WHERE t.silindi = false AND tt.talepId IN :talepIds AND f.amirKararTarihi IS NOT NULL "
            + "ORDER BY f.amirKararTarihi DESC")
    List<KararFormuOzeti> kararOzetleri(@Param("talepIds") Collection<Long> talepIds);
}
