package com.musfar.talep.dto;

import com.musfar.talep.domain.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KullaniciOlusturmaIstegi(
        @NotBlank String adSoyad,
        @NotBlank @Email String email,
        @NotNull Rol rol,
        @NotBlank @Size(min = 2, max = 100) String birim,
        String sifre
) {
}
