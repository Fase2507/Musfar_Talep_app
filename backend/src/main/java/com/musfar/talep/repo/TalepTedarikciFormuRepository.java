package com.musfar.talep.repo;

import com.musfar.talep.domain.AmirFormDurumu;
import com.musfar.talep.domain.TalepTedarikciFormu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TalepTedarikciFormuRepository extends JpaRepository<TalepTedarikciFormu, Long> {

    List<TalepTedarikciFormu> findByTalepTedarikciIdOrderByYuklenmeTarihiDesc(Long talepTedarikciId);

    @Query("SELECT f FROM TalepTedarikciFormu f WHERE f.talepTedarikciId IN "
            + "(SELECT tt.id FROM TalepTedarikci tt WHERE tt.talepId = :talepId) "
            + "ORDER BY f.yuklenmeTarihi DESC")
    List<TalepTedarikciFormu> talebeGoreListele(@Param("talepId") Long talepId);

    @Query("SELECT COUNT(f) FROM TalepTedarikciFormu f WHERE f.amirDurumu = :durum AND f.talepTedarikciId IN "
            + "(SELECT tt.id FROM TalepTedarikci tt WHERE tt.talepId = :talepId)")
    long countByTalepIdAndAmirDurumu(@Param("talepId") Long talepId, @Param("durum") AmirFormDurumu durum);
}
