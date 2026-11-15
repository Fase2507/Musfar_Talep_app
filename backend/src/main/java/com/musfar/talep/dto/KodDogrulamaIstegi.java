package com.musfar.talep.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record KodDogrulamaIstegi(
        @NotBlank @Email String email,
        @NotBlank String kod
) {
}