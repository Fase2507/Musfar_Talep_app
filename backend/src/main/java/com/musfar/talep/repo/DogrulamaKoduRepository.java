package com.musfar.talep.repo;

import com.musfar.talep.domain.DogrulamaKodu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DogrulamaKoduRepository extends JpaRepository<DogrulamaKodu, Long> {
    List<DogrulamaKodu> findByEmailAndTurAndKullanildiFalse(String email, String tur);
    Optional<DogrulamaKodu> findTopByEmailAndTurAndKullanildiFalseOrderByOlusturulmaDesc(String email, String tur);
    void deleteBySonKullanmaBefore(Instant zaman);
    void deleteByKullanildiTrueAndSonKullanmaBefore(Instant zaman);
    void deleteByKullaniciId(Long kullaniciId);
}
