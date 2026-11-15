package com.musfar.talep.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record KodYenilemeIstegi(
        @NotBlank @Email String email
) {
}