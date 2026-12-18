package com.musfar.talep.repo;

import com.musfar.talep.domain.Aciliyet;
import com.musfar.talep.domain.AmirFormDurumu;
import com.musfar.talep.domain.Durum;
import com.musfar.talep.domain.Kategori;
import com.musfar.talep.domain.SatinAlmaFormuDurumu;
import com.musfar.talep.domain.Talep;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TalepRepository extends JpaRepository<Talep, Long> {

    List<Talep> findBySilindiFalse(Sort sort);

    List<Talep> findBySilindiTrue(Sort sort);

    List<Talep> findBySilindiTrueAndTalepEdenId(Long talepEdenId, Sort sort);

    Optional<Talep> findByIdAndSilindiFalse(Long id);

    Optional<Talep> findByIdAndSilindiTrue(Long id);

    boolean existsByTalepEdenId(Long talepEdenId);

    List<Talep> findByBaslikAndTalepEdenIdAndAciliyetAndCreatedAtAfterAndSilindiFalse(
            String baslik, Long talepEdenId, Aciliyet aciliyet, LocalDateTime createdAtAfter);

    @Query("""
            select t from Talep t
            where t.silindi = false
              and (:durum is null or t.durum = :durum)
              and (:kategori is null or t.kategori = :kategori)
              and (:birim is null or lower(trim(t.birim)) = lower(:birim))
              and (:talepEdenId is null or t.talepEdenId = :talepEdenId)
              and (:arama is null
                   or t.baslik like concat('%', :arama, '%')
                   or t.aciklama like concat('%', :arama, '%'))
            order by t.createdAt desc
            """)
    List<Talep> ara(@Param("durum") Durum durum,
                    @Param("kategori") Kategori kategori,
                    @Param("arama") String arama,
                    @Param("birim") String birim,
                    @Param("talepEdenId") Long talepEdenId);

    @Query("""
            select t from Talep t
            where t.silindi = false
              and (t.durum <> :onaylandi or t.satinAlindiMi = false)
              and t.durum in :durumlar
              and (:birim is null or lower(trim(t.birim)) = lower(:birim))
              and (:arama is null
                   or t.baslik like concat('%', :arama, '%')
                   or t.aciklama like concat('%', :arama, '%')
                   or t.birim like concat('%', :arama, '%'))
            """)
    List<Talep> kuyrukAra(@Param("durumlar") List<Durum> durumlar,
                          @Param("onaylandi") Durum onaylandi,
                          @Param("birim") String birim,
                          @Param("arama") String arama);

    @Query("""
            select t from Talep t
            where t.silindi = true
              and (:arama is null
                   or t.baslik like concat('%', :arama, '%')
                   or t.aciklama like concat('%', :arama, '%'))
            order by t.silinmeTarihi desc, t.id desc
            """)
    List<Talep> copKutusuAra(@Param("arama") String arama);

    @Query("""
            select t from Talep t
            where t.silindi = true
              and (t.talepEdenId = :kullaniciId or t.silenId = :kullaniciId)
              and (:arama is null
                   or t.baslik like concat('%', :arama, '%')
                   or t.aciklama like concat('%', :arama, '%'))
            order by t.silinmeTarihi desc, t.id desc
            """)
    List<Talep> copKutusuAraGorunur(@Param("kullaniciId") Long kullaniciId,
                                    @Param("arama") String arama);

    @Query("""
            select t.durum, t.satinAlindiMi, count(t), sum(t.teklifFiyati * t.miktar)
            from Talep t
            where t.silindi = false
              and t.durum in :durumlar
            group by t.durum, t.satinAlindiMi
            """)
    List<Object[]> satinAlmaOzetGruplari(@Param("durumlar") Collection<Durum> durumlar);

    @Query("""
            select count(t), sum(t.teklifFiyati * t.miktar)
            from Talep t
            where t.silindi = false
              and (t.durum <> :onaylandi or t.satinAlindiMi = false)
              and t.durum in :durumlar
              and (:birim is null or lower(trim(t.birim)) = lower(:birim))
            """)
    List<Object[]> kuyrukOzet(@Param("durumlar") List<Durum> durumlar,
                              @Param("onaylandi") Durum onaylandi,
                              @Param("birim") String birim);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Talep t where t.silindi = false and t.id in :idler order by t.id asc")
    List<Talep> kilitleVeGetir(@Param("idler") Collection<Long> idler);

    @Query("""
            select count(t) from Talep t
            where t.silindi = false
              and t.durum in :durumlar
              and lower(trim(t.birim)) = lower(:birim)
            """)
    long birimAmiriRozetSayisi(@Param("birim") String birim,
                                @Param("durumlar") Collection<Durum> durumlar);

    @Query("""
            select count(f)
            from TalepTedarikciFormu f
            join TalepTedarikci tt on f.talepTedarikciId = tt.id
            join Talep t on tt.talepId = t.id
            where f.amirDurumu = :amirDurumu
              and t.silindi = false
              and (t.durum <> :onaylandi or t.satinAlindiMi = false)
              and t.durum in :durumlar
              and (:satinAlmaFormuDurumuHaric is null
                   or (t.satinAlmaFormuDurumu is not null and t.satinAlmaFormuDurumu <> :satinAlmaFormuDurumuHaric))
            """)
    long kuyrukBekleyenFormSayisi(@Param("amirDurumu") AmirFormDurumu amirDurumu,
                                  @Param("durumlar") Collection<Durum> durumlar,
                                  @Param("onaylandi") Durum onaylandi,
                                  @Param("satinAlmaFormuDurumuHaric") SatinAlmaFormuDurumu satinAlmaFormuDurumuHaric);

    @Query("""
            select count(t)
            from Talep t
            where t.silindi = false
              and t.durum = :onaylandi
              and t.satinAlindiMi = false
            """)
    long kuyrukBekleyenTalepSayisi(@Param("onaylandi") Durum onaylandi);

    @Query("""
            select t.durum, t.satinAlindiMi, count(t),
                   coalesce(sum(coalesce(t.teklifFiyati, 0) * coalesce(t.miktar, 1)), 0)
            from Talep t
            where t.silindi = false
              and (:baslangic is null or t.createdAt >= :baslangic)
            group by t.durum, t.satinAlindiMi
            """)
    List<Object[]> dashboardDurumGruplari(@Param("baslangic") LocalDateTime baslangic);

    @Query("""
            select t.birim, count(t),
                   coalesce(sum(coalesce(t.teklifFiyati, 0) * coalesce(t.miktar, 1)), 0)
            from Talep t
            where t.silindi = false
              and t.durum in :durumlar
              and (:baslangic is null or t.createdAt >= :baslangic)
            group by t.birim
            """)
    List<Object[]> dashboardBirimMaliyetleri(@Param("durumlar") Collection<Durum> durumlar,
                                             @Param("baslangic") LocalDateTime baslangic);

    @Query("""
            select t.kategori, count(t),
                   coalesce(sum(coalesce(t.teklifFiyati, 0) * coalesce(t.miktar, 1)), 0)
            from Talep t
            where t.silindi = false
              and t.durum in :durumlar
              and (:baslangic is null or t.createdAt >= :baslangic)
            group by t.kategori
            """)
    List<Object[]> dashboardKategoriDagilimi(@Param("durumlar") Collection<Durum> durumlar,
                                             @Param("baslangic") LocalDateTime baslangic);

    @Query("""
            select year(t.createdAt), month(t.createdAt), count(t),
                   coalesce(sum(coalesce(t.teklifFiyati, 0) * coalesce(t.miktar, 1)), 0)
            from Talep t
            where t.silindi = false
              and t.durum in :durumlar
              and t.createdAt >= :baslangic
            group by year(t.createdAt), month(t.createdAt)
            """)
    List<Object[]> dashboardAylikTrend(@Param("durumlar") Collection<Durum> durumlar,
                                       @Param("baslangic") LocalDateTime baslangic);
}
