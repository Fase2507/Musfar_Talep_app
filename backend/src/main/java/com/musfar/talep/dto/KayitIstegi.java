package com.musfar.talep.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KayitIstegi(
        @NotBlank String adSoyad,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 72) String sifre,
        @NotBlank @Size(min = 2, max = 100) String birim
) {
}