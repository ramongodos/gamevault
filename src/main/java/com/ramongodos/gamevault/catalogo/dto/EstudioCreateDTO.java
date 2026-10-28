package com.ramongodos.gamevault.catalogo.dto;

import jakarta.validation.constraints.NotBlank;

public record EstudioCreateDTO (
    @NotBlank(message = "El nombre del estudio no puede estar vacío")
    String nombre,

    @NotBlank(message = "El estudio debe tener indicado su país")
    String pais
){

}
