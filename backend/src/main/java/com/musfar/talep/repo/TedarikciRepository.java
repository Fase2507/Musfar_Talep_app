package com.musfar.talep.repo;

import com.musfar.talep.domain.Tedarikci;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TedarikciRepository extends JpaRepository<Tedarikci, Long> {

    List<Tedarikci> findByAktifTrueOrderByAdAsc();

    List<Tedarikci> findByAktifFalseOrderByAdAsc();

    @Query("SELECT t FROM Tedarikci t WHERE LOWER(t.ad) = LOWER(?1)")
    Optional<Tedarikci> findByAdIgnoreCase(String ad);

    @Query("SELECT t FROM Tedarikci t WHERE LOWER(t.ad) = LOWER(?1) AND t.id <> ?2")
    Optional<Tedarikci> findByAdIgnoreCaseAndIdNot(String ad, Long id);

    @Query("SELECT t FROM Tedarikci t WHERE LOWER(t.ePosta) = LOWER(?1)")
    Optional<Tedarikci> findByEPostaIgnoreCase(String ePosta);

    @Query("SELECT t FROM Tedarikci t WHERE LOWER(t.ePosta) = LOWER(?1) AND t.id <> ?2")
    Optional<Tedarikci> findByEPostaIgnoreCaseAndIdNot(String ePosta, Long id);
}
