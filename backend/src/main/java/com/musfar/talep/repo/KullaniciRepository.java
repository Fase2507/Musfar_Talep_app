package com.musfar.talep.repo;

import com.musfar.talep.domain.Kullanici;
import com.musfar.talep.domain.Rol;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface KullaniciRepository extends JpaRepository<Kullanici, Long> {

    Optional<Kullanici> findByEmailIgnoreCase(String email);

    long countByRolAndAktifTrue(Rol rol);
}
