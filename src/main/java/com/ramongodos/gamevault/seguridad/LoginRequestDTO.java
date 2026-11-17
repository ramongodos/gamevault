package com.ramongodos.gamevault.seguridad;

import jakarta.validation.constraints.NotBlank;

public record LoginRequestDTO(
        @NotBlank(message = "El nombre de usuario no puede estar vacío") 
        String username,
        @NotBlank(message = "La contraseña no puede estar vacía") 
        String password
) {}
