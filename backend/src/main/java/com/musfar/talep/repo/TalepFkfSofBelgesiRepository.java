package com.musfar.talep.repo;

import com.musfar.talep.domain.TalepFkfSofBelgesi;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TalepFkfSofBelgesiRepository extends JpaRepository<TalepFkfSofBelgesi, Long> {

    Optional<TalepFkfSofBelgesi> findByTalepId(Long talepId);
}
