package com.musfar.talep.service;

import com.musfar.talep.domain.Talep;
import com.musfar.talep.repo.TalepRepository;
import com.musfar.talep.repo.TalepTedarikciFormuRepository;
import com.musfar.talep.repo.TalepTedarikciRepository;
import com.musfar.talep.repo.TedarikciRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.MessageSource;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;

class TalepServiceKuyrukSiralaTest {

    @Test
    void zitSiralarlaEszamanliSiralaDeadlockOlmadanTamamlanir() {
        Map<Long, Talep> kayitlar = new ConcurrentHashMap<>();
        for (long id = 1L; id <= 4L; id++) {
            kayitlar.put(id, talep(id));
        }

        CountDownLatch baslangic = new CountDownLatch(1);
        TalepRepository depo = kilitliDepo(kayitlar, baslangic);
        TalepService servis = servis(depo);

        Map<Long, Integer> ileri = new LinkedHashMap<>();
        ileri.put(1L, 10);
        ileri.put(2L, 20);
        ileri.put(3L, 30);
        ileri.put(4L, 40);

        Map<Long, Integer> geri = new LinkedHashMap<>();
        geri.put(4L, 10);
        geri.put(3L, 20);
        geri.put(2L, 30);
        geri.put(1L, 40);

        ExecutorService havuz = Executors.newFixedThreadPool(2);
        try {
            Future<?> ilk = havuz.submit(() -> servis.kuyrukSirala(ileri));
            Future<?> ikinci = havuz.submit(() -> servis.kuyrukSirala(geri));
            baslangic.countDown();

            assertThatCode(() -> {
                ilk.get(10, TimeUnit.SECONDS);
                ikinci.get(10, TimeUnit.SECONDS);
            }).doesNotThrowAnyException();

            Map<Long, Integer> sonuc = kayitlar.values().stream()
                    .sorted(Comparator.comparing(Talep::getId))
                    .collect(Collectors.toMap(Talep::getId, Talep::getSira, (ilkDeger, ikinciDeger) -> ilkDeger, LinkedHashMap::new));

            assertThat(sonuc).isIn(ileri, geri);
        } finally {
            havuz.shutdownNow();
        }
    }

    private TalepRepository kilitliDepo(Map<Long, Talep> kayitlar, CountDownLatch baslangic) {
        return (TalepRepository) Proxy.newProxyInstance(
                TalepRepository.class.getClassLoader(),
                new Class<?>[]{TalepRepository.class},
                new KilitliTalepDeposu(kayitlar, baslangic));
    }

    private TalepService servis(TalepRepository depo) {
        TalepYetkiYardimcisi yardimci = new TalepYetkiYardimcisi(depo, mock(MessageSource.class));
        TalepMapper mapper = new TalepMapper(
                mock(TedarikciRepository.class),
                mock(TalepTedarikciRepository.class),
                mock(TalepTedarikciFormuRepository.class),
                yardimci);
        return new TalepService(
                depo,
                mock(KimlikService.class),
                mock(DosyaDeposu.class),
                mock(ApplicationEventPublisher.class),
                yardimci,
                mapper);
    }

    private Talep talep(Long id) {
        Talep talep = new Talep();
        talep.setId(id);
        return talep;
    }

    private static final class KilitliTalepDeposu implements InvocationHandler {

        private final Map<Long, Talep> kayitlar;
        private final Map<Long, ReentrantLock> kilitler = new ConcurrentHashMap<>();
        private final ThreadLocal<List<ReentrantLock>> tutulanKilitler = ThreadLocal.withInitial(ArrayList::new);
        private final CountDownLatch baslangic;

        private KilitliTalepDeposu(Map<Long, Talep> kayitlar, CountDownLatch baslangic) {
            this.kayitlar = kayitlar;
            this.baslangic = baslangic;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            return switch (method.getName()) {
                case "kilitleVeGetir" -> kilitleVeGetir(args);
                case "flush" -> {
                    kilitleriBirak();
                    yield null;
                }
                case "toString" -> "KilitliTalepDeposu";
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> varsayilanDeger(method.getReturnType());
            };
        }

        private List<Talep> kilitleVeGetir(Object[] args) throws InterruptedException {
            baslangic.await(5, TimeUnit.SECONDS);
            @SuppressWarnings("unchecked")
            List<Long> idler = (List<Long>) args[0];
            List<ReentrantLock> alinan = new ArrayList<>();
            for (Long id : idler) {
                ReentrantLock kilit = kilitler.computeIfAbsent(id, anahtar -> new ReentrantLock());
                if (!kilit.tryLock(2, TimeUnit.SECONDS)) {
                    alinan.forEach(ReentrantLock::unlock);
                    throw new IllegalStateException("Kilit sırası deadlock üretti: " + id);
                }
                alinan.add(kilit);
            }
            tutulanKilitler.set(alinan);
            return idler.stream().map(kayitlar::get).filter(Objects::nonNull).toList();
        }

        private void kilitleriBirak() {
            List<ReentrantLock> alinan = tutulanKilitler.get();
            for (int i = alinan.size() - 1; i >= 0; i--) {
                alinan.get(i).unlock();
            }
            alinan.clear();
        }

        private Object varsayilanDeger(Class<?> tur) {
            if (!tur.isPrimitive()) {
                return null;
            }
            if (tur == boolean.class) {
                return false;
            }
            if (tur == int.class) {
                return 0;
            }
            if (tur == long.class) {
                return 0L;
            }
            if (tur == double.class) {
                return 0d;
            }
            if (tur == float.class) {
                return 0f;
            }
            if (tur == short.class) {
                return (short) 0;
            }
            if (tur == byte.class) {
                return (byte) 0;
            }
            if (tur == char.class) {
                return '\0';
            }
            return null;
        }
    }
}
