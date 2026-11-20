package com.ramongodos.gamevault.seguridad;

import java.io.IOException;
import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;
import com.ramongodos.gamevault.exception.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component 
@RequiredArgsConstructor 
public class ErrorResponseAccessDeniedHandler implements AccessDeniedHandler{

     private final JsonMapper jsonMapper;
    //Aqui es forbidden, en el otro es unauthorized pq no tiene login hecho
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                        AccessDeniedException accessDeniedException) throws IOException {
        // tu turno: construye el ErrorResponse (403, "No autorizado") y escríbelo en la respuesta,
        // igual que ya has hecho en ErrorResponseAuthenticationEntryPoint
        // (no olvides response.setCharacterEncoding("UTF-8") antes de escribir, para los mensajes con tildes)
         ErrorResponse error = new ErrorResponse(
                LocalDateTime.now().toString(), HttpStatus.FORBIDDEN.value(),
                "No autorizado", "Se requieren permisos para realizar esta acción",
                request.getRequestURI()
        );

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(jsonMapper.writeValueAsString(error));                    
        
    }

    

}
