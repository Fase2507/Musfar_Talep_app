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

    interface KararFormuOzeti {
        Long getTalepId();
        AmirFormDurumu getAmirDurumu();
        LocalDateTime getAmirKararTarihi();
        String getAmirNotu();
        String getAmirKararVerenAd();
    }

    List<TalepTedarikciFormu> findByTalepTedarikciIdOrderByYuklenmeTarihiDesc(Long talepTedarikciId);

    @Query("SELECT f FROM TalepTedarikciFormu f WHERE f.talepTedarikciId IN "
            + "(SELECT tt.id FROM TalepTedarikci tt WHERE tt.talepId = :talepId) "
            + "ORDER BY f.yuklenmeTarihi DESC")
    List<TalepTedarikciFormu> talebeGoreListele(@Param("talepId") Long talepId);

    @Query("SELECT COUNT(f) FROM TalepTedarikciFormu f WHERE f.amirDurumu = :durum AND f.talepTedarikciId IN "
            + "(SELECT tt.id FROM TalepTedarikci tt WHERE tt.talepId = :talepId)")
    long countByTalepIdAndAmirDurumu(@Param("talepId") Long talepId, @Param("durum") AmirFormDurumu durum);

    @Query("SELECT f FROM TalepTedarikciFormu f WHERE f.talepTedarikciId IN "
            + "(SELECT tt.id FROM TalepTedarikci tt WHERE tt.talepId = :talepId) "
            + "AND f.amirKararTarihi IS NOT NULL ORDER BY f.amirKararTarihi DESC")
    List<TalepTedarikciFormu> kararVerilenler(@Param("talepId") Long talepId);

    @Query("SELECT tt.talepId AS talepId, f.amirDurumu AS amirDurumu, "
            + "f.amirKararTarihi AS amirKararTarihi, f.amirNotu AS amirNotu, "
            + "f.amirKararVerenAd AS amirKararVerenAd "
            + "FROM TalepTedarikciFormu f JOIN TalepTedarikci tt ON f.talepTedarikciId = tt.id "
            + "WHERE tt.talepId IN :talepIds AND f.amirKararTarihi IS NOT NULL "
            + "ORDER BY f.amirKararTarihi DESC")
    List<KararFormuOzeti> kararOzetleri(@Param("talepIds") Collection<Long> talepIds);
}
