package com.musfar.talep.dto;

import java.util.List;

public record TalepTopluGeriYuklemeSonucu(int geriYuklenen, List<Atlanan> atlananlar) {

    public record Atlanan(Long id, String baslik, String neden) {
    }
}
