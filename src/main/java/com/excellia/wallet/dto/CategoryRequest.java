package com.excellia.wallet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryRequest {

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100)
    private String name;

    @Size(max = 50)
    private String icon;

    @Size(max = 10)
    private String color;
}
