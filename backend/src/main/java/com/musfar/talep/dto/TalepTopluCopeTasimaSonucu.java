package com.musfar.talep.dto;

import java.util.List;

public record TalepTopluCopeTasimaSonucu(int tasinan, List<Atlanan> atlananlar) {

    public record Atlanan(Long id, String baslik, String neden) {
    }
}
