package com.musfar.talep.repo;

import com.musfar.talep.domain.Aciliyet;
import com.musfar.talep.domain.Talep;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TalepRepository extends JpaRepository<Talep, Long> {

    List<Talep> findBySilindiFalse(Sort sort);

    List<Talep> findBySilindiTrue(Sort sort);

    List<Talep> findBySilindiTrueAndTalepEdenId(Long talepEdenId, Sort sort);

    Optional<Talep> findByIdAndSilindiFalse(Long id);

    Optional<Talep> findByIdAndSilindiTrue(Long id);

    List<Talep> findByBaslikAndTalepEdenIdAndAciliyetAndCreatedAtAfterAndSilindiFalse(
            String baslik, Long talepEdenId, Aciliyet aciliyet, LocalDateTime createdAtAfter);
}
