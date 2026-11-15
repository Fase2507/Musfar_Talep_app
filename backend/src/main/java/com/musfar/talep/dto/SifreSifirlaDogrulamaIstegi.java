package com.musfar.talep.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record SifreSifirlaDogrulamaIstegi(
        @NotBlank @Email String email,
        @NotBlank String kod,
        @NotBlank String yeniSifre
) {
}