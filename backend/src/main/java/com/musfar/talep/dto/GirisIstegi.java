package com.musfar.talep.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record GirisIstegi(
        @NotBlank(message = "{giris.emailZorunlu}")
        @Email(message = "{giris.emailGecersiz}")
        String email,

        @NotBlank(message = "{giris.sifreZorunlu}")
        String sifre
) {
}
