package com.musfar.talep.repo;

import com.musfar.talep.domain.Oturum;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OturumRepository extends JpaRepository<Oturum, Long> {
    Optional<Oturum> findByTokenHashAndIptalFalse(String tokenHash);

    java.util.List<Oturum> findByKullaniciId(Long kullaniciId);

    int deleteBySonKullanmaBefore(java.time.Instant cutoff);

    int deleteByIptalTrueAndSonKullanmaBefore(java.time.Instant cutoff);

    void deleteByKullaniciId(Long kullaniciId);
}
