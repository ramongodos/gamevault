package com.ramongodos.gamevault.catalogo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record VideojuegoCreateDTO(
    @NotBlank @Size(min=0,max=150) String titulo,
    @NotNull @PositiveOrZero BigDecimal precio,
    @NotNull @PastOrPresent LocalDate fechaLanzamiento,
    @NotNull Long estudioId

) {
} 
