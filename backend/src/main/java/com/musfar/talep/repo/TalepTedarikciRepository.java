package com.musfar.talep.repo;

import com.musfar.talep.domain.TalepTedarikci;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TalepTedarikciRepository extends JpaRepository<TalepTedarikci, Long> {

    List<TalepTedarikci> findByTalepIdOrderByTeklifIstemeTarihiDesc(Long talepId);

    List<TalepTedarikci> findByTalepIdInOrderByTeklifIstemeTarihiDesc(Collection<Long> talepIdler);

    Optional<TalepTedarikci> findByTalepIdAndTedarikciId(Long talepId, Long tedarikciId);

    @Query("DELETE FROM TalepTedarikci t WHERE t.talepId = :talepId")
    void deleteByTalepId(@Param("talepId") Long talepId);
}
