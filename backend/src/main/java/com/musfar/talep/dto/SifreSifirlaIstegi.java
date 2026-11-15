package com.musfar.talep.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record SifreSifirlaIstegi(
        @NotBlank @Email String email
) {
}