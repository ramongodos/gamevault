package com.ramongodos.gamevault.catalogo.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record VideojuegoCreateDTO(
    @NotBlank(message = "El título del videojuego no puede estar vacío")
    @Size(min=0,max=150, message = "El título del videojuego excede los caracteres permitidos (150)")
    String titulo,

    @NotNull (message = "El precio del videojuego no puede quedar vacío")
    @PositiveOrZero (message = "El precio del videojuego no puede ser negativo")
    BigDecimal precio,

    @NotNull(message = "La fecha de lanzamiento del videojuego no puede quedar vacío")
    @PastOrPresent(message = "La fecha de lanzamiento del videojuego no puede ser del futuro")
    LocalDate fechaLanzamiento,

    @NotNull(message = "El videojuego tiene que indicar el id de su estudio")
    @Positive (message = "El id del estudio del videojuego tiene que ser mayor que 0")
    Long estudioId,

    Map<String, Object> detallesPlataforma
) {
} 
