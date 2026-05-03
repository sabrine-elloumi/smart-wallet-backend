package com.excellia.wallet.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {

    @Size(max = 100)
    private String firstName;

    @Size(max = 100)
    private String lastName;

    @Email(message = "Format d'email invalide")
    @Size(max = 150)
    private String email;

    private String preferredCurrency;

    private String preferredLanguage;

    private Boolean darkMode;
}
