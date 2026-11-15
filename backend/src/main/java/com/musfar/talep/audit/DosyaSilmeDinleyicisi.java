package com.musfar.talep.audit;

import com.musfar.talep.service.DosyaDeposu;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class DosyaSilmeDinleyicisi {

    private final DosyaDeposu dosyaDeposu;

    public DosyaSilmeDinleyicisi(DosyaDeposu dosyaDeposu) {
        this.dosyaDeposu = dosyaDeposu;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void dosyaSil(TalepDosyaSilmeOlayi olay) {
        dosyaDeposu.sil(olay.dosyaAdi());
    }
}
