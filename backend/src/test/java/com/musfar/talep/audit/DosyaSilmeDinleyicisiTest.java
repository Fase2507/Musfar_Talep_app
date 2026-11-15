package com.musfar.talep.audit;

import com.musfar.talep.service.DosyaDeposu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class DosyaSilmeDinleyicisiTest {

    @TempDir
    Path geciciDizin;

    @Test
    void fotografDosyasiniSiler() throws Exception {
        DosyaDeposu depo = new DosyaDeposu(geciciDizin.toString());
        String ad = "0123456789abcdef0123456789abcdef.jpg";
        Path dosya = geciciDizin.resolve(ad);
        Files.writeString(dosya, "icerik");
        DosyaSilmeDinleyicisi dinleyici = new DosyaSilmeDinleyicisi(depo);

        dinleyici.dosyaSil(new TalepDosyaSilmeOlayi(ad));

        assertThat(Files.exists(dosya)).isFalse();
    }

    @Test
    void dosyaYoksaHataVermez() {
        DosyaDeposu depo = new DosyaDeposu(geciciDizin.toString());
        DosyaSilmeDinleyicisi dinleyici = new DosyaSilmeDinleyicisi(depo);

        assertThatCode(() ->
                dinleyici.dosyaSil(new TalepDosyaSilmeOlayi("fedcba9876543210fedcba9876543210.png")))
                .doesNotThrowAnyException();
    }
}
